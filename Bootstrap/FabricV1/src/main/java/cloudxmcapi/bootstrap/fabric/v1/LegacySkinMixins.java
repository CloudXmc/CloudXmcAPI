package cloudxmcapi.bootstrap.fabric.v1;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;

import cloudxmcapi.bootstrap.BootstrapLogger;
import cloudxmcapi.bootstrap.util.ReflectionUtils;
import org.spongepowered.asm.mixin.FabricUtil;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.transformer.Config;
import org.spongepowered.asm.service.IMixinService;

/** 只停用已知旧皮肤模组的 Mixin 配置，避免同一方法被重复改写。 */
final class LegacySkinMixins {
    private LegacySkinMixins() {}

    @SuppressWarnings("unchecked")
    static void suppress() {
        try {
            Field allConfigs = ReflectionUtils.findField(Config.class, "allConfigs");
            int disabledCount = 0;
            for (Config handle : ((Map<String, Config>) allConfigs.get(null)).values()) {
                IMixinConfig config = handle.getConfig();
                if (isLegacySkinConfig(FabricUtil.getModId(config), config.getName())) {
                    disable(config);
                    disabledCount++;
                    BootstrapLogger.LOGGER.info("CloudXmcAPI runtime-disabled legacy skin mixin: " + config.getName());
                }
            }
            if (disabledCount > 0) {
                BootstrapLogger.LOGGER.info("CloudXmcAPI automatically disabled " + disabledCount
                        + " legacy skin mixin configuration(s); legacy JAR files are left untouched.");
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("无法将 CloudXmcAPI 设为皮肤加载优先项", exception);
        }
    }

    private static boolean isLegacySkinConfig(String modId, String configName) {
        return ("customskinloader".equals(modId) && "mixins.customskinloader.json".equals(configName))
                || ("customskinloader-bootstrap".equals(modId)
                    && "customskinloader.bootstrap.fabric.v1.mixins.json".equals(configName))
                || ("cloudskinloader-bootstrap".equals(modId)
                    && "cloudskinloader.bootstrap.fabric.v1.mixins.json".equals(configName));
    }

    private static void disable(IMixinConfig config) throws ReflectiveOperationException {
        Class<?> configType = config.getClass();
        Field plugin = ReflectionUtils.findField(configType, "plugin");
        Object existingHandle = plugin.get(config);
        Object disabledHandle = null;
        // 所有配置的 onLoad 完成后，Mixin 才会准备注入。已选中的旧配置也要移除回调句柄。
        if (existingHandle != null) {
            Constructor<?> constructor = existingHandle.getClass().getDeclaredConstructor(configType, IMixinService.class, String.class);
            constructor.setAccessible(true);
            Object service = ReflectionUtils.findField(configType, "service").get(config);
            disabledHandle = constructor.newInstance(config, service, null);
        }
        ReflectionUtils.findField(configType, "pluginClassName").set(config, null);
        ReflectionUtils.findField(configType, "mixinClasses").set(config, null);
        ReflectionUtils.findField(configType, "mixinClassesClient").set(config, null);
        ReflectionUtils.findField(configType, "mixinClassesServer").set(config, null);
        if (disabledHandle != null) {
            plugin.set(config, disabledHandle);
        }
    }
}
