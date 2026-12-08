package cn.cloudxmc.apiguard;

import java.util.List;

/** 保留旧版默认文案，用于识别迁移文件里未修改的提示。 */
final class LegacyGuardMessages {
    private LegacyGuardMessages() {}

    private static final String LEGACY_DEFAULT_MISSING_MOD =
            "§c您未安装小云朵交流群群文件万用皮肤补丁模组";
    private static final String V1_0_5_DEFAULT_MISSING_MOD =
            "<gradient:#5eead4:#60a5fa:#a78bfa><bold>CLOUD SKIN</bold></gradient>"
                    + " <dark_gray>│</dark_gray> <white>客户端校验未通过</white>\n\n"
                    + "<red><bold>✖ 未检测到万用皮肤补丁</bold></red>\n"
                    + "<gray>请安装群文件中的 <gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient></gray>\n"
                    + "<gray>客户端模组，移除旧版皮肤模组后重进。</gray>\n\n"
                    + "<yellow>➜</yellow> <white>安装完成后请完全退出并重启游戏</white>\n"
                    + "<yellow>➜</yellow> <gray>要求版本：</gray><aqua>15.1.41-r3</aqua>\n\n"
                    + "<dark_gray>小云朵交流群 · CloudSkin</dark_gray>";
    private static final String V1_0_6_DEFAULT_MISSING_MOD =
            "<gradient:#5eead4:#60a5fa:#a78bfa><bold>CLOUD SKIN</bold></gradient>"
                    + " <dark_gray>│</dark_gray> <white>客户端校验未通过</white>\n\n"
                    + "<red><bold>✖ 未检测到万用皮肤补丁</bold></red>\n"
                    + "<gray>请安装群文件中的 <gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient></gray>\n"
                    + "<gray>客户端模组，移除 CustomSkinLoader 后重进。</gray>\n\n"
                    + "<yellow>➜</yellow> <white>安装完成后请完全退出并重启游戏</white>\n"
                    + "<yellow>➜</yellow> <gray>要求版本：</gray><aqua>15.1.41</aqua>\n\n"
                    + "<dark_gray>小云朵交流群 · CloudSkin</dark_gray>";
    private static final String V1_0_7_DEFAULT_MISSING_MOD =
            "<gradient:#5eead4:#60a5fa:#a78bfa><bold>CLOUD SKIN</bold></gradient>\n"
                    + "<dark_gray>客户端完整性校验</dark_gray>\n\n"
                    + "<gradient:#334155:#5eead4:#60a5fa:#a78bfa>━━━━━━━━━━━━━━━━━━━━</gradient>\n\n"
                    + "<red><bold>✖ 未检测到万用皮肤补丁</bold></red>\n"
                    + "<gray>服务器需要 CloudSkinLoader 才能进入。</gray>\n\n"
                    + "<yellow>01</yellow>  <white>安装群文件中的</white> "
                    + "<gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient>\n"
                    + "<yellow>02</yellow>  <white>移除旧版</white> <red>CustomSkinLoader</red>\n"
                    + "<yellow>03</yellow>  <white>完全退出游戏并重新启动</white>\n\n"
                    + "<dark_gray>要求版本</dark_gray> "
                    + "<gradient:#5eead4:#60a5fa><bold>15.1.41</bold></gradient>\n"
                    + "<gradient:#334155:#5eead4:#60a5fa:#a78bfa>━━━━━━━━━━━━━━━━━━━━</gradient>\n"
                    + "<dark_gray>小云朵交流群 · CloudSkin</dark_gray>";
    private static final String V1_0_8_DEFAULT_MISSING_MOD =
            "<gradient:#5eead4:#60a5fa:#a78bfa><bold>CLOUD SKIN</bold></gradient>\n"
                    + "<dark_gray>客户端完整性校验</dark_gray>\n\n"
                    + "<red><bold>✖ 未检测到万用皮肤补丁</bold></red>\n"
                    + "<gray>服务器需要 CloudSkinLoader 才能进入。</gray>\n\n"
                    + "<yellow>01</yellow>  <white>安装群文件中的</white> "
                    + "<gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient>\n"
                    + "<yellow>02</yellow>  <white>移除旧版</white> <red>CustomSkinLoader</red>\n"
                    + "<yellow>03</yellow>  <white>完全退出游戏并重新启动</white>\n\n"
                    + "<dark_gray>要求版本</dark_gray> "
                    + "<gradient:#5eead4:#60a5fa><bold>15.1.41</bold></gradient>";
    private static final String V1_0_9_DEFAULT_MISSING_MOD =
            "<red><bold>✖ 未检测到万用皮肤补丁</bold></red>\n"
                    + "<gray>服务器需要 CloudSkinLoader 才能进入。</gray>\n\n"
                    + "<yellow>01</yellow>  <white>安装群文件中的</white> "
                    + "<gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient>\n"
                    + "<yellow>02</yellow>  <white>移除旧版</white> <red>CustomSkinLoader</red>\n"
                    + "<yellow>03</yellow>  <white>完全退出游戏并重新启动</white>\n\n"
                    + "<dark_gray>要求版本</dark_gray> "
                    + "<gradient:#5eead4:#60a5fa><bold>15.1.41</bold></gradient>";
    private static final String V1_0_10_DEFAULT_MISSING_MOD =
            "<red><bold>✖ 未检测到皮肤修复模组</bold></red>\n"
                    + "<gray>服务器需要 CloudSkinLoader 才能进入。</gray>\n\n"
                    + "<yellow>01</yellow>  <white>安装群文件中的</white> "
                    + "<gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient>\n"
                    + "<yellow>02</yellow>  <white>移除旧版</white> <red>CustomSkinLoader</red>\n"
                    + "<yellow>03</yellow>  <white>完全退出游戏并重新启动</white>\n\n"
                    + "<dark_gray>要求版本</dark_gray> "
                    + "<gradient:#5eead4:#60a5fa><bold>15.1.41</bold></gradient>";
    private static final String V1_0_11_DEFAULT_MISSING_MOD =
            "<red><bold>✖ 未检测到皮肤修复模组</bold></red>\n"
                    + "<gray>服务器需要 CloudSkinLoader 才能进入。</gray>\n\n"
                    + "<yellow>01</yellow>  <white>安装群文件中的</white> "
                    + "<gradient:#fbbf24:#fb923c><bold>CloudSkinLoader</bold></gradient>\n"
                    + "<yellow>02</yellow>  <white>移除旧版</white> <red>CustomSkinLoader</red>\n"
                    + "<yellow>03</yellow>  <white>完全退出游戏并重新启动</white>";
    private static final String V1_0_12_DEFAULT_MISSING_MOD =
            "<red><bold>✖ 未检测到皮肤修复模组</bold></red>\n"
                    + "<gray>服务器需要 CloudXmcAPI 1.5.2 才能进入。</gray>\n\n"
                    + "<yellow>01</yellow>  <white>安装群文件中的</white> "
                    + "<gradient:#fbbf24:#fb923c><bold>CloudXmcAPI</bold></gradient>\n"
                    + "<yellow>02</yellow>  <white>确认版本为 1.5.2</white>\n"
                    + "<yellow>03</yellow>  <white>完全退出游戏并重新启动</white>";
    static final List<String> OLD_DEFAULT_MESSAGES = List.of(
            LEGACY_DEFAULT_MISSING_MOD,
            V1_0_5_DEFAULT_MISSING_MOD,
            V1_0_6_DEFAULT_MISSING_MOD,
            V1_0_7_DEFAULT_MISSING_MOD,
            V1_0_8_DEFAULT_MISSING_MOD,
            V1_0_9_DEFAULT_MISSING_MOD,
            V1_0_10_DEFAULT_MISSING_MOD,
            V1_0_11_DEFAULT_MISSING_MOD,
            V1_0_12_DEFAULT_MISSING_MOD
    );
}
