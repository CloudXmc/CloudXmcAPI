package cloudxmcapi.config;

import cloudxmcapi.log.Logger;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

/** 迁移旧发行版的本地皮肤和客户端标识。 */
public final class LegacyClientData {
    private LegacyClientData() {}

    public static void copyTo(Path target, Logger logger) {
        copyFrom(target.resolveSibling("CloudSkinLoader"), target, logger);
        copyFrom(target.resolveSibling("CustomSkinLoader"), target, logger);
    }

    private static void copyFrom(Path source, Path target, Logger logger) {
        Path oldLocalSkin = source.resolve("LocalSkin");
        Path newLocalSkin = target.resolve("LocalSkin");
        try {
            if (Files.isDirectory(oldLocalSkin, LinkOption.NOFOLLOW_LINKS)) {
                Files.walkFileTree(oldLocalSkin, new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                        if (attributes.isRegularFile()) {
                            copyIfMissing(file, newLocalSkin.resolve(oldLocalSkin.relativize(file)));
                        }
                        return FileVisitResult.CONTINUE;
                    }
                });
            }
            copyIfMissing(source.resolve("CustomSkinAPIPlus-ClientID"), target.resolve("CloudXmcAPIPlus-ClientID"));
        } catch (IOException exception) {
            logger.warning("无法迁移旧版客户端数据：" + exception.getMessage());
        }
    }

    private static void copyIfMissing(Path source, Path target) throws IOException {
        if (Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS) && Files.notExists(target)) {
            Files.createDirectories(target.getParent());
            try {
                Files.copy(source, target);
            } catch (FileAlreadyExistsException ignored) {
                // 保留已存在的用户文件。
            }
        }
    }
}
