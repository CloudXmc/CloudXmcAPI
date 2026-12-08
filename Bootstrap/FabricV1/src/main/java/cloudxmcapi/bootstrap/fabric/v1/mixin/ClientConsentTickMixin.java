package cloudxmcapi.bootstrap.fabric.v1.mixin;

import cloudxmcapi.bootstrap.fabric.v1.device.ClientConsentGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 只在客户端游戏线程检查世界就绪与许可界面生命周期。 */
@Mixin(targets = "net.minecraft.class_310")
public abstract class ClientConsentTickMixin {
    @Inject(method = "method_1574", at = @At("TAIL"), remap = false)
    private void cloudxmcapi$consentTick(CallbackInfo callback) {
        ClientConsentGate.tick(this);
    }
}
