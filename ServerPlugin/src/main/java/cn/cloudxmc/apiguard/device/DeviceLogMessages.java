package cn.cloudxmc.apiguard.device;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

/** 存储与异步联动只使用资源文案，不依赖插件实例或 Bukkit 实时配置对象。 */
public final class DeviceLogMessages {
    private static final Map<String, String> TEXT = load();
    private DeviceLogMessages() {}
    public static String text(String key) { return java.util.Objects.requireNonNull(TEXT.get(key), key); }
    private static Map<String, String> load() {
        Properties text = new Properties();
        try (var reader = new InputStreamReader(java.util.Objects.requireNonNull(
                DeviceLogMessages.class.getResourceAsStream("/device-log-messages.properties")), StandardCharsets.UTF_8)) {
            text.load(reader);
            return text.stringPropertyNames().stream().collect(Collectors.toUnmodifiableMap(key -> key, text::getProperty));
        } catch (java.io.IOException exception) { throw new IllegalStateException("device-log-resource", exception); }
    }
}
