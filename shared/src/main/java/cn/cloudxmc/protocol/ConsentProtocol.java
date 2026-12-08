package cn.cloudxmc.protocol;

/**
 * 入服后同意流程使用的不可见握手标记。
 * 标记只携带流程状态，不包含原始硬件值。
 */
public final class ConsentProtocol {
    public static final String REQUEST_MARKER = "[cloudxmcapi-consent-request-v1]";
    public static final String ACCEPTED_MARKER = "|cloudxmcapi-consent:1|";

    private ConsentProtocol() {}

    public static boolean accepted(String brand) {
        return brand != null && brand.contains(ACCEPTED_MARKER);
    }
}
