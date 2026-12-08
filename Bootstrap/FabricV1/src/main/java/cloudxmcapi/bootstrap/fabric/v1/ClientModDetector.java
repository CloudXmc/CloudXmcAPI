package cloudxmcapi.bootstrap.fabric.v1;

import java.util.ArrayList;
import java.util.List;

import cn.cloudxmc.protocol.ClientScanProtocol;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** 明确同意后，从已加载模组容器生成一次结构核对快照，不执行第三方类。 */
public final class ClientModDetector {
    private static volatile String cachedMarker;

    private ClientModDetector() {}

    public static String marker() {
        String marker = cachedMarker;
        if (marker == null) {
            synchronized (ClientModDetector.class) {
                marker = cachedMarker;
                if (marker == null) {
                    List<LoadedModArtifact> artifacts = new ArrayList<>();
                    for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                        artifacts.add(new LoadedModArtifact(mod));
                    }
                    marker = ModSignatureCatalog.inspect(artifacts);
                    cachedMarker = marker;
                }
            }
        }
        return marker;
    }
}

