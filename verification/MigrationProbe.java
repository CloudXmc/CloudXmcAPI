import cloudxmcapi.config.LegacyClientData;
import java.nio.file.Files;
import java.nio.file.Path;
public class MigrationProbe {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory(Path.of(args[0]), "migration-");
        Path old = root.resolve("CloudSkinLoader");
        Path target = root.resolve("CloudXmcAPI");
        Path skin = old.resolve("LocalSkin/skins/player.png");
        Files.createDirectories(skin.getParent());
        Files.writeString(skin, "old skin");
        Files.writeString(old.resolve("CustomSkinAPIPlus-ClientID"), "stable-id");
        Path original = root.resolve("CustomSkinLoader/LocalSkin/skins");
        Files.createDirectories(original);
        Files.writeString(original.resolve("fallback.png"), "original fallback");
        Files.writeString(original.resolve("player.png"), "lower priority");
        LegacyClientData.copyTo(target, null);
        if (!Files.readString(target.resolve("LocalSkin/skins/player.png")).equals("old skin")) throw new AssertionError();
        if (!Files.readString(target.resolve("CloudXmcAPIPlus-ClientID")).equals("stable-id")) throw new AssertionError();
        if (!Files.readString(target.resolve("LocalSkin/skins/fallback.png")).equals("original fallback")) throw new AssertionError("Original skin fallback missing");
        Files.writeString(target.resolve("LocalSkin/skins/player.png"), "new skin");
        Files.writeString(old.resolve("LocalSkin/skins/second.png"), "second skin");
        LegacyClientData.copyTo(target, null);
        if (!Files.readString(target.resolve("LocalSkin/skins/player.png")).equals("new skin")) throw new AssertionError("Overwrote new file");
        if (!Files.readString(target.resolve("LocalSkin/skins/second.png")).equals("second skin")) throw new AssertionError();
        if (!Files.readString(skin).equals("old skin")) throw new AssertionError("Modified old file");
        System.out.println("VERIFIED: initial migration, ID continuity, repeat migration, no target overwrite, original unchanged.");
    }
}
