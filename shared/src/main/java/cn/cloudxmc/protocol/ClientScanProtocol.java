package cn.cloudxmc.protocol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** 只回报固定规则命中位；两端共用同一源码，不上传完整模组清单。 */
public final class ClientScanProtocol {
    public static final String MARKER_PREFIX = "|cloudxmcapi-scan:2:";
    private static final String ANY_SCAN_PREFIX = "|cloudxmcapi-scan:";
    public static final int MAX_BRAND_LENGTH = 1024;

    /** bit 不得重排；新增规则需要升级协议号。空 ID 表示尚无可验证的识别特征。 */
    public enum Rule {
        METEOR("Meteor Client", 0, "meteor-client"),
        LIQUIDBOUNCE("LiquidBounce", 1, "liquidbounce"),
        WURST("Wurst Client", 2, "wurst"),
        BLEACHHACK("BleachHack", 3, "bleachhack"),
        TROUSER_STREAK("Trouser Streak", 4, "streak-addon"),
        GLAZED("Glazed", 5, "glazed"),
        BARITONE("Baritone", 6, "baritone"),
        KILLAURA("KillAura (Fabric)", -1, null),
        ARISTOIS("Aristois", -1, null),
        WORLD_DOWNLOADER("World Downloader", -1, null),
        LUMINA("Lumina", -1, null),
        COFFEE("Coffee Client", -1, null),
        ANTIAFK("AntiAFK", -1, null),
        TROUSER_NEWER_CHUNKS("Trouser Streak (NewerNewChunks)", -1, null),
        TROUSER_ANHERO("Trouser Streak (AnHero)", -1, null);

        private final String displayName;
        private final int bit;
        private final String modId;

        Rule(String displayName, int bit, String modId) {
            this.displayName = displayName;
            this.bit = bit;
            this.modId = modId;
        }

        public String displayName() { return displayName; }
        public String modId() { return modId; }
        public boolean supported() { return bit >= 0; }
        public int flag() { return supported() ? 1 << bit : 0; }
    }

    public enum State { REPORTED, MISSING, INVALID }
    public enum Match { DETECTED, NOT_DETECTED, UNSUPPORTED, UNKNOWN }

    public static final class Report {
        private final State state;
        private final int mask;
        private final int uncertain;

        private Report(State state, int mask) {
            this(state, mask, 0);
        }
        private Report(State state, int mask, int uncertain) {
            this.state = state;
            this.mask = mask;
            this.uncertain = uncertain;
        }

        public State state() { return state; }
        public int mask() { return mask; }
        public int uncertainMask() { return uncertain; }
        public Match match(Rule rule) {
            if (!rule.supported()) return Match.UNSUPPORTED;
            if (state != State.REPORTED) return Match.UNKNOWN;
            if ((uncertain & rule.flag()) != 0) return Match.UNKNOWN;
            return (mask & rule.flag()) != 0 ? Match.DETECTED : Match.NOT_DETECTED;
        }
        public List<String> detectedNames() {
            List<String> found = new ArrayList<>();
            for (Rule rule : Rule.values()) if (match(rule) == Match.DETECTED) found.add(rule.displayName());
            return Collections.unmodifiableList(found);
        }
    }

    private static final int KNOWN_MASK = 0x7f;

    private ClientScanProtocol() {}

    public static String encode(Set<String> loadedModIds) {
        int mask = 0;
        for (Rule rule : Rule.values()) {
            if (rule.supported() && loadedModIds.contains(rule.modId())) mask |= rule.flag();
        }
        return encode(mask, 0);
    }

    public static String encode(int confirmed, int uncertain) {
        if (((confirmed | uncertain) & ~KNOWN_MASK) != 0 || (confirmed & uncertain) != 0) {
            throw new IllegalArgumentException("invalid-evidence-mask");
        }
        return MARKER_PREFIX + Integer.toHexString(confirmed) + ":" + Integer.toHexString(uncertain) + "|";
    }

    public static Report parse(String brand) {
        if (brand == null) return new Report(State.MISSING, 0);
        if (brand.length() > MAX_BRAND_LENGTH) return new Report(State.INVALID, 0);
        int any = brand.indexOf(ANY_SCAN_PREFIX);
        if (any < 0) return new Report(State.MISSING, 0);
        if (!brand.startsWith(MARKER_PREFIX, any)
                || brand.indexOf(ANY_SCAN_PREFIX, any + 1) >= 0) return new Report(State.INVALID, 0);
        int start = any + MARKER_PREFIX.length();
        int end = brand.indexOf('|', start);
        if (end < 0 || end - start < 3 || end - start > 5) return new Report(State.INVALID, 0);
        String[] parts = brand.substring(start, end).split(":", -1);
        if (parts.length != 2) return new Report(State.INVALID, 0);
        int[] masks = new int[2];
        for (int p = 0; p < 2; p++) {
            if (parts[p].length() < 1 || parts[p].length() > 2) return new Report(State.INVALID, 0);
            for (int i = 0; i < parts[p].length(); i++) {
                char c = parts[p].charAt(i);
                if (!(c >= '0' && c <= '9') && !(c >= 'a' && c <= 'f')) return new Report(State.INVALID, 0);
                masks[p] = (masks[p] << 4) | Character.digit(c, 16);
            }
        }
        return ((masks[0] | masks[1]) & ~KNOWN_MASK) == 0 && (masks[0] & masks[1]) == 0
                ? new Report(State.REPORTED, masks[0], masks[1]) : new Report(State.INVALID, 0);
    }
}

