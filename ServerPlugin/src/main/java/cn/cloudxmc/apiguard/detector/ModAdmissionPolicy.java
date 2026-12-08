package cn.cloudxmc.apiguard.detector;

import cn.cloudxmc.protocol.ClientScanProtocol;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 自动拦截只接受确认位；待核实 / 不支持 / 坏回报均不能变成某项模组命中。 */
public final class ModAdmissionPolicy {
    private ModAdmissionPolicy() {}
    public static List<String> blockedNames(ClientScanProtocol.Report report, Set<String> blockedIds) {
        List<String> result = new ArrayList<>();
        for (ClientScanProtocol.Rule rule : ClientScanProtocol.Rule.values()) {
            if (rule.supported() && blockedIds.contains(rule.modId())
                    && report.match(rule) == ClientScanProtocol.Match.DETECTED) result.add(rule.displayName());
        }
        return List.copyOf(result);
    }
}
