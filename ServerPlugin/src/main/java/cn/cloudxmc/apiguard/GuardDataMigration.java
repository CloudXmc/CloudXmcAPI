package cn.cloudxmc.apiguard;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 新插件目录首次启用时保留原服务端设置。 */
final class GuardDataMigration {
    private GuardDataMigration() {}

    static void copyPreviousSettings(JavaPlugin plugin) {
        Path target = plugin.getDataFolder().toPath();
        Path source = target.resolveSibling("CloudXSkinLoaderGuard");
        if (!Files.isDirectory(source)) {
            return;
        }
        try {
            Files.createDirectories(target);
            copyIfMissing(source.resolve("config.yml"), target.resolve("config.yml"));
            copyIfMissing(source.resolve("messages.yml"), target.resolve("messages.yml"));
        } catch (IOException exception) {
            plugin.getLogger().warning("无法迁移旧版设置，请检查插件目录：" + exception.getMessage());
        }
    }

    private static void copyIfMissing(Path source, Path target) throws IOException {
        if (Files.isRegularFile(source) && Files.notExists(target)) {
            try {
                Files.copy(source, target);
            } catch (FileAlreadyExistsException ignored) {
                // 保留这次迁移期间生成的新设置。
            }
        }
    }
}
