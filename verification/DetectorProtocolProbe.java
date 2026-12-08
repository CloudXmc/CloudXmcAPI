import cn.cloudxmc.protocol.ClientScanProtocol;
import cn.cloudxmc.protocol.ClientScanProtocol.*;
import java.util.*;
public class DetectorProtocolProbe {
    private static int assertions;
    private static void check(boolean ok, String why) { assertions++; if(!ok) throw new AssertionError(why); }
    public static void main(String[] args) {
        check(parse(null).state()==State.MISSING,"null");
        check(parse("fabric|cloudxmcapi:1.5.3|").state()==State.MISSING,"absent");
        String clear=encode(Collections.emptySet());
        check(clear.equals("|cloudxmcapi-scan:2:0:0|"),"zero");
        check(parse(clear).match(Rule.METEOR)==Match.NOT_DETECTED,"not detected");
        check(parse(null).match(Rule.METEOR)==Match.UNKNOWN,"missing not clean");
        check(parse(clear).match(Rule.KILLAURA)==Match.UNSUPPORTED,"unsupported not clean");
        String[] ids={"meteor-client","liquidbounce","wurst","bleachhack","streak-addon","glazed","baritone"};
        String all=encode(new HashSet<>(Arrays.asList(ids)));
        check(all.equals("|cloudxmcapi-scan:2:7f:0|"),"stable bits");
        Report uncertain=parse(ClientScanProtocol.encode(0,0x7f));
        check(uncertain.state()==State.REPORTED && uncertain.detectedNames().isEmpty(),"Uncertain is not detected");
        check(uncertain.match(Rule.METEOR)==Match.UNKNOWN && uncertain.uncertainMask()==0x7f,"Per-rule uncertainty");
        Report mixed=parse(ClientScanProtocol.encode(1,2));
        check(mixed.match(Rule.METEOR)==Match.DETECTED && mixed.match(Rule.LIQUIDBOUNCE)==Match.UNKNOWN,"Independent evidence bits");
        check(parse(all).detectedNames().size()==7,"all matches");
        for(int i=0;i<ids.length;i++) {
            Report r=parse(encode(Collections.singleton(ids[i])));
            check(r.mask()==1<<i && r.detectedNames().size()==1,"single "+ids[i]);
        }
        for(String fake:new String[]{"Meteor Client","not-meteor-client","meteor-client-copy","WURST","streak","anti-afk"})
            check(encode(Collections.singleton(fake)).equals(clear),"exact ID "+fake);
        for(String bad:new String[]{"|cloudxmcapi-scan:2:|","|cloudxmcapi-scan:2:80:0|","|cloudxmcapi-scan:2:0:ff|",
                "|cloudxmcapi-scan:2:000:0|","|cloudxmcapi-scan:2:7F:0|","|cloudxmcapi-scan:2:-1:0|",
                "|cloudxmcapi-scan:2:0|","|cloudxmcapi-scan:2:g:0|","|cloudxmcapi-scan:2:0:0",
                "|cloudxmcapi-scan:2:0:0||cloudxmcapi-scan:2:7f:0|","|cloudxmcapi-scan:1:0||cloudxmcapi-scan:2:0:0|",
                "x".repeat(1025),"|cloudxmcapi-scan:2:0:0\n|","|cloudxmcapi-scan:2:1:1|","|cloudxmcapi-scan:1:0|"})
            check(parse(bad).state()==State.INVALID,"reject malformed frame");
        Random rng=new Random(1053);
        for(int i=0;i<5000;i++) {StringBuilder s=new StringBuilder();int size=rng.nextInt(1300);for(int j=0;j<size;j++)s.append((char)rng.nextInt(128));parse(s.toString());}
        try {parse(all).detectedNames().clear();throw new AssertionError("mutable");}catch(UnsupportedOperationException expected){}
        System.out.println("VERIFIED: "+assertions+" protocol checks and 5,000 malformed inputs.");
    }
    private static Report parse(String s){return ClientScanProtocol.parse(s);}
    private static String encode(Set<String> s){return ClientScanProtocol.encode(s);}
}

