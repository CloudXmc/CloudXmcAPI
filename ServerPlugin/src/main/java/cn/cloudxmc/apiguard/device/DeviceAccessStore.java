package cn.cloudxmc.apiguard.device;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import java.util.function.Consumer;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.bukkit.configuration.file.YamlConfiguration;

/** 运行期仅操作并发表；文件写入串行合并，停用时最终保存并关闭工作器。 */
public final class DeviceAccessStore implements AutoCloseable {
    public record Profile(String name, String key, long lastSeen) {}
    private record LinkedBan(Set<String> keys, long expires) {}
    private final Map<UUID, Profile> profiles = new ConcurrentHashMap<>();
    private final Map<String, String> bans = new ConcurrentHashMap<>();
    private volatile Map<UUID, LinkedBan> linkedBans = new HashMap<>();
    private volatile Map<String, Long> linkedKeys = Map.of();
    private Map<UUID, Long> vanillaAccounts;
    private final Path file;
    private final Logger logger;
    private final int maxProfiles;
    private final int maxBans;
    private final int retentionDays;
    private final String secret;
    private final Consumer<Runnable> writer;
    private final AtomicBoolean queued = new AtomicBoolean();
    private final AtomicLong generation = new AtomicLong();
    private final Object diskLock = new Object();
    private volatile long persisted;
    private volatile boolean closed;
    private boolean retentionChecked;

    public DeviceAccessStore(Path folder, Logger logger, int retentionDays, int maxProfiles, int maxBans,
                             Consumer<Runnable> asyncDispatcher) throws Exception {
        this.file = folder.resolve("device-records.yml");
        this.logger = logger;
        this.maxProfiles = maxProfiles;
        this.maxBans = maxBans;
        this.retentionDays = retentionDays;
        this.writer = Objects.requireNonNull(asyncDispatcher);
        Files.createDirectories(folder);
        YamlConfiguration data = new YamlConfiguration();
        if (Files.isRegularFile(file)) {
            if (Files.size(file) > 32L * 1024 * 1024) throw new IllegalStateException("device-data-too-large");
            data.load(file.toFile());
        }
        String saved = data.getString("secret");
        if (saved == null) {
            byte[] seed = new byte[32]; new SecureRandom().nextBytes(seed);
            saved = HexFormat.of().formatHex(seed);
        }
        if (!saved.matches("[0-9a-f]{64}")) throw new IllegalStateException("invalid-device-secret");
        secret = saved;
        var storedBans = data.getConfigurationSection("bans");
        if (storedBans != null) for (String key : storedBans.getKeys(false)) {
            if (key.matches("[0-9a-f]{64}")) {
                if (bans.size() >= maxBans) throw new IllegalStateException("device-ban-capacity");
                bans.put(key, storedBans.getString(key, "admin"));
            }
        }
        var storedLinks = data.getConfigurationSection("vanilla-links");
        if (storedLinks != null) for (String id : storedLinks.getKeys(false)) {
            if (linkedBans.size() >= maxBans) throw new IllegalStateException("linked-ban-capacity");
            Set<String> keys = new HashSet<>(storedLinks.getStringList(id + ".keys"));
            if (keys.size() > 32 || keys.stream().anyMatch(key -> !key.matches("[0-9a-f]{64}"))) {
                throw new IllegalStateException("invalid-linked-keys");
            }
            long expires = storedLinks.getLong(id + ".expires", 0L);
            if (expires > System.currentTimeMillis()) linkedBans.put(UUID.fromString(id), new LinkedBan(Set.copyOf(keys), expires));
        }
        linkedBans = Map.copyOf(linkedBans);
        rebuildLinkedKeys();
        var storedProfiles = data.getConfigurationSection("profiles");
        if (storedProfiles != null) for (String id : storedProfiles.getKeys(false)) {
            String key = storedProfiles.getString(id + ".key", "");
            long seen = storedProfiles.getLong(id + ".last-seen", 0L);
            String name = storedProfiles.getString(id + ".name", "");
            if (!key.matches("[0-9a-f]{64}") || name.length() > 32) continue;
            if (profiles.size() >= maxProfiles) throw new IllegalStateException("device-profile-capacity");
            profiles.put(UUID.fromString(id), new Profile(name, key, seen));
        }
        // 启用时即保存新密钥；不在玩家事件回调中读取文件。
        writeSnapshot();
    }

