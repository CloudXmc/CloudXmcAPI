package cloudxmcapi.bootstrap.fabric.v1.device;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** 许可文案与按服务器保存的选择；调用方必须在后台线程读写磁盘。 */
final class ConsentPreferences {
    private static final String POLICY_VERSION = "2";
    private static final Properties TEXT = loadText();
    private ConsentPreferences() {}
    static String text(String key) { return TEXT.getProperty(key, key); }
    static String normalize(String server) { return server == null ? "" : server.trim().toLowerCase(Locale.ROOT); }
    static Path path() { return FabricLoader.getInstance().getGameDir().resolve("CloudXmcAPI").resolve("consent.properties"); }
    private static String key(String server) throws Exception { return "server." + HardwareSampler.hash(normalize(server)); }
    static boolean accepted(String server) {
        if (normalize(server).isEmpty()) return false;
        try { return POLICY_VERSION.equals(read().getProperty(key(server))); }
        catch (Exception error) { return false; }
    }
    private static Properties read() throws Exception {
        Properties values = new Properties();
        if (Files.isRegularFile(path())) {
            try (java.io.InputStream in = Files.newInputStream(path())) { values.load(in); }
        }
        return values;
    }
    static void save(String server) throws Exception {
        if (normalize(server).isEmpty() || Thread.currentThread().isInterrupted()) return;
        Path path = path();
        Files.createDirectories(path.getParent());
        Properties values = read();
        // 旧界面/用途不明的记录不自动授权新政策。
        values.remove("accepted-policy"); values.remove("accepted-server");
        values.setProperty(key(server), POLICY_VERSION);
        Path temporary = Files.createTempFile(path.getParent(), "consent-", ".tmp");
        try {
            try (java.io.OutputStream out = Files.newOutputStream(temporary)) { values.store(out, "Explicit per-server consent; no hardware data"); }
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporary); }
    }
    /** 原生确认界面正文最多 15 行；短页保证完整呈现采样项和用途。 */
    static List<String> pages() {
        List<String> result = new ArrayList<>();
        for (String paragraph : text("notice").split("\n+")) {
            if (paragraph.trim().isEmpty()) continue;
            for (int start = 0; start < paragraph.length(); start += 150) {
                result.add(paragraph.substring(start, Math.min(start + 150, paragraph.length())));
            }
        }
        return Collections.unmodifiableList(result);
    }
    private static Properties loadText() {
        Properties values = new Properties();
        try (InputStreamReader in = new InputStreamReader(ConsentPreferences.class.getResourceAsStream("/cloudxmcapi-consent.properties"), StandardCharsets.UTF_8)) {
            values.load(in); return values;
        } catch (Exception error) { throw new IllegalStateException("Missing consent notice resource", error); }
    }
}
