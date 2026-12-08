package cloudxmcapi.bootstrap.fabric.v1.device;

import java.awt.GraphicsEnvironment;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import net.fabricmc.loader.api.FabricLoader;
import cn.cloudxmc.protocol.DeviceFingerprintProtocol;

/** 在连接发起前征求同意；拒绝时不连接、不采样。不同策略版本会重新提示。 */
public final class ClientConsentGate {
    private static final String POLICY_VERSION = "1";
    private static volatile String baseDigest;
    private static final Properties TEXT = loadText();
    private ClientConsentGate() {}

    public static synchronized boolean prepare() {
        if (baseDigest != null) return true;
        if (GraphicsEnvironment.isHeadless()) return false;
        Path consent = FabricLoader.getInstance().getGameDir().resolve("CloudXmcAPI").resolve("consent.properties");
        try {
            Properties saved = new Properties();
            if (Files.isRegularFile(consent)) {
                try (java.io.InputStream in = Files.newInputStream(consent)) { saved.load(in); }
            }
            if (!POLICY_VERSION.equals(saved.getProperty("accepted-policy"))) {
                AtomicInteger answer = new AtomicInteger(JOptionPane.CLOSED_OPTION);
                Runnable prompt = () -> {
                    javax.swing.JTextArea notice = new javax.swing.JTextArea(TEXT.getProperty("notice"), 22, 58);
                    notice.setEditable(false);
                    notice.setLineWrap(true);
                    notice.setWrapStyleWord(true);
                    notice.setFont(javax.swing.UIManager.getFont("Label.font"));
                    notice.setCaretPosition(0);
                    answer.set(JOptionPane.showOptionDialog(null,
                            new javax.swing.JScrollPane(notice), TEXT.getProperty("title"),
                            JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE, null,
                            new Object[]{TEXT.getProperty("agree"), TEXT.getProperty("decline")}, TEXT.getProperty("decline")));
                };
                if (SwingUtilities.isEventDispatchThread()) prompt.run();
                else SwingUtilities.invokeAndWait(prompt);
                if (answer.get() != JOptionPane.YES_OPTION) return false;
                Files.createDirectories(consent.getParent());
                Path temporary = consent.resolveSibling("consent.properties.tmp");
                Properties accepted = new Properties();
                accepted.setProperty("accepted-policy", POLICY_VERSION);
                try (java.io.OutputStream out = Files.newOutputStream(temporary)) { accepted.store(out, "Explicit consent; no hardware data stored"); }
                Files.move(temporary, consent, StandardCopyOption.REPLACE_EXISTING);
            }
            // 采样发生在连接发起前，最多等待 8 秒；不会阻塞任何 Folia Region 线程。
            try {
                baseDigest = HardwareSampler.sampleBaseDigest();
            } catch (Exception failure) {
                baseDigest = "unavailable";
                JOptionPane.showMessageDialog(null, TEXT.getProperty("unavailable"), TEXT.getProperty("title"), JOptionPane.WARNING_MESSAGE);
            }
            return true;
        } catch (Exception failure) {
            JOptionPane.showMessageDialog(null, TEXT.getProperty("failure"), TEXT.getProperty("title"), JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public static String marker(String serverAddress) {
        String base = baseDigest;
        if (base == null || "unavailable".equals(base) || serverAddress == null || serverAddress.isBlank()) {
            return DeviceFingerprintProtocol.marker(null);
        }
        try {
            String scope = serverAddress.trim().toLowerCase(java.util.Locale.ROOT);
            return DeviceFingerprintProtocol.marker(HardwareSampler.hash("cloudxmcapi-server-v1\n" + scope + "\n" + base));
        } catch (Exception failure) {
            return DeviceFingerprintProtocol.marker(null);
        }
    }

    public static boolean prepared() { return baseDigest != null; }

    private static Properties loadText() {
        Properties text = new Properties();
        try (InputStreamReader in = new InputStreamReader(ClientConsentGate.class.getResourceAsStream("/cloudxmcapi-consent.properties"), StandardCharsets.UTF_8)) {
            text.load(in);
            return text;
        } catch (Exception exception) {
            throw new IllegalStateException("Missing consent notice resource", exception);
        }
    }
}

