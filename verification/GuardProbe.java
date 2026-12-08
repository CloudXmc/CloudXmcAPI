import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

public class GuardProbe {
    public static void main(String[] args) throws Exception {
        Class<?> plugin = Class.forName("cn.cloudxmc.apiguard.CloudXmcAPIGuardPlugin");
        Method check = plugin.getDeclaredMethod("hasRequiredBrand", String.class);
        check.setAccessible(true);
        String[] accepted = {"fabric|cloudxmcapi:1.5.14|", "fabric|cloudxmcapi:1.5.14", "fabric|cloudxmcapi:1.5.14-r1|"};
        String[] rejected = {null, "", "fabric", "fabric|cloudskinloader:1.5.14|", "fabric|cloudxmcapi:1.5.140|", "fabric|cloudxmcapi:1.5.13|"};
        for (String b : accepted) if (!(Boolean) check.invoke(null, b)) throw new AssertionError("Rejected " + b);
        for (String b : rejected) if ((Boolean) check.invoke(null, b)) throw new AssertionError("Accepted " + b);
        Class<?> legacy = Class.forName("cn.cloudxmc.apiguard.LegacyGuardMessages");
        var oldMessages = legacy.getDeclaredField("OLD_DEFAULT_MESSAGES");
        oldMessages.setAccessible(true);
        var texts = (java.util.List<?>) oldMessages.get(null);
        if (texts.size() != 9 || texts.stream().anyMatch(s -> s == null || s.toString().isBlank())) {
            throw new AssertionError("Historical messages missing");
        }
        String v11 = texts.get(7).toString();
        if (!v11.contains("CloudSkinLoader") || !v11.contains("CustomSkinLoader")) {
            throw new AssertionError("Historical v1.0.11 migration changed");
        }
        System.out.println("VERIFIED: 9 handshake cases and 9 historical default message signatures.");
    }
}
