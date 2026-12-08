package cloudxmcapi.plugin;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.ServiceLoader;

import com.google.common.collect.Lists;
import cloudxmcapi.CloudXmcAPI;
import cloudxmcapi.loader.GameProfileLoader;
import cloudxmcapi.loader.JsonAPILoader;
import cloudxmcapi.loader.LegacyLoader;
import cloudxmcapi.loader.MojangAPILoader;
import cloudxmcapi.loader.jsonapi.*;
import org.apache.commons.io.FileUtils;

public class PluginLoader {
    public static final ICloudXmcAPIPlugin[] DEFAULT_PLUGINS = new ICloudXmcAPIPlugin[]{
            new GameProfileLoader(),
            new MojangAPILoader(),
            new LegacyLoader(),
            new JsonAPILoader(new CloudXmcAPIProtocol()),
            new JsonAPILoader(new CloudXmcAPIPlus()),
            new JsonAPILoader(new UniSkinAPI()),
            new JsonAPILoader(new ElyByAPI()),
            new JsonAPILoader(new MinecraftCapesAPI()),
            new JsonAPILoader(new WynntilsAPI()),
    };
    public static final ArrayList<ICloudXmcAPIPlugin> PLUGINS = loadPlugins();

    private static ArrayList<ICloudXmcAPIPlugin> loadPlugins() {
        File pluginsDir = new File(CloudXmcAPI.DATA_DIR, "Plugins");
        ArrayList<URL> urls = new ArrayList<>();
        if (!pluginsDir.isDirectory()) {
            //noinspection ResultOfMethodCallIgnored
            pluginsDir.mkdirs();
        } else {
            for (File plugin : FileUtils.listFiles(pluginsDir, new String[]{"jar", "zip"}, false)) {
                try {
                    urls.add(plugin.toURI().toURL());
                    CloudXmcAPI.logger.info("Found a jar or zip file: " + plugin.getName());
                } catch (MalformedURLException ignored) {
                }
            }
        }
        ArrayList<ICloudXmcAPIPlugin> plugins = Lists.newArrayList(DEFAULT_PLUGINS);

        ServiceLoader<ICloudXmcAPIPlugin> sl = ServiceLoader.load(ICloudXmcAPIPlugin.class, new URLClassLoader(urls.toArray(new URL[0]), PluginLoader.class.getClassLoader()));
        for (ICloudXmcAPIPlugin plugin : sl) {
            plugins.add(plugin);
        }
        return plugins;
    }
}
