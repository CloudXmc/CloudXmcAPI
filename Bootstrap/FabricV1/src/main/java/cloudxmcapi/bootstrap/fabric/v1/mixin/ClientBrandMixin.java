package cloudxmcapi.bootstrap.fabric.v1.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 将 fork 标识放入 Minecraft 标准 brand payload，供服务端必装插件识别。 */
@Mixin(targets = "net.minecraft.client.ClientBrandRetriever")
public abstract class ClientBrandMixin {
    private static final String REQUIRED_MOD_MARKER = "|cloudxmcapi:@MOD_VERSION@|";

    @Inject(method = "getClientModName", at = @At("RETURN"), cancellable = true)
    private static void cloudx$appendRequiredModMarker(CallbackInfoReturnable<String> callback) {
        String brand = callback.getReturnValue();
        if (brand != null) {
            String result = brand.contains(REQUIRED_MOD_MARKER) ? brand : brand + REQUIRED_MOD_MARKER;
            // 初始握手只发送版本。此前服务器的同意不授权向新服务器发送设备/检测信息。
            callback.setReturnValue(result);
        }
    }
}
