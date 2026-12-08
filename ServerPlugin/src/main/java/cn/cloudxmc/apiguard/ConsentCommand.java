package cn.cloudxmc.apiguard;

import cn.cloudxmc.protocol.DeviceFingerprintProtocol;
import cn.cloudxmc.protocol.ClientScanProtocol;
import java.util.Map;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 仅接收当前玩家本次挑战的首个合法回执，下一实体 tick 处理；不触发跨区域空任务。 */
final class ConsentCommand implements CommandExecutor {
    private final Map<UUID, PendingConsent> pending;
    private final Map<UUID, String> responses;
    ConsentCommand(Map<UUID, PendingConsent> pending, Map<UUID, String> responses) {
        this.pending = pending; this.responses = responses;
    }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length < 2) return true;
        UUID id = player.getUniqueId();
        PendingConsent challenge = pending.get(id);
        if (challenge == null || challenge.expired() || !challenge.nonce().equals(args[0])) return true;
        if (args.length == 2 && ("decline".equals(args[1]) || "error".equals(args[1]))) {
            responses.putIfAbsent(id, "decline".equals(args[1]) ? "declined" : "error");
            return true;
        }
        if (args.length != 4 || !"accept".equals(args[1])) return true;
        String marker = args[2], scan = args[3];
        ClientScanProtocol.Report report = ClientScanProtocol.parse(scan);
        if (report.state() != ClientScanProtocol.State.REPORTED
                || !ClientScanProtocol.encode(report.mask(), report.uncertainMask()).equals(scan)) return true;
        if (DeviceFingerprintProtocol.marker(null).equals(marker)) {
            responses.putIfAbsent(id, "unavailable"); return true;
        }
        String digest = DeviceFingerprintProtocol.parse(marker);
        if (digest == null || !DeviceFingerprintProtocol.marker(digest).equals(marker)) return true;
        responses.putIfAbsent(id, digest + "\t" + scan);
        return true;
    }
}
