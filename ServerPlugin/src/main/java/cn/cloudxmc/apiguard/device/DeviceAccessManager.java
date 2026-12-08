package cn.cloudxmc.apiguard.device;

import java.util.List;
import java.util.UUID;
import cn.cloudxmc.protocol.DeviceFingerprintProtocol;
import cn.cloudxmc.apiguard.detector.DetectionMessages;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;

/** 只处理摘要与持久快照，不持有 Player/World；踢出操作交由实体上下文调用者执行。 */
public final class DeviceAccessManager implements AutoCloseable {
    public record Decision(Component rejection, boolean firstVisit) {}
    private final DeviceAccessStore store;
    private final DeviceAccessSettings settings;
    private final DetectionMessages messages;

    public DeviceAccessManager(DeviceAccessStore store, DeviceAccessSettings settings, DetectionMessages messages) {
        this.store=store; this.settings=settings; this.messages=messages;
    }

    public Decision check(UUID id, String name, String brand, boolean blockedMod) {
        if (!settings.enabled()) return new Decision(null, false);
        String fingerprint=DeviceFingerprintProtocol.parse(brand);
        if (fingerprint==null) return new Decision(settings.requireFingerprint() ? messages.component("device-required") : null, false);
        String key=store.key(fingerprint);
        boolean first;
        try { first=store.enroll(id,name,key); }
        catch (IllegalStateException full) { return new Decision(messages.component("device-store-full"),false); }
        if (store.banned(key) || store.accountBanned(id)) return new Decision(messages.component("device-banned"), first);
        if (blockedMod && settings.autoBan()) {
            if (!store.ban(key,"blocked-mod")) return new Decision(messages.component("device-store-full"),first);
            return new Decision(messages.component("device-auto-banned"),first);
        }
        return new Decision(null, first && settings.firstJoinNotice());
    }

    public void manage(CommandSender sender, String operation, String name, String reason) {
        var found=store.find(name);
        if (found==null) { sender.sendMessage(messages.component("device-no-record","player",name)); return; }
        switch(operation) {
            case "deviceban" -> {
                if (!store.ban(found.getValue().key(),reason)) {
                    sender.sendMessage(messages.component("device-store-full")); return;
                }
                sender.sendMessage(messages.component("device-ban-done","player",name));
            }
            case "deviceunban" -> {
                store.unban(found.getValue().key());
                sender.sendMessage(messages.component("device-unban-done","player",name));
            }
            case "deviceforget" -> {
                store.forget(found.getKey());
                sender.sendMessage(messages.component("device-forget-done","player",name));
            }
            default -> sender.sendMessage(messages.component("device-usage"));
        }
    }

    public boolean banned(UUID id) {
        var profile=store.profile(id);
        return settings.enabled() && (store.accountBanned(id) || (profile!=null && store.banned(profile.key())));
    }
    public Component bannedMessage() { return messages.component("device-banned"); }
    public boolean requiresConsent() { return settings.enabled() && settings.requireFingerprint(); }
    public Component firstNotice() { return messages.component("first-join-notice"); }
    public List<String> names() { return store.names(); }
    @Override public void close() { store.close(); }
}

