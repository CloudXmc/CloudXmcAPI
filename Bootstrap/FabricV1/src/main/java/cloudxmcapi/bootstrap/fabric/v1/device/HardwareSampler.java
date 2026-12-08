package cloudxmcapi.bootstrap.fabric.v1.device;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 只在明确同意后调用。原始硬件值仅用于本机摘要，不写日志、不落盘。 */
final class HardwareSampler {
    private HardwareSampler() {}

    static String sampleBaseDigest() throws Exception {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String> values = new ArrayList<>();
        if (os.contains("win")) {
            String command = "$ErrorActionPreference='Stop'; [Console]::OutputEncoding=[Text.UTF8Encoding]::new($false); "
                    + "(Get-CimInstance Win32_ComputerSystemProduct -OperationTimeoutSec 3).UUID; "
                    + "(Get-CimInstance Win32_BaseBoard -OperationTimeoutSec 3).SerialNumber";
            addLines(values, run("powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive",
                    "-WindowStyle", "Hidden", "-Command", command));
        } else if (os.contains("linux")) {
            readDmi(values, "/sys/class/dmi/id/product_uuid");
            readDmi(values, "/sys/class/dmi/id/board_serial");
        } else if (os.contains("mac")) {
            Matcher matcher = Pattern.compile("\\\"IOPlatformUUID\\\"\\s*=\\s*\\\"([^\\\"]+)\\\"")
                    .matcher(run("/usr/sbin/ioreg", "-rd1", "-c", "IOPlatformExpertDevice"));
            if (matcher.find()) add(values, matcher.group(1));
        }
        if (values.isEmpty()) throw new IllegalStateException("hardware-unavailable");
        return hash("cloudxmcapi-hardware-v1\n" + String.join("\n", values));
    }

    static String hash(String value) throws Exception {
        byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder out = new StringBuilder(64);
        for (byte b : bytes) out.append(String.format(Locale.ROOT, "%02x", b & 255));
        return out.toString();
    }

    private static void readDmi(List<String> values, String file) {
        try (InputStream stream = Files.newInputStream(Paths.get(file))) {
            add(values, new String(readLimited(stream, 1024), StandardCharsets.UTF_8));
        } catch (Exception ignored) {
            // 无权限时不绕过操作系统限制，另一个可用采样项仍可独立工作。
        }
    }

    private static String run(String... command) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        try {
            if (!process.waitFor(8L, TimeUnit.SECONDS)) throw new IllegalStateException("hardware-timeout");
            if (process.exitValue() != 0) throw new IllegalStateException("hardware-unavailable");
            try (InputStream input = process.getInputStream()) {
                return new String(readLimited(input, 16384), StandardCharsets.UTF_8);
            }
        } finally {
            process.destroyForcibly();
        }
    }

    private static byte[] readLimited(InputStream input, int max) throws Exception {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[512];
        int count;
        while ((count = input.read(buffer, 0, Math.min(buffer.length, max - output.size() + 1))) != -1) {
            output.write(buffer, 0, count);
            if (output.size() > max) throw new IllegalStateException("hardware-output-limit");
        }
        return output.toByteArray();
    }

    private static void addLines(List<String> values, String text) {
        for (String line : text.split("\\R")) add(values, line);
    }

    private static void add(List<String> values, String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        String compact = normalized.replaceAll("[^a-z0-9]", "");
        if (compact.length() < 5 || compact.matches("0+|f+")
                || compact.matches("unknown|none|defaultstring|tobefilledbyoem|notapplicable|systemserialnumber")) return;
        values.add(normalized);
    }
}

