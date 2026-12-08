package cloudxmcapi.bootstrap.fabric.v1.mixin;

import cloudxmcapi.bootstrap.fabric.v1.device.ClientConsentGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft 1.21.11 的连接入口；在网络连接开始前允许玩家拒绝。 */
@Mixin(targets = "net.minecraft.class_412", remap = false)
public abstract class ConsentConnectMixin {
    @Inject(method = "method_36877", at = @At("HEAD"), cancellable = true, remap = false)
    private static void cloudx$consentBeforeConnect(CallbackInfo callback) {
        if (!ClientConsentGate.prepare()) callback.cancel();
    }
}

