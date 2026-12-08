package cn.cloudxmc.apiguard.detector;

import cn.cloudxmc.protocol.ClientScanProtocol;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import org.bukkit.command.CommandSender;
import net.kyori.adventure.text.Component;

/** 只持有在线玩家的不可变检测快照；任何查询都不访问目标玩家实时对象。 */
public final class ClientDetectionManager {
    private record Snapshot(String name, ClientScanProtocol.Report report) {}
    private final Map<UUID, Snapshot> reports = new ConcurrentHashMap<>();
    private final DetectionSettings settings;
    private final DetectionMessages messages;
    private final Logger logger;

    /** 兼容旧调用方的准入提示；作弊模组命中改为管理员提示，不再踢出。 */
    public Component rejection(UUID id) {
        if (!settings.enabled() || !settings.blockEnabled()) return null;
        Snapshot snapshot = reports.get(id);
        if (snapshot == null || snapshot.report().state() != ClientScanProtocol.State.REPORTED) {
            return settings.requireReport() ? messages.component("report-required") : null;
        }
        return null;
    }

    /** 返回管理员可见的命中提示；仅展示，不改变玩家准入状态。 */
    public Component detectionNotice(UUID id) {
        if (!settings.enabled()) return null;
        Snapshot snapshot = reports.get(id);
        if (snapshot == null || snapshot.report().state() != ClientScanProtocol.State.REPORTED) return null;
        List<String> blocked = ModAdmissionPolicy.blockedNames(snapshot.report(), settings.blockedModIds());
        if (blocked.isEmpty()) return null;
        String marked = blocked.stream().map(name -> name + " (Y)").collect(java.util.stream.Collectors.joining(", "));
        return messages.component("blocked-notice", "player", snapshot.name(), "matches", marked);
    }

    public boolean hasBlockedMod(UUID id) {
        Snapshot snapshot = reports.get(id);
        if (!settings.enabled() || !settings.blockEnabled() || snapshot == null) return false;
        return !ModAdmissionPolicy.blockedNames(snapshot.report(), settings.blockedModIds()).isEmpty();
    }

    public ClientDetectionManager(DetectionSettings settings, DetectionMessages messages, Logger logger) {
        this.settings = settings;
        this.messages = messages;
        this.logger = logger;
    }

    public void accept(UUID id, String name, String brand) {
        if (!settings.enabled()) return;
        ClientScanProtocol.Report report = ClientScanProtocol.parse(brand);
        reports.put(id, new Snapshot(name, report));
        List<String> found = report.detectedNames();
        if (settings.logMatches() && !found.isEmpty()) logger.info(messages.log(name, String.join(", ", found)));
    }

    public void show(CommandSender sender, String playerName) {
        if (!settings.enabled()) {
            sender.sendMessage(messages.component("disabled"));
            return;
        }
        Snapshot snapshot = null;
        for (Snapshot candidate : reports.values()) {
            if (candidate.name().equalsIgnoreCase(playerName)) { snapshot = candidate; break; }
        }
        if (snapshot == null) {
            sender.sendMessage(messages.component("no-report", "player", playerName));
            return;
        }
        sender.sendMessage(messages.component("header", "player", snapshot.name()));
        for (ClientScanProtocol.Rule rule : ClientScanProtocol.Rule.values()) {
            String status = switch (snapshot.report().match(rule)) {
                case DETECTED -> "detected";
                case NOT_DETECTED -> "not-detected";
                case UNSUPPORTED -> "unsupported";
                case UNKNOWN -> "unknown";
            };
            sender.sendMessage(messages.component("entry-" + status, "client", rule.displayName()));
        }
        sender.sendMessage(messages.component("notice"));
    }

    public List<String> playerNames() {
        List<String> names = new ArrayList<>();
        for (Snapshot report : reports.values()) names.add(report.name());
        return names;
    }

    public void remove(UUID id) { reports.remove(id); }
    public void clear() { reports.clear(); }
}