    public String key(String clientHash) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(HexFormat.of().parseHex(secret), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(clientHash.getBytes(StandardCharsets.US_ASCII)));
        } catch (Exception exception) { throw new IllegalStateException(exception); }
    }

    public synchronized boolean enroll(UUID id, String name, String key) {
        if (closed) throw new IllegalStateException("closed");
        boolean first = !profiles.containsKey(id);
        if (first && profiles.size() >= maxProfiles) throw new IllegalStateException("capacity");
        LinkedBan linked = linkedBans.get(id);
        if (linked != null && linked.expires() > System.currentTimeMillis() && !linked.keys().contains(key)) {
            if (linked.keys().size() >= 32) throw new IllegalStateException("linked-key-capacity");
            Set<String> keys = new HashSet<>(linked.keys()); keys.add(key);
            Map<UUID, LinkedBan> next = new HashMap<>(linkedBans);
            next.put(id, new LinkedBan(Set.copyOf(keys), linked.expires()));
            linkedBans = Map.copyOf(next);
            rebuildLinkedKeys();
        }
        profiles.put(id, new Profile(name, key, System.currentTimeMillis()));
        changed(); return first;
    }

    public synchronized boolean ban(String key, String reason) {
        if (closed) return false;
        if (!bans.containsKey(key) && bans.size() >= maxBans) return false;
        bans.put(key, reason); changed(); return true;
    }
    public synchronized void unban(String key) { if (!closed) { bans.remove(key); changed(); } }
    public synchronized void forget(UUID id) { if (!closed) { profiles.remove(id); changed(); } }
    public boolean banned(String key) {
        return bans.containsKey(key) || linkedKeys.getOrDefault(key, 0L) > System.currentTimeMillis();
    }
    public boolean accountBanned(UUID id) {
        LinkedBan linked = linkedBans.get(id);
        return linked != null && linked.expires() > System.currentTimeMillis();
    }

    /** 整个有效文件替换来源快照；解除原版封禁仅撤销此来源，不触碰手动设备封禁。 */
    public synchronized boolean replaceVanillaBans(Map<UUID, Long> accounts) {
        if (closed) return false;
        if (accounts.size() > maxBans) throw new IllegalStateException("linked-ban-capacity");
        // 常规轮询只比较不可变时间快照；名单未变化时不重建全部设备索引。
        if (accounts.equals(vanillaAccounts) && retentionChecked) return false;
        Map<UUID, LinkedBan> next = new HashMap<>();
        for (var entry : accounts.entrySet()) {
            LinkedBan previous = linkedBans.get(entry.getKey());
            Set<String> keys = new HashSet<>(previous == null ? Set.of() : previous.keys());
            Profile profile = profiles.get(entry.getKey());
            if (profile != null) keys.add(profile.key());
            if (keys.size() > 32) throw new IllegalStateException("linked-key-capacity");
            next.put(entry.getKey(), new LinkedBan(Set.copyOf(keys), entry.getValue()));
        }
        vanillaAccounts = Map.copyOf(accounts);
        boolean modified = !linkedBans.equals(next);
        if (modified) { linkedBans = Map.copyOf(next); rebuildLinkedKeys(); }
        boolean pruned = false;
        if (!retentionChecked) {
            // 先应用真实封禁，再清理旧资料，避免升级时误删历史被封玩家的唯一设备记录。
            long cutoff = System.currentTimeMillis() - retentionDays * 86400000L;
            pruned = profiles.entrySet().removeIf(entry -> entry.getValue().lastSeen() < cutoff
                    && !banned(entry.getValue().key()) && !accounts.containsKey(entry.getKey()));
            retentionChecked = true;
        }
        if (modified || pruned) changed();
        return modified;
    }

    private void rebuildLinkedKeys() {
        Map<String, Long> keys = new HashMap<>();
        for (LinkedBan source : linkedBans.values()) for (String key : source.keys()) {
            keys.merge(key, source.expires(), Math::max);
        }
        linkedKeys = Map.copyOf(keys);
    }
    public Profile profile(UUID id) { return profiles.get(id); }
    public Map.Entry<UUID, Profile> find(String name) {
        Map.Entry<UUID, Profile> found = null;
        for (var entry : profiles.entrySet()) if (entry.getValue().name().equalsIgnoreCase(name)
                && (found == null || entry.getValue().lastSeen() > found.getValue().lastSeen())) {
            found = Map.entry(entry.getKey(), entry.getValue());
        }
        return found;
    }
    public List<String> names() {
        List<String> names = new ArrayList<>();
        for (Profile p : profiles.values()) names.add(p.name());
        return names;
    }

    private void changed() {
        generation.incrementAndGet();
        if (closed || !queued.compareAndSet(false, true)) return;
        try { writer.accept(this::drain); }
        catch (RuntimeException unavailable) {
            queued.set(false);
            if (!closed) logger.warning(DeviceLogMessages.text("dispatch-failed"));
        }
    }

    private void drain() {
        try {
            for (int pass=0;pass<4 && !closed;pass++) {
                long current = generation.get();
                writeSnapshot(); persisted = current;
                if (generation.get() == current) break;
            }
        } catch (Exception exception) {
            logger.warning(DeviceLogMessages.text("save-failed"));
            persisted = generation.get();
        } finally {
            queued.set(false);
            if (!closed && generation.get() != persisted) changed();
        }
    }

    private void writeSnapshot() throws Exception { writeSnapshot(false); }

    private void writeSnapshot(boolean finalSave) throws Exception {
        synchronized (diskLock) {
            if (closed && !finalSave) return;
            YamlConfiguration data = new YamlConfiguration();
            data.options().header(DeviceLogMessages.text("state-header"));
            data.set("secret", secret);
            for (var entry : bans.entrySet()) data.set("bans." + entry.getKey(), entry.getValue());
            for (var entry : linkedBans.entrySet()) {
                String at = "vanilla-links." + entry.getKey() + ".";
                data.set(at + "keys", new ArrayList<>(entry.getValue().keys()));
                data.set(at + "expires", entry.getValue().expires());
            }
            for (var entry : profiles.entrySet()) {
                String at = "profiles." + entry.getKey() + ".";
                data.set(at + "name", entry.getValue().name());
                data.set(at + "key", entry.getValue().key());
                data.set(at + "last-seen", entry.getValue().lastSeen());
            }
            Path temp = file.resolveSibling("device-records.yml.tmp");
            Files.writeString(temp, data.saveToString(), StandardCharsets.UTF_8);
            try { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        // 只在全局停用生命周期做最终落盘，不在玩家区域回调里等待文件 IO。
        try { writeSnapshot(true); }
        catch (Exception exception) { logger.warning(DeviceLogMessages.text("final-save-failed")); }
        profiles.clear(); bans.clear(); linkedBans = Map.of(); linkedKeys = Map.of();
    }
}

