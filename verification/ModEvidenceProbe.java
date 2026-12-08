import cloudxmcapi.bootstrap.fabric.v1.ModSignatureCatalog;
import cloudxmcapi.bootstrap.fabric.v1.ModSignatureCatalog.*;
import cn.cloudxmc.protocol.ClientScanProtocol;
import cn.cloudxmc.protocol.ClientScanProtocol.*;
import java.util.*;
import cn.cloudxmc.apiguard.detector.ModAdmissionPolicy;

/** 匹配决策纯函数检查：跨容器线索不能拼成高置信命中。 */
public final class ModEvidenceProbe {
    private static int assertions;
    private static final String A="meteordevelopment/meteorclient/MeteorClient";
    private static final String B="meteordevelopment/meteorclient/systems/modules/Modules";
    private static void check(boolean ok,String label){assertions++;if(!ok)throw new AssertionError(label);}
    private record Fixture(String id,Set<String> classes,Presence mixin) implements Artifact {
        @Override public Presence coreClass(String name){return classes.contains(name)?Presence.VALID:Presence.MISSING;}
        @Override public Presence declaredMixin(String file,String pack){return file.equals("meteor-client.mixins.json")?mixin:Presence.MISSING;}
    }
    private static Match inspect(Artifact... containers){return ClientScanProtocol.parse(ModSignatureCatalog.inspect(Arrays.asList(containers))).match(Rule.METEOR);}
    public static void main(String[] args){
        check(inspect()==Match.NOT_DETECTED,"Empty mod set");
        check(inspect(new Fixture("meteor-client",Set.of(),Presence.MISSING))==Match.UNKNOWN,"ID alone cannot convict");
        check(inspect(new Fixture("not-meteor-client",Set.of(),Presence.MISSING))==Match.NOT_DETECTED,"Similar ID not matched");
        check(inspect(new Fixture("renamed",Set.of(A),Presence.VALID))==Match.UNKNOWN,"Single class not matched");
        check(inspect(new Fixture("renamed",Set.of(A,B),Presence.MISSING))==Match.UNKNOWN,"Undeclared mixin not matched");
        check(inspect(new Fixture("renamed",Set.of(A,B),Presence.INVALID))==Match.UNKNOWN,"Wrong package not matched");
        check(inspect(new Fixture("meteor-client",Set.of(A,B),Presence.VALID))==Match.DETECTED,"Exact structure");
        check(inspect(new Fixture("renamed",Set.of(A,B),Presence.VALID))==Match.DETECTED,"Changed ID retains full evidence");
        check(inspect(new Fixture("piece_a",Set.of(A),Presence.VALID),new Fixture("piece_b",Set.of(B),Presence.VALID))==Match.UNKNOWN,"Do not combine across containers");
        check(inspect(new Fixture("meteor-client",Set.of(),Presence.MISSING),new Fixture("renamed",Set.of(A,B),Presence.VALID))==Match.DETECTED,"Confirmed result wins over incomplete clue");
        for(int i=0;i<1000;i++) check(inspect(new Fixture("harmless-client-"+i,Set.of("example/Client","example/Hack"),Presence.VALID))==Match.NOT_DETECTED,"No keyword classifier");
        Set<String> blocked=Set.of("meteor-client","liquidbounce");
        check(ModAdmissionPolicy.blockedNames(ClientScanProtocol.parse(ClientScanProtocol.encode(0,0x7f)),blocked).isEmpty(),"Server does not auto-block uncertain evidence");
        check(ModAdmissionPolicy.blockedNames(ClientScanProtocol.parse(ClientScanProtocol.encode(1,2)),blocked).equals(List.of("Meteor Client")),"Server blocks only confirmed configured rule");
        check(ModAdmissionPolicy.blockedNames(ClientScanProtocol.parse(ClientScanProtocol.encode(1,0)),Set.of()).isEmpty(),"Removed rule is allowed");
        check(ModAdmissionPolicy.blockedNames(ClientScanProtocol.parse("bad report"),blocked).isEmpty(),"Missing report not misattributed as cheat hit");
        System.out.println("VERIFIED: "+assertions+" mod evidence checks, including no cross-container or keyword convictions.");
    }
}
