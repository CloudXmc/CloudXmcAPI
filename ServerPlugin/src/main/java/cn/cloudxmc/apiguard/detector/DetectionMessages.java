package cn.cloudxmc.apiguard.detector;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** 检测提示独立配置，参数按纯文本插入，避免玩家名称成为 MiniMessage 标记。 */
public final class DetectionMessages {
    private final YamlConfiguration messages;

    public DetectionMessages(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "detection-messages.yml");
        if (!file.isFile()) plugin.saveResource("detection-messages.yml", false);
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                plugin.getResource("detection-messages.yml")), StandardCharsets.UTF_8)) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(reader);
            messages = YamlConfiguration.loadConfiguration(file);
            messages.setDefaults(defaults);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("检测消息默认资源读取失败", exception);
        }
    }

    public Component component(String key, String... parameters) {
        TagResolver.Builder tags = TagResolver.builder();
        for (int i = 0; i + 1 < parameters.length; i += 2) {
            tags.resolver(Placeholder.unparsed(parameters[i], parameters[i + 1]));
        }
        return MiniMessage.miniMessage().deserialize(text(key), tags.build());
    }

    public String text(String key) {
        return Objects.requireNonNull(messages.getString(key), key);
    }

    public String log(String player, String matches) {
        return text("log-match").replace("<player>", player).replace("<matches>", matches);
    }
}

