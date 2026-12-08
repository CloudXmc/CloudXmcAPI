import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import org.objectweb.asm.*;

/** 自制空类 / 空 Mixin 夹具：不下载、不运行真实外挂。 */
public final class EvidenceFixtureBuilder {
    private static final String[][] RULES={
        {"meteor-client","meteor-client.mixins.json","meteordevelopment.meteorclient.mixin","meteordevelopment/meteorclient/MeteorClient","meteordevelopment/meteorclient/systems/modules/Modules"},
        {"liquidbounce","liquidbounce.mixins.json","net.ccbluex.liquidbounce.injection.mixins","net/ccbluex/liquidbounce/LiquidBounce","net/ccbluex/liquidbounce/features/module/ModuleManager"},
        {"wurst","wurst.mixins.json","net.wurstclient.mixin","net/wurstclient/WurstClient","net/wurstclient/WurstInitializer"},
        {"bleachhack","bleachhack.mixins.json","org.bleachhack.mixin","org/bleachhack/BleachHack","org/bleachhack/module/ModuleManager"},
        {"streak-addon","streak.mixins.json","pwn.noobs.trouserstreak.mixin","pwn/noobs/trouserstreak/Trouser","pwn/noobs/trouserstreak/modules/AutoLavaCaster"},
        {"glazed","mixins.json","com.nnpg.glazed.mixins","com/nnpg/glazed/GlazedAddon","com/nnpg/glazed/modules/esp/AdvancedStashFinder"},
        {"baritone","mixins.baritone.json","baritone.launch.mixins","baritone/Baritone","baritone/behavior/PathingBehavior"}
    };
    private static byte[] emptyClass(String name, boolean mixin) {
        ClassWriter out=new ClassWriter(0);
        out.visit(Opcodes.V1_8,Opcodes.ACC_PUBLIC|Opcodes.ACC_ABSTRACT,name,null,"java/lang/Object",null);
        if(mixin) {
            var annotation=out.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;",false);
            var targets=annotation.visitArray("targets"); targets.visit(null,"net.minecraft.class_2960"); targets.visitEnd(); annotation.visitEnd();
        }
        out.visitEnd(); return out.toByteArray();
    }
    private static void add(ZipOutputStream zip,String name,byte[] value) throws Exception {
        zip.putNextEntry(new ZipEntry(name)); zip.write(value); zip.closeEntry();
    }
    public static void main(String[] args) throws Exception {
        Path mods=Path.of(args[0]); String mode=args[1]; Files.createDirectories(mods);
        for(String[] rule:RULES) {
            String id="renamed".equals(mode)?"fixture-renamed-"+rule[0]:rule[0];
            boolean idOnly="idonly".equals(mode);
            try(var zip=new ZipOutputStream(Files.newOutputStream(mods.resolve("opaque-"+rule[0]+"-fixture.jar")))) {
                String metadata="{\"schemaVersion\":1,\"id\":\""+id+"\",\"version\":\"1.0\",\"name\":\"Harmless structural fixture\",\"environment\":\"client\""
                        +(idOnly?"":",\"mixins\":[\""+rule[1]+"\"]")+"}";
                add(zip,"fabric.mod.json",metadata.getBytes(StandardCharsets.UTF_8));
                if(idOnly) continue;
                add(zip,rule[3]+".class",emptyClass(rule[3],false));
                if(!"partial".equals(mode)) add(zip,rule[4]+".class",emptyClass(rule[4],false));
                String mixinClass=rule[2].replace('.','/')+"/CloudXmcFixture";
                add(zip,mixinClass+".class",emptyClass(mixinClass,true));
                String config="{\"required\":true,\"package\":\""+rule[2]+"\",\"compatibilityLevel\":\"JAVA_8\",\"mixins\":[\"CloudXmcFixture\"]}";
                add(zip,rule[1],config.getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
