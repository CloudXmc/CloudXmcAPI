package cn.cloudxmc.protocol;

/** 设备回报只接受 64 位十六进制摘要，不接受原始设备标识。 */
public final class DeviceFingerprintProtocol {
    private static final String ANY = "|cloudxmcapi-device:";
    public static final String PREFIX = "|cloudxmcapi-device:1:";
    private DeviceFingerprintProtocol() {}
    public static String marker(String fingerprint) {
        return PREFIX + (valid(fingerprint) ? fingerprint : "unavailable") + "|";
    }
    public static String parse(String brand) {
        if (brand == null || brand.length() > ClientScanProtocol.MAX_BRAND_LENGTH) return null;
        int at = brand.indexOf(ANY);
        if (at < 0 || !brand.startsWith(PREFIX, at) || brand.indexOf(ANY, at + 1) >= 0) return null;
        int start = at + PREFIX.length();
        int end = brand.indexOf('|', start);
        if (end < 0 || end - start != 64) return null;
        String result = brand.substring(start, end);
        return valid(result) ? result : null;
    }
    public static boolean valid(String value) {
        if (value == null || value.length() != 64) return false;
        for (int i=0;i<value.length();i++) {
            char c=value.charAt(i);
            if (!(c>='0' && c<='9') && !(c>='a' && c<='f')) return false;
        }
        return true;
    }
}

