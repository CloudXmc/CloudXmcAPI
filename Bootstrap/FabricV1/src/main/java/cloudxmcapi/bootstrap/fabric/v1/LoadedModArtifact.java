package cloudxmcapi.bootstrap.fabric.v1;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.ClassReader;
import cloudxmcapi.bootstrap.fabric.v1.ModSignatureCatalog.Presence;

/** 只读 Loader 已加载容器的限定资源；不 Class.forName，不触发第三方静态初始化。 */
final class LoadedModArtifact implements ModSignatureCatalog.Artifact {
    private final ModContainer mod;
    LoadedModArtifact(ModContainer mod) { this.mod=mod; }
    @Override public String id() { return mod.getMetadata().getId(); }

    @Override public Presence coreClass(String internalName) {
        try {
            Optional<Path> path=mod.findPath(internalName+".class");
            if (!path.isPresent()) return Presence.MISSING;
            byte[] bytes=read(path.get(), 1024*1024);
            return internalName.equals(new ClassReader(bytes).getClassName()) ? Presence.VALID : Presence.INVALID;
        } catch (Exception invalid) { return Presence.INVALID; }
    }

    @Override public Presence declaredMixin(String file, String expectedPackage) {
        try {
            Optional<Path> metadata=mod.findPath("fabric.mod.json");
            Optional<Path> config=mod.findPath(file);
            if (!metadata.isPresent() || !config.isPresent()) return Presence.MISSING;
            JsonObject root=json(metadata.get());
            if (!root.has("mixins") || !root.get("mixins").isJsonArray()) return Presence.MISSING;
            boolean declared=false;
            for (JsonElement item : root.getAsJsonArray("mixins")) {
                if (item.isJsonPrimitive() && file.equals(item.getAsString())) declared=true;
                else if (item.isJsonObject()) {
                    JsonObject object=item.getAsJsonObject();
                    if (object.has("config") && file.equals(object.get("config").getAsString())
                            && (!object.has("environment") || "*".equals(object.get("environment").getAsString())
                            || "client".equals(object.get("environment").getAsString()))) declared=true;
                }
            }
            if (!declared) return Presence.MISSING;
            JsonObject mixin=json(config.get());
            if (!mixin.has("package") || !expectedPackage.equals(mixin.get("package").getAsString())) return Presence.INVALID;
            for (String key : new String[]{"mixins", "client"}) {
                JsonElement value=mixin.get(key);
                if (value != null && value.isJsonArray()) {
                    JsonArray entries=value.getAsJsonArray();
                    if (entries.size()>0) return Presence.VALID;
                }
            }
            return Presence.MISSING;
        } catch (Exception invalid) { return Presence.INVALID; }
    }

    private static JsonObject json(Path path) throws Exception {
        return new JsonParser().parse(new String(read(path,128*1024),StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] read(Path path, int limit) throws Exception {
        if (Files.size(path)>limit) throw new java.io.IOException("resource-limit");
        try (InputStream stream=Files.newInputStream(path)) {
            byte[] bytes=stream.readNBytes(limit+1);
            if(bytes.length>limit) throw new java.io.IOException("resource-limit");
            return bytes;
        }
    }
}
