package cn.cloudxmc.apiguard.device;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public record DeviceAccessSettings(boolean enabled, boolean requireFingerprint, boolean autoBan,
                                   boolean firstJoinNotice, int retentionDays, int maxProfiles, int maxBans,
                                   boolean syncVanillaBans, int syncIntervalSeconds) {
    public static DeviceAccessSettings load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "device-access.yml");
        if (!file.isFile()) plugin.saveResource("device-access.yml", false);
        try (var reader = new InputStreamReader(Objects.requireNonNull(plugin.getResource("device-access.yml")), StandardCharsets.UTF_8)) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            config.setDefaults(YamlConfiguration.loadConfiguration(reader));
            return new DeviceAccessSettings(config.getBoolean("enabled", true), config.getBoolean("require-fingerprint", true),
                    config.getBoolean("auto-ban-on-blocked-mod", false), config.getBoolean("first-join-notice", true),
                    Math.max(1, Math.min(3650, config.getInt("retention-days", 180))),
                    Math.max(1, Math.min(100000, config.getInt("max-profiles", 50000))),
                    Math.max(1, Math.min(100000, config.getInt("max-bans", 50000))),
                    config.getBoolean("ban-list-sync.enabled", true),
                    Math.max(1, Math.min(300, config.getInt("ban-list-sync.interval-seconds", 2))));
        } catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
    }
}

