package cloudxmcapi.bootstrap.fabric.v1.mixin;

import cloudxmcapi.bootstrap.fabric.v1.ClientModDetector;
import cn.cloudxmc.protocol.ClientScanProtocol;
import cloudxmcapi.bootstrap.fabric.v1.device.ClientConsentGate;
import cloudxmcapi.utils.MinecraftUtil;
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
            if (ClientConsentGate.prepared() && !result.contains(ClientScanProtocol.MARKER_PREFIX)) {
                result += ClientModDetector.marker();
            }
            String serverAddress = null;
            if (ClientConsentGate.prepared()) {
                // 使用连接地址快照，不在品牌回调中再次 DNS 解析或打印解析异常。
                try { serverAddress = MinecraftUtil.getServerAddress(); }
                catch (RuntimeException ignored) { }
            }
            result += ClientConsentGate.marker(serverAddress);
            callback.setReturnValue(result);
        }
    }
}
