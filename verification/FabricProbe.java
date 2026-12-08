import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.knot.Knot;

public class FabricProbe {
    public static void main(String[] args) throws Exception {
        Knot knot = new Knot(EnvType.CLIENT);
        ClassLoader client = knot.init(args);
        var fabric = FabricLoader.getInstance();
        if (!fabric.isModLoaded("cloudxmcapi-bootstrap")) throw new AssertionError("Our mod missing");
        Class<?> brandClass = Class.forName("net.minecraft.client.ClientBrandRetriever", true, client);
        String brand = (String) brandClass.getMethod("getClientModName").invoke(null);
        if (!brand.contains("|cloudxmcapi:1.5.3|") || brand.contains("|cloudxmcapi-scan:")
                || !brand.contains("|cloudxmcapi-device:1:unavailable|") || brand.contains("|cloudskinloader:")) {
            throw new AssertionError("Unexpected client brand: " + brand);
        }
        Class<?> gate = Class.forName("cloudxmcapi.bootstrap.fabric.v1.device.ClientConsentGate", true, client);
        if ((Boolean)gate.getMethod("prepare").invoke(null)) throw new AssertionError("Headless client must not sample or connect");
        var digest = gate.getDeclaredField("baseDigest");
        digest.setAccessible(true);
        digest.set(null, "a".repeat(64)); // 测试夹具：绝不调用真实硬件采样。
        String scoped = (String)gate.getMethod("marker",String.class).invoke(null,"example.invalid:25565");
        String other = (String)gate.getMethod("marker",String.class).invoke(null,"other.invalid:25565");
        if (!scoped.matches("\\|cloudxmcapi-device:1:[0-9a-f]{64}\\|") || scoped.equals(other)) throw new AssertionError("Fingerprint scoping failed");
        brand = (String) brandClass.getMethod("getClientModName").invoke(null);
        if (!brand.contains("|cloudxmcapi-scan:2:" + System.getProperty("detector.expected", "0") + ":" + System.getProperty("detector.uncertain", "0") + "|")) throw new AssertionError("Missing accepted scan: " + brand);
        Class.forName("net.minecraft.class_412", false, client);
        String connect = new String(Files.readAllBytes(Path.of(".mixin.out/class/net/minecraft/class_412.class")), StandardCharsets.ISO_8859_1);
        if (!connect.contains("cloudxmcapi/bootstrap/fabric/v1/device/ClientConsentGate")) throw new AssertionError("Connection consent injection missing");
        Class<?> bootstrap = Class.forName("cloudxmcapi.bootstrap.fabric.v1.TransformerBootstrap", true, client);
        var supportField = bootstrap.getDeclaredField("SUPPORT");
        supportField.setAccessible(true);
        Object support = supportField.get(null);
        @SuppressWarnings("unchecked")
        Set<String> targets = (Set<String>) support.getClass().getMethod("getTargetClassNames").invoke(support);
        for (String target : targets) {
            Class.forName(target.replace('/', '.'), false, client);
            Path exported = Path.of(".mixin.out", "class", target.replace('.', '/') + ".class");
            String bytes = new String(Files.readAllBytes(exported), StandardCharsets.ISO_8859_1);
            if (bytes.contains("customskinloader/") || bytes.contains("cloudskinloader/")) {
                throw new AssertionError("Old skin implementation still injected: " + target);
            }
        }
        Path exported = Path.of(".mixin.out", "class", "net/minecraft/class_1071.class");
        String skin = new String(Files.readAllBytes(exported), StandardCharsets.ISO_8859_1);
        if (!skin.contains("cloudxmcapi/fake/FakeSkinManager")) throw new AssertionError("Our skin hook absent");
        System.out.println("VERIFIED: " + brand + "; consent connection hook, no pre-consent report, headless refusal, synthetic server-scoped digest; " + targets.size() + " game target classes contain no old skin hooks.");
    }
}
