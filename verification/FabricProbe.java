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
        if (!brand.contains("|cloudxmcapi:1.5.14|") || brand.contains("|cloudxmcapi-scan:")
                || brand.contains("|cloudxmcapi-device:") || brand.contains("|cloudskinloader:")) {
            throw new AssertionError("Unexpected client brand: " + brand);
        }
        Class<?> gate = Class.forName("cloudxmcapi.bootstrap.fabric.v1.device.ClientConsentGate", true, client);
        if ((Boolean)gate.getMethod("prepare").invoke(null)) throw new AssertionError("Client must not sample before consent");
        var digest = gate.getDeclaredField("baseDigest");
        digest.setAccessible(true);
        digest.set(null, "a".repeat(64)); // 测试夹具：绝不调用真实硬件采样。
        String scoped = (String)gate.getMethod("marker",String.class).invoke(null,"example.invalid:25565");
        String other = (String)gate.getMethod("marker",String.class).invoke(null,"other.invalid:25565");
        if (!scoped.matches("\\|cloudxmcapi-device:1:[0-9a-f]{64}\\|") || scoped.equals(other)) throw new AssertionError("Fingerprint scoping failed");
        brand = (String) brandClass.getMethod("getClientModName").invoke(null);
        if (brand.contains("|cloudxmcapi-scan:") || brand.contains("|cloudxmcapi-device:")) throw new AssertionError("Cached digest leaked into initial brand: " + brand);
        Class.forName("net.minecraft.class_634", false, client);
        Class.forName("net.minecraft.class_310", false, client);
        Path consentMixin = Path.of(".mixin.out/class/net/minecraft/class_634.class");
        String network = new String(Files.readAllBytes(consentMixin), StandardCharsets.ISO_8859_1);
        if (!network.contains("cloudxmcapi/bootstrap/fabric/v1/device/ClientConsentGate")) throw new AssertionError("System chat hook missing");
        String tick = new String(Files.readAllBytes(Path.of(".mixin.out/class/net/minecraft/class_310.class")), StandardCharsets.ISO_8859_1);
        if (!tick.contains("cloudxmcapi/bootstrap/fabric/v1/device/ClientConsentGate")) throw new AssertionError("Client tick hook missing");
        // 原生 UI 适配在真实客户端已有网络连接后才初始化；Knot 探针不能提前构造 Minecraft 注册表。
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
        System.out.println("VERIFIED: " + brand + "; both consent mixins loaded, no pre-consent/cross-server brand data, synthetic scoped digest; " + targets.size() + " game target classes contain no old skin hooks. Native UI adapter compile-verified; no real hardware sampled and no live server/render test.");
    }
}
