package cn.cloudxmc.apiguard.detector;

import cn.cloudxmc.protocol.ClientScanProtocol;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** 封装模组准入策略；全部字段初始化后只读。 */
public final class DetectionSettings {
    private final boolean enabled;
    private final boolean logMatches;
    private final boolean blockEnabled;
    private final boolean requireReport;
    private final Set<String> blockedModIds;

    public DetectionSettings(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "client-detection.yml");
        if (!file.isFile()) plugin.saveResource("client-detection.yml", false);
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                plugin.getResource("client-detection.yml")), StandardCharsets.UTF_8)) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            config.setDefaults(YamlConfiguration.loadConfiguration(reader));
            enabled = config.getBoolean("enabled", true);
            logMatches = config.getBoolean("log-matches", true);
            blockEnabled = config.getBoolean("block-enabled", true);
            requireReport = config.getBoolean("require-report", true);
            Set<String> supported = new HashSet<>();
            for (ClientScanProtocol.Rule rule : ClientScanProtocol.Rule.values()) {
                if (rule.supported()) supported.add(rule.modId());
            }
            Set<String> blocked = new HashSet<>(config.getStringList("blocked-mod-ids"));
            blocked.retainAll(supported);
            blockedModIds = Collections.unmodifiableSet(blocked);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("检测配置默认资源读取失败", exception);
        }
    }

    public boolean enabled() { return enabled; }
    public boolean logMatches() { return logMatches; }
    public boolean blockEnabled() { return blockEnabled; }
    public boolean requireReport() { return requireReport; }
    public Set<String> blockedModIds() { return blockedModIds; }
}

