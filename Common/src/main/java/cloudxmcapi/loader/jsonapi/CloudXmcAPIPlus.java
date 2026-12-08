package cloudxmcapi.loader.jsonapi;

import java.io.File;
import java.util.List;
import java.util.UUID;

import com.google.common.collect.Lists;
import com.google.gson.Gson;
import cloudxmcapi.CloudXmcAPI;
import cloudxmcapi.config.SkinSiteProfile;
import cloudxmcapi.loader.JsonAPILoader;
import cloudxmcapi.plugin.ICloudXmcAPIPlugin;
import cloudxmcapi.utils.MinecraftUtil;
import org.apache.commons.io.FileUtils;

public class CloudXmcAPIPlus extends CloudXmcAPIProtocol {

    private static String clientID=null;
    public CloudXmcAPIPlus(){
        File clientIDFile=new File(CloudXmcAPI.DATA_DIR,"CloudXmcAPIPlus-ClientID");
        
        if(clientIDFile.isFile())
            try{
                clientID=FileUtils.readFileToString(clientIDFile, "UTF-8");
            }catch(Exception e){
                e.printStackTrace();
            }
        if(clientID==null){
            clientID=UUID.randomUUID().toString();
            try {
                FileUtils.write(clientIDFile, clientID, "UTF-8");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public List<ICloudXmcAPIPlugin.IDefaultProfile> getDefaultProfiles(JsonAPILoader loader) {
        return Lists.newArrayList();
    }

    @Override
    public String getPayload(SkinSiteProfile ssp) {
        return new Gson().toJson(new CloudXmcAPIPlusPayload());
    }

    @Override
    public String getName() {
        return "CloudXmcAPIPlus";
    }

    public static class CloudXmcAPIPlusPayload{
        String gameVersion;//minecraft version
        String modVersion;//mod version
        String serverAddress;//ip:port
        String clientID;//Minecraft Client ID
        CloudXmcAPIPlusPayload(){
                gameVersion = MinecraftUtil.getMinecraftMainVersion();
                modVersion = CloudXmcAPI.MOD_VERSION;
                serverAddress = MinecraftUtil.isLanServer() ? null : MinecraftUtil.getStandardServerAddress();
                clientID = CloudXmcAPIPlus.clientID;
        }
    }
}
