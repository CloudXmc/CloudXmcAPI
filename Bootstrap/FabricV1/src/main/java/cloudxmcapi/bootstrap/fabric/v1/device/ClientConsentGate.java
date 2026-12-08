package cloudxmcapi.bootstrap.fabric.v1.device;

import cn.cloudxmc.protocol.ConsentProtocol;
import cn.cloudxmc.protocol.DeviceFingerprintProtocol;
import cloudxmcapi.bootstrap.fabric.v1.ClientModDetector;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import static cloudxmcapi.bootstrap.fabric.v1.device.ConsentPreferences.text;

/** 会话只由游戏线程修改；磁盘与明确同意后的采样交给可中断后台线程。 */
public final class ClientConsentGate {
    private static final Logger LOG = LoggerFactory.getLogger("CloudXmcAPI-consent");
    private static final List<String> PAGES = ConsentPreferences.pages();
    private static Session active;
    private static volatile String baseDigest;
    private ClientConsentGate() {}
    public static boolean prepare() { return baseDigest != null; }
    public static boolean prepared() { return baseDigest != null; }

    /** 包入口可能在 Netty 线程；只把文本和来源句柄交给游戏线程。 */
    public static void handleServerRequest(String message, Object network) {
        if (message == null || !message.startsWith(ConsentProtocol.REQUEST_MARKER)) return;
        String request = message.substring(ConsentProtocol.REQUEST_MARKER.length());
        if (!request.matches("[0-9a-f]{32}")) return;
        try { MinecraftConsentUi.execute(() -> begin(request, network)); }
        catch (Exception | LinkageError error) { LOG.error("无法安排游戏内许可界面", error); }
    }
    private static void begin(String request, Object network) {
        try {
            if (MinecraftConsentUi.handler(MinecraftConsentUi.client()) != network) return;
            if (active != null && active.network == network) return;
            clear();
            Session session = new Session(request, network, MinecraftConsentUi.address(network));
            active = session;
            startWorker(session, () -> {
                boolean saved = ConsentPreferences.accepted(session.server);
                onClient(session, () -> { session.saved = saved; session.ready = true; });
            });
        } catch (Exception | LinkageError error) { fail(active, error); }
    }
    /** tick TAIL：世界与入服加载结束后再打开，避免被地形加载界面覆盖。 */
    public static void tick(Object client) {
        Session session = active;
        if (session == null) return;
        try {
            if (MinecraftConsentUi.handler(client) != session.network) { clear(); return; }
            if (!session.ready || session.done || !MinecraftConsentUi.worldReady(client)) return;
            Object screen = MinecraftConsentUi.screen(client);
            if (screen != null) return;
            if (session.sampling) { showProgress(session); return; }
            if (session.saved) { accept(session); return; }
            showPage(session);
        } catch (Exception | LinkageError error) { fail(session, error); }
    }
    private static void showPage(Session session) throws Exception {
        final int page = session.page;
        boolean last = page == PAGES.size() - 1;
        session.screen = MinecraftConsentUi.confirm(text("title") + " (" + (page + 1) + "/" + PAGES.size() + ")",
                text("server") + session.server + "\n\n" + PAGES.get(page),
                text(last ? "agree" : "next"), text("decline"), answer -> {
                    if (!current(session) || session.page != page || session.sampling || session.done) return;
                    if (!answer) { decline(session); return; }
                    if (last) { accept(session); return; }
                    session.page++;
                    try { showPage(session); } catch (Exception | LinkageError error) { fail(session, error); }
                });
        MinecraftConsentUi.show(MinecraftConsentUi.client(), session.screen);
    }
    private static void accept(Session session) {
        if (!current(session) || session.sampling || session.done) return;
        session.sampling = true;
        try { showProgress(session); }
        catch (Exception | LinkageError error) { fail(session, error); return; }
        startWorker(session, () -> {
            // 必须已有本服务器当前政策的同意，或玩家点击最后一页的“同意”。
            if (Thread.currentThread().isInterrupted()) return;
            String sampled;
            try { sampled = HardwareSampler.sampleBaseDigest(); }
            catch (InterruptedException cancelled) { Thread.currentThread().interrupt(); return; }
            catch (Exception unavailable) { sampled = null; }
            if (Thread.currentThread().isInterrupted()) return;
            final String digest = sampled;
            final String scan = ClientModDetector.marker();
            onClient(session, () -> {
                if (session.done) return;
                try {
                    baseDigest = digest;
                    MinecraftConsentUi.command(session.network, "cloudxmcapi-consent " + session.request
                            + " accept " + marker(session.server) + " " + scan);
                    session.done = true;
                    closeOwnScreen(session);
                    // 完成回执后才保存；采样期间取消不会留下新的同意记录。
                    startWorker(session, () -> {
                        try { ConsentPreferences.save(session.server); }
                        catch (Exception error) { LOG.warn("同意记录未能保存，下次进服将重新询问"); }
                    });
                } catch (Exception | LinkageError error) { fail(session, error); }
            });
        });
    }
    private static void showProgress(Session session) throws Exception {
        session.screen = MinecraftConsentUi.confirm(text("sampling-title"), text("sampling"),
                text("wait"), text("decline"), answer -> { if (!answer) decline(session); });
        MinecraftConsentUi.show(MinecraftConsentUi.client(), session.screen);
    }
    private static void decline(Session session) {
        if (!current(session) || session.done) return;
        session.done = true;
        try { MinecraftConsentUi.command(session.network, "cloudxmcapi-consent " + session.request + " decline"); }
        catch (Exception error) { LOG.warn("无法发送拒绝回执", error); }
        try { MinecraftConsentUi.disconnect(session.network, text("declined")); }
        catch (Exception error) { LOG.error("无法断开拒绝许可的连接", error); }
        clear();
    }
    private static void fail(Session session, Throwable error) {
        LOG.error("游戏内许可流程失败（未自动同意，也不视为玩家拒绝）", error);
        if (!current(session)) return;
        session.done = true;
        try { MinecraftConsentUi.command(session.network, "cloudxmcapi-consent " + session.request + " error"); }
        catch (Exception failure) { LOG.warn("无法发送界面错误回执", failure); }
        try { MinecraftConsentUi.disconnect(session.network, text("failure")); }
        catch (Exception failure) { LOG.error("无法报告许可界面错误", failure); }
        clear();
    }
    private static boolean current(Session session) { return session != null && active == session; }
    private static void closeOwnScreen(Session session) throws Exception {
        Object client = MinecraftConsentUi.client();
        if (MinecraftConsentUi.screen(client) == session.screen) MinecraftConsentUi.show(client, null);
        session.screen = null;
    }
    private static void clear() {
        Session previous = active;
        active = null; baseDigest = null;
        if (previous != null && previous.worker != null) previous.worker.interrupt();
    }
    private static void startWorker(Session session, Runnable work) {
        session.worker = new Thread(() -> {
            try { work.run(); }
            catch (Exception | LinkageError error) { onClient(session, () -> fail(session, error)); }
        }, "CloudXmcAPI-consent");
        session.worker.setDaemon(true); session.worker.start();
    }
    private static void onClient(Session session, Runnable result) {
        try {
            MinecraftConsentUi.execute(() -> {
                if (!current(session)) return;
                try {
                    if (MinecraftConsentUi.handler(MinecraftConsentUi.client()) != session.network) { clear(); return; }
                    result.run();
                } catch (Exception | LinkageError error) { fail(session, error); }
            });
        } catch (Exception | LinkageError error) { LOG.error("无法返回游戏线程", error); }
    }
    public static String marker(String serverAddress) {
        String base = baseDigest;
        if (base == null || ConsentPreferences.normalize(serverAddress).isEmpty()) return DeviceFingerprintProtocol.marker(null);
        try { return DeviceFingerprintProtocol.marker(HardwareSampler.hash("cloudxmcapi-server-v1\n" + ConsentPreferences.normalize(serverAddress) + "\n" + base)); }
        catch (Exception error) { return DeviceFingerprintProtocol.marker(null); }
    }
    private static final class Session {
        final String request;
        final Object network;
        final String server;
        boolean ready, saved, sampling, done;
        int page;
        Object screen;
        Thread worker;
        Session(String request, Object network, String server) { this.request = request; this.network = network; this.server = server; }
    }
}
