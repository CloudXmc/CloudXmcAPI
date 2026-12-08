package cloudxmcapi.plugin;

import java.util.List;

import cloudxmcapi.config.SkinSiteProfile;
import cloudxmcapi.loader.ProfileLoader;

public interface ICloudXmcAPIPlugin {
    /**
     * @return return a non-null value if need to add a new profile loader, otherwise return null.
     */
    ProfileLoader.IProfileLoader getProfileLoader();

    /**
     * @return the default implementations which import by {@link ICloudXmcAPIPlugin#getProfileLoader()}.
     */
    List<IDefaultProfile> getDefaultProfiles();

    interface IDefaultProfile {
        /**
         * @return the name of {@link SkinSiteProfile#name}.
         */
        String getName();

        /**
         * @return the lower the number, the first to load.
         */
        int getPriority();

        /**
         * Complete the {@link SkinSiteProfile} from config and write to config.
         */
        void updateSkinSiteProfile(SkinSiteProfile ssp);
    }
}
