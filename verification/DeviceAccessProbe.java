import cn.cloudxmc.apiguard.ban.BanListSynchronizer;
import cn.cloudxmc.apiguard.ban.VanillaBanList;
import cn.cloudxmc.apiguard.device.DeviceAccessStore;
import cn.cloudxmc.protocol.DeviceFingerprintProtocol;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/** 所有指纹均为测试常量；不读取测试机真实硬件，不启动客户端采样。 */
public final class DeviceAccessProbe {
    private static int assertions;
    private static final Logger LOG = Logger.getLogger("DeviceAccessProbe");
    private static final UUID A = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID B = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID UNKNOWN = UUID.fromString("00000000-0000-4000-8000-000000000003");
    private static void check(boolean test, String label) { assertions++; if(!test) throw new AssertionError(label); }
    private static String entry(UUID id, String expiry) { return "{\"uuid\":\""+id+"\",\"name\":\"Fixture\",\"expires\":\""+expiry+"\"}"; }
    private static void invalid(String json) throws Exception {
        boolean rejected=false;
        try { VanillaBanList.parse(json,0); } catch(java.io.IOException good) { rejected=true; }
        check(rejected,"Reject malformed file: "+json.substring(0,Math.min(80,json.length())));
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); Files.createDirectories(root);
        check(VanillaBanList.parse("[]",0).isEmpty(),"Empty snapshot");
        check(VanillaBanList.parse("["+entry(A,"forever")+"]",0).get(A)==Long.MAX_VALUE,"Permanent historic ban");
        long instant=java.time.Instant.parse("2030-01-01T00:00:00Z").toEpochMilli();
        String expiry="2030-01-01 08:00:00 +0800";
        check(VanillaBanList.parse("["+entry(A,expiry)+"]",0).get(A)==instant,"Temporary ban timezone");
        check(VanillaBanList.parse("["+entry(A,expiry)+"]",instant).isEmpty(),"Exact expiry boundary");
        check(VanillaBanList.parse("["+entry(A,"forever")+","+entry(A,expiry)+"]",0).get(A)==Long.MAX_VALUE,"Duplicate bans retain longest");
        for(String text:List.of("", "null", "{}", "[", "[{}]", "[] trailing", "["+entry(A,"tomorrow")+"]",
                "["+entry(A,"2030-02-30 00:00:00 +0000")+"]", "[{\"uuid\":\"x\",\"expires\":\"forever\"}]",
                "[{\"uuid\":\""+A+"\",\"expires\":null}]", "[{\"uuid\":\""+A+"\",\"expires\":\"forever\",\"expires\":\"forever\"}]")) invalid(text);
        String client="a".repeat(64);
        String marker=DeviceFingerprintProtocol.marker(client);
        check(client.equals(DeviceFingerprintProtocol.parse("fabric"+marker)),"Valid device protocol");
        for(String text:List.of("",marker+marker,marker.replace(":1:",":2:"),marker.replace(client,"a".repeat(63)),
                marker.replace(client,client.toUpperCase()),DeviceFingerprintProtocol.marker(null),"x".repeat(1100)+marker)) {
            check(DeviceFingerprintProtocol.parse(text)==null,"Malformed device protocol");
        }
        Path folder=root.resolve("store");
        String key;
        long soon=System.currentTimeMillis()+2000;
        try(DeviceAccessStore store=new DeviceAccessStore(folder,LOG,180,100,100,Runnable::run)) {
            key=store.key(client);
            check(!key.equals(client) && key.matches("[0-9a-f]{64}"),"HMAC stored key, not client hash");
            check(store.enroll(A,"Alpha",key),"First enrollment");
            check(!store.enroll(A,"Alpha",key),"Repeat enrollment");
            store.enroll(B,"Beta",key);
            store.replaceVanillaBans(Map.of(A,soon,UNKNOWN,Long.MAX_VALUE));
            check(store.banned(key) && store.accountBanned(A),"Existing record expands historic ban");
            check(store.accountBanned(UNKNOWN) && store.profile(UNKNOWN)==null,"Historic account without hardware stays account-only");
            check(store.ban(key,"manual"),"Manual ban independent");
            store.replaceVanillaBans(Map.of());
            check(store.banned(key),"Pardon does not remove independent manual ban");
            store.unban(key);
            check(!store.banned(key),"Both sources removed");
            store.replaceVanillaBans(Map.of(A,soon));
            check(store.banned(key),"Temporary device link active");
        }
        try(DeviceAccessStore store=new DeviceAccessStore(folder,LOG,180,100,100,Runnable::run)) {
            check(store.key(client).equals(key),"Secret stable after restart");
            check(store.profile(A)!=null && store.profile(B)!=null,"Profiles survive restart");
            store.replaceVanillaBans(Map.of(A,System.currentTimeMillis()+40));
            Thread.sleep(70);
            check(!store.banned(key),"Expiry is checked even before next successful file poll");
            store.replaceVanillaBans(Map.of(A,Long.MAX_VALUE));
            store.forget(A);
            check(store.banned(key) && store.profile(A)==null,"Forget does not pardon source");
        }
        try(DeviceAccessStore store=new DeviceAccessStore(folder,LOG,180,100,100,Runnable::run)) {
            check(store.banned(key),"Ban link survives forgotten profile and restart");
            Path banFile=root.resolve("banned-players.json");
            AtomicInteger updates=new AtomicInteger();
            try(BanListSynchronizer sync=new BanListSynchronizer(banFile,store,LOG,updates::incrementAndGet)) {
                sync.poll(); check(!sync.ready(),"Missing initial file is not clean");
                Files.writeString(banFile,"["+entry(UNKNOWN,"forever")+"]");
                sync.poll(); check(sync.ready() && updates.get()==1,"Initial historic sync");
                check(!store.banned(key),"Valid file replaces stale persistent links");
                Files.writeString(banFile,"["+entry(B,"forever")+"]");
                sync.poll(); check(store.banned(key),"Offline known profile expands ban");
                Files.writeString(banFile,"["); sync.poll();
                check(store.banned(key),"Partial file cannot pardon");
                Files.delete(banFile); sync.poll();
                check(store.banned(key),"Missing file cannot pardon");
                Files.writeString(banFile,"[]"); sync.poll();
                check(!store.banned(key),"Pardon removes linked device source");
                int count=updates.get(); sync.poll(); check(updates.get()==count,"Unchanged snapshot creates no kick fanout");
                sync.close(); Files.writeString(banFile,"["+entry(B,"forever")+"]"); sync.poll();
                check(!store.banned(key),"Closed sync cannot call back");
            }
        }
        try(DeviceAccessStore cap=new DeviceAccessStore(root.resolve("caps"),LOG,180,1,1,Runnable::run)) {
            cap.enroll(A,"Alpha",key);
            boolean full=false; try {cap.enroll(B,"Beta",key);}catch(IllegalStateException good){full=true;}
            check(full,"Profile capacity");
            cap.ban(key,"manual"); check(!cap.ban("b".repeat(64),"overflow"),"Ban capacity");
            boolean tooMany=false; try {cap.replaceVanillaBans(Map.of(A,Long.MAX_VALUE,B,Long.MAX_VALUE));}catch(IllegalStateException good){tooMany=true;}
            check(tooMany,"Source ban capacity");
        }
        Path historical=root.resolve("old-profiles"); Files.createDirectories(historical);
        Files.writeString(historical.resolve("device-records.yml"),"secret: '"+"1".repeat(64)+"'\nprofiles:\n  "+A+":\n    name: Alpha\n    key: '"+key+"'\n    last-seen: 1\n  "+B+":\n    name: Beta\n    key: '"+"c".repeat(64)+"'\n    last-seen: 1\n");
        try(DeviceAccessStore old=new DeviceAccessStore(historical,LOG,1,100,100,Runnable::run)) {
            check(old.profile(A)!=null,"Defer retention until original bans are known");
            old.replaceVanillaBans(Map.of(A,Long.MAX_VALUE));
            check(old.profile(A)!=null && old.banned(key),"Keep historical banned player's only device record");
            check(old.profile(B)==null,"Prune truly expired non-banned profile");
        }
        Path concurrent=root.resolve("concurrent");
        var disk=Executors.newSingleThreadExecutor();
        DeviceAccessStore active=new DeviceAccessStore(concurrent,LOG,180,2000,2000,disk::execute);
        try(var workers=Executors.newFixedThreadPool(4)) {
            for(int worker=0;worker<4;worker++) {
                int offset=worker*100;
                workers.submit(()->{for(int i=0;i<100;i++) {
                    UUID id=new UUID(5L,offset+i);
                    active.enroll(id,"Fixture"+(offset+i),key);
                    active.names(); active.find("Fixture3"); active.banned(key);
                }});
            }
            workers.shutdown(); check(workers.awaitTermination(15,TimeUnit.SECONDS),"Concurrent mutations terminate");
        }
        active.close();
        disk.shutdown(); check(disk.awaitTermination(15,TimeUnit.SECONDS),"Async writer has no late work after close");
        try(DeviceAccessStore reopened=new DeviceAccessStore(concurrent,LOG,180,2000,2000,Runnable::run)) {
            check(reopened.names().size()==400,"Final flush contains all concurrent enrollments");
        }
        String saved=Files.readString(folder.resolve("device-records.yml"));
        check(!saved.contains(client),"Client hash absent from disk");
        System.out.println("VERIFIED: "+assertions+" device / ban-file assertions; only synthetic hardware fixtures used.");
    }
}
