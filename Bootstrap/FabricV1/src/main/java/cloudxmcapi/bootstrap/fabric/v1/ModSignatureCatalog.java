package cloudxmcapi.bootstrap.fabric.v1;

import cn.cloudxmc.protocol.ClientScanProtocol;
import cn.cloudxmc.protocol.ClientScanProtocol.Rule;

/** 已核对官方源码的精确结构；同一容器内交叉确认，单个线索只记待核实。 */
public final class ModSignatureCatalog {
    public enum Presence { VALID, MISSING, INVALID }
    public interface Artifact {
        String id();
        Presence coreClass(String internalName);
        Presence declaredMixin(String filename, String expectedPackage);
    }
    private static final Signature[] SIGNATURES = {
        new Signature(Rule.METEOR, "meteor-client.mixins.json", "meteordevelopment.meteorclient.mixin",
                "meteordevelopment/meteorclient/MeteorClient", "meteordevelopment/meteorclient/systems/modules/Modules"),
        new Signature(Rule.LIQUIDBOUNCE, "liquidbounce.mixins.json", "net.ccbluex.liquidbounce.injection.mixins",
                "net/ccbluex/liquidbounce/LiquidBounce", "net/ccbluex/liquidbounce/features/module/ModuleManager"),
        new Signature(Rule.WURST, "wurst.mixins.json", "net.wurstclient.mixin",
                "net/wurstclient/WurstClient", "net/wurstclient/WurstInitializer"),
        new Signature(Rule.BLEACHHACK, "bleachhack.mixins.json", "org.bleachhack.mixin",
                "org/bleachhack/BleachHack", "org/bleachhack/module/ModuleManager"),
        new Signature(Rule.TROUSER_STREAK, "streak.mixins.json", "pwn.noobs.trouserstreak.mixin",
                "pwn/noobs/trouserstreak/Trouser", "pwn/noobs/trouserstreak/modules/AutoLavaCaster"),
        new Signature(Rule.GLAZED, "mixins.json", "com.nnpg.glazed.mixins",
                "com/nnpg/glazed/GlazedAddon", "com/nnpg/glazed/modules/esp/AdvancedStashFinder"),
        new Signature(Rule.BARITONE, "mixins.baritone.json", "baritone.launch.mixins",
                "baritone/Baritone", "baritone/behavior/PathingBehavior")
    };
    private ModSignatureCatalog() {}

    public static String inspect(Iterable<? extends Artifact> artifacts) {
        int confirmed = 0, uncertain = 0;
        for (Artifact artifact : artifacts) for (Signature signature : SIGNATURES) {
            Presence first = artifact.coreClass(signature.first);
            Presence second = artifact.coreClass(signature.second);
            boolean clue = signature.rule.modId().equals(artifact.id()) || first != Presence.MISSING || second != Presence.MISSING;
            if (!clue) continue;
            Presence mixin = artifact.declaredMixin(signature.file, signature.mixinPackage);
            if (first == Presence.VALID && second == Presence.VALID && mixin == Presence.VALID) confirmed |= signature.rule.flag();
            else uncertain |= signature.rule.flag();
        }
        return ClientScanProtocol.encode(confirmed, uncertain & ~confirmed);
    }

    private static final class Signature {
        final Rule rule;
        final String file, mixinPackage, first, second;
        Signature(Rule rule, String file, String mixinPackage, String first, String second) {
            this.rule=rule; this.file=file; this.mixinPackage=mixinPackage; this.first=first; this.second=second;
        }
    }
}
