package cloudxmcapi.bootstrap.fabric.v1.mixin;

import cloudxmcapi.bootstrap.fabric.v1.device.ClientConsentGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 服务器插件用不可见系统消息请求入服后的同意窗口。 */
@Mixin(targets = "net.minecraft.class_634")
public abstract class ClientConsentSystemChatMixin {
    @Inject(method = "method_43596", at = @At("HEAD"), cancellable = true, remap = false)
    private void cloudxmcapi$handleConsentRequest(@Coerce Object packet, CallbackInfo callback) {
        try {
            Object text = packet.getClass().getMethod("comp_763").invoke(packet);
            String message = (String) Class.forName("net.minecraft.class_2561").getMethod("getString").invoke(text);
            if (message.startsWith(cn.cloudxmc.protocol.ConsentProtocol.REQUEST_MARKER)) {
                callback.cancel();
                ClientConsentGate.handleServerRequest(message, this);
            }
        } catch (Exception error) {
            org.slf4j.LoggerFactory.getLogger("CloudXmcAPI-consent").error("无法读取系统消息许可请求", error);
        }
    }
}
