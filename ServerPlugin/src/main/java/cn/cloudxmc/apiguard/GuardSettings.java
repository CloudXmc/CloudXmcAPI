package cn.cloudxmc.apiguard;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** 封装校验时长与消息文件的默认生成、读取和重载。 */
final class GuardSettings {
    private final JavaPlugin plugin;
    private long timeoutTicks;
    private long consentTimeoutTicks;
    private String missingMod;

    GuardSettings(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    void reload() {
        plugin.saveDefaultConfig();
        if (!new File(plugin.getDataFolder(), "messages.yml").isFile()) {
            plugin.saveResource("messages.yml", false);
        }
        plugin.reloadConfig();
        timeoutTicks = Math.max(1L, Math.min(1200L,
                plugin.getConfig().getLong("handshake-timeout-ticks", 100L)));
        consentTimeoutTicks = Math.max(30L, Math.min(1800L,
                plugin.getConfig().getLong("consent-timeout-seconds", 180L))) * 20L;

        String defaultMessage;
        try (var reader = new InputStreamReader(
                Objects.requireNonNull(plugin.getResource("messages.yml")), StandardCharsets.UTF_8)) {
            defaultMessage = Objects.requireNonNull(
                    YamlConfiguration.loadConfiguration(reader).getString("missing-mod"));
        } catch (IOException exception) {
            throw new IllegalStateException("无法读取插件内置消息文件。", exception);
        }
        var messages = new YamlConfiguration();
        try {
            messages.load(new File(plugin.getDataFolder(), "messages.yml"));
            String configured = messages.getString("missing-mod");
            missingMod = configured == null || configured.isBlank()
                    || LegacyGuardMessages.OLD_DEFAULT_MESSAGES.contains(configured) ? defaultMessage : configured;
        } catch (Exception exception) {
            missingMod = defaultMessage;
            plugin.getLogger().warning("消息文件读取失败，已使用内置提示。");
        }
    }

    long timeoutTicks() {
        return timeoutTicks;
    }

    long consentTimeoutTicks() { return consentTimeoutTicks; }

    String missingMod() {
        return missingMod;
    }
}
