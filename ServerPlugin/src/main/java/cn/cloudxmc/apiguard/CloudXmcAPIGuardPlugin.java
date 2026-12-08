package cn.cloudxmc.apiguard;

import cn.cloudxmc.apiguard.command.DetectionCommand;
import cn.cloudxmc.apiguard.command.AccessRootCommand;
import cn.cloudxmc.apiguard.command.DetectionTabCompleter;
import cn.cloudxmc.apiguard.detector.ClientDetectionManager;
import cn.cloudxmc.apiguard.detector.DetectionMessages;
import cn.cloudxmc.apiguard.detector.DetectionSettings;
import cn.cloudxmc.apiguard.device.DeviceAccessManager;
import cn.cloudxmc.apiguard.device.DeviceAccessSettings;
import cn.cloudxmc.apiguard.device.DeviceAccessStore;
import cn.cloudxmc.apiguard.device.DeviceLogMessages;
import cn.cloudxmc.apiguard.ban.BanListSynchronizer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CloudXmcAPIGuardPlugin extends JavaPlugin {
    public static final String REQUIRED_MOD_VERSION = "1.5.3";
    public static final String REQUIRED_MOD_MARKER = "|cloudxmcapi:" + REQUIRED_MOD_VERSION;
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_SECTION =
            LegacyComponentSerializer.legacySection();
    private static final LegacyComponentSerializer LEGACY_AMPERSAND =
            LegacyComponentSerializer.legacyAmpersand();
    private final Map<UUID, Boolean> verifiedPlayers = new ConcurrentHashMap<>();
    private final Map<UUID, EntityTaskRegistry> guardTasks = new ConcurrentHashMap<>();
    private Component kickMessage;
    private long timeoutTicks;
    private ClientDetectionManager detectionManager;
    private DeviceAccessManager deviceManager;
    private BanListSynchronizer banSynchronizer;
    private GuardTask banPollTask;
    private DetectionMessages detectionMessages;
    private volatile boolean stopping;
    private EntityTaskRegistry linkedKickTasks;
    private volatile long lifecycle;

    @Override
    public void onEnable() {
        SchedulerUtil.initialize();
        GuardDataMigration.copyPreviousSettings(this);
        reloadSettings();
        stopping = false;
        long enabledGeneration = ++lifecycle;
        linkedKickTasks = new EntityTaskRegistry();
        deviceManager = null;
        banSynchronizer = null;
        banPollTask = null;
        detectionMessages = new DetectionMessages(this);
        detectionManager = new ClientDetectionManager(new DetectionSettings(this), detectionMessages, getLogger());
        DeviceAccessSettings deviceSettings = DeviceAccessSettings.load(this);
        try {
            DeviceAccessStore store = new DeviceAccessStore(getDataFolder().toPath(), getLogger(), deviceSettings.retentionDays(),
                    deviceSettings.maxProfiles(), deviceSettings.maxBans(), action -> SchedulerUtil.runAsync(this, action));
            deviceManager = new DeviceAccessManager(store, deviceSettings, detectionMessages);
            if (deviceSettings.enabled() && deviceSettings.syncVanillaBans()) {
                banSynchronizer = new BanListSynchronizer(java.nio.file.Path.of("banned-players.json").toAbsolutePath(),
                        store, getLogger(), () -> { if (lifecycle == enabledGeneration) scheduleLinkedKicks(); });
                banPollTask = SchedulerUtil.scheduleAsyncRepeating(this, banSynchronizer::poll, deviceSettings.syncIntervalSeconds());
            } else store.replaceVanillaBans(Map.of());
        } catch (Exception failure) {
            if (deviceManager != null) deviceManager.close();
            deviceManager = null;
            getLogger().severe(DeviceLogMessages.text("init-failed"));
        }
        var detectionCommand = java.util.Objects.requireNonNull(getCommand("cloudxmcapi"));
        if (deviceManager != null) {
            detectionCommand.setExecutor(new AccessRootCommand(new DetectionCommand(detectionManager, detectionMessages),
                    deviceManager, detectionMessages, this::scheduleLinkedKicks));
            detectionCommand.setTabCompleter(new DetectionTabCompleter(detectionManager, deviceManager));
        } else detectionCommand.setExecutor(new DetectionCommand(detectionManager, detectionMessages));
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (SchedulerUtil.owns(player)) {
                beginCheck(player);
            } else {
                linkedKickTasks.schedule(this, player, () -> {
                    if (isEnabled() && lifecycle == enabledGeneration) beginCheck(player);
                });
            }
        }
    }

    @Override
    public void onDisable() {
        stopping = true;
        lifecycle++;
        if (banSynchronizer != null) banSynchronizer.close();
        if (banPollTask != null) banPollTask.cancel();
        if (linkedKickTasks != null) linkedKickTasks.close();
        SchedulerUtil.cancelAll(this);
        for (EntityTaskRegistry task : guardTasks.values()) {
            task.close();
        }
        guardTasks.clear();
        verifiedPlayers.clear();
        if (detectionManager != null) detectionManager.clear();
        if (deviceManager != null) deviceManager.close();
        HandlerList.unregisterAll(this);
        getServer().getServicesManager().unregisterAll(this);
    }

    private void reloadSettings() {
        GuardSettings settings = new GuardSettings(this);
        settings.reload();
        timeoutTicks = settings.timeoutTicks();
        kickMessage = parseMessage(settings.missingMod());
    }

    /**
     * 优先识别 MiniMessage；同时兼容服务器旧配置里使用 § 或 & 的彩色文本。
     */
    private Component parseMessage(String raw) {
        String value = raw;
        try {
            if (value.indexOf('§') >= 0) {
                return LEGACY_SECTION.deserialize(value);
            }
            if (value.indexOf('&') >= 0 && value.indexOf('<') < 0) {
                return LEGACY_AMPERSAND.deserialize(value);
            }
            return MINI_MESSAGE.deserialize(value);
        } catch (RuntimeException exception) {
            getLogger().warning("messages.yml 文案格式错误，已按纯文本显示：" + exception.getMessage());
            return Component.text(value);
        }
    }

    void beginCheck(Player player) {
        if (deviceManager == null) {
            player.kick(detectionMessages.component("device-init-failed"));
            return;
        }
        UUID playerId = player.getUniqueId();
        EntityTaskRegistry old = guardTasks.remove(playerId);
        if (old != null) old.close();
        if (verifiedPlayers.containsKey(playerId)) return;
        EntityTaskRegistry session = new EntityTaskRegistry();
        guardTasks.put(playerId, session);
        pollHandshake(player, playerId, 0L, session);
    }

    private void finishCheck(UUID id, EntityTaskRegistry session) {
        guardTasks.remove(id, session); session.close();
    }

    private void pollHandshake(Player player, UUID playerId, long waited, EntityTaskRegistry session) {
        long generation = lifecycle;
        boolean scheduled = session.schedule(this, player, () -> {
            if (stopping || !isEnabled() || generation != lifecycle || guardTasks.get(playerId) != session || !player.isOnline()) {
                finishCheck(playerId, session); return;
            }
            String brand = player.getClientBrandName();
            boolean bansReady = banSynchronizer == null || banSynchronizer.ready();
            if (hasRequiredBrand(brand) && bansReady) {
                detectionManager.accept(playerId, player.getName(), brand);
                DeviceAccessManager.Decision device = deviceManager.check(playerId, player.getName(), brand, detectionManager.hasBlockedMod(playerId));
                if (device.rejection() != null) {
                    finishCheck(playerId, session);
                    player.kick(device.rejection());
                    if (detectionManager.hasBlockedMod(playerId)) scheduleLinkedKicks();
                    return;
                }
                Component rejection = detectionManager.rejection(playerId);
                if (rejection != null) {
                    finishCheck(playerId, session);
                    if (player.isOnline()) player.kick(rejection);
                    return;
                }
                verifiedPlayers.put(playerId, Boolean.TRUE);
                finishCheck(playerId, session);
                if (device.firstVisit()) player.sendMessage(deviceManager.firstNotice());
                return;
            }
            if (waited + 1L < timeoutTicks) {
                pollHandshake(player, playerId, waited + 1L, session);
            } else {
                finishCheck(playerId, session);
                player.kick(bansReady ? kickMessage : detectionMessages.component("ban-sync-pending"));
            }
        }, () -> finishCheck(playerId, session));
        if (!scheduled) finishCheck(playerId, session);
    }

    /** 全局只枚举句柄；玩家实时状态一律回到各自实体所有线程访问。 */
    private void scheduleLinkedKicks() {
        if (stopping || !isEnabled()) return;
        long generation = lifecycle;
        SchedulerUtil.runGlobal(this, () -> {
            if (stopping || !isEnabled() || generation != lifecycle) return;
            for (Player player : Bukkit.getOnlinePlayers()) {
                linkedKickTasks.schedule(this, player, () -> {
                    if (!stopping && isEnabled() && generation == lifecycle && player.isOnline() && deviceManager.banned(player.getUniqueId())) {
                        player.kick(deviceManager.bannedMessage());
                    }
                });
            }
        });
    }

    /**
     * 接受配置的客户端版本及其构建后缀。
     */
    private static boolean hasRequiredBrand(String brand) {
        if (brand == null) {
            return false;
        }
        int index = brand.indexOf(REQUIRED_MOD_MARKER);
        if (index < 0) {
            return false;
        }
        int next = index + REQUIRED_MOD_MARKER.length();
        if (next >= brand.length()) {
            return true;
        }
        char separator = brand.charAt(next);
        return separator == '|' || separator == '-';
    }

    void playerLeft(UUID playerId) {
        if (detectionManager != null) detectionManager.remove(playerId);
        verifiedPlayers.remove(playerId);
        EntityTaskRegistry task = guardTasks.remove(playerId);
        if (task != null) task.close();
    }

}
