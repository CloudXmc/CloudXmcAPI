<p align="center">
  <img src=".github/assets/cloudxmc.png" width="112" alt="CloudXmc">
</p>

<h1 align="center">CloudXmcAPI</h1>

<p align="center"><strong>CloudXmc 客户端皮肤加载、身份与配套服务端守卫的定制项目。</strong></p>

<p align="center">
  <img src=".github/assets/cloudxmc-project.svg" alt="客户端模组">
  <img src=".github/assets/cloudxmc-status.svg" alt="源码迁移">
</p>

<p align="center">
  <a href="https://github.com/CloudXmc">组织首页</a> ·
  <a href="docs/organization/MIGRATION.md">来源与整理记录</a> ·
  <a href="docs/organization/CONTRIBUTING.zh-CN.md">参与贡献</a>
</p>

---

小云朵养老生存服。由 xWtree 为 CloudXmc 维护的独立修改版。

本版新增 Fabric 1.21.11 客户端采集告知、已知模组结构交叉确认拦截和设备摘要回报。
配套 CloudXmcAPIGuard 1.0.13 支持只读同步 banned-players.json 中的永久 / 临时账号封禁。
历史账号只有已有设备登记记录时才能扩展到设备；不能从旧封禁名单反推出硬件。

安装及旧模组共存说明见 [FORK-使用说明.md](FORK-使用说明.md)。下方官方链接指向上游项目。


[![Version](https://img.shields.io/github/v/release/xfl03/MCCustomSkinLoader?label=&logo=V&labelColor=E1F5FE&color=5D87BF&style=for-the-badge)](https://github.com/xfl03/MCCustomSkinLoader/tags)
[![CurseForge](https://cf.way2muchnoise.eu/short_CustomSkinLoader.svg?badge_style=for_the_badge)](https://www.curseforge.com/minecraft/mc-mods/customskinloader)
[![Modrinth](https://img.shields.io/modrinth/dt/idMHQ4n2?label=&logo=Modrinth&labelColor=white&color=00AF5C&style=for-the-badge)](https://modrinth.com/mod/customskinloader)
[![License](https://img.shields.io/github/license/xfl03/MCCustomSkinLoader?label=&logo=c&style=for-the-badge&color=A8B9CC&labelColor=455A64)](https://github.com/xfl03/MCCustomSkinLoader/blob/master/LICENSE)
[![GitHub Workflow Status](https://img.shields.io/github/actions/workflow/status/xfl03/MCCustomSkinLoader/beta.yml?style=for-the-badge&label=&logo=Gradle&labelColor=388E3C)](https://github.com/xfl03/MCCustomSkinLoader/actions)
[![Star](https://img.shields.io/github/stars/xfl03/MCCustomSkinLoader?label=&logo=GitHub&labelColor=black&color=FAFAFA&style=for-the-badge)](https://github.com/xfl03/MCCustomSkinLoader/stargazers)

[![Minecraft Version](https://img.shields.io/badge/Minecraft-1.21%20|%201.20%20|%201.19%20|%201.18%20|%201.17%20|%201.16%20|%201.15%20|%201.14%20|%201.13%20|%201.12%20|%201.11%20|%201.10%20|%201.9%20|%201.8-green?style=for-the-badge&labelColor=388E3C&color=8BC34A)](https://github.com/xfl03/MCCustomSkinLoader)

## What's this?

CloudXmcAPI is a Minecraft mod that loads skins, capes, and elytra textures from online skin APIs or local files.

This branch is the Universal generation of CloudXmcAPI. It replaces the old edition-specific jars with one bootstrap artifact. The bootstrap jar prepares a runtime `CloudXmcAPI-Common.jar`, remaps it for the active Minecraft mapping namespace, and applies the required loader-specific class patches at runtime.

## Download

### Release Build

- [GitHub Releases](https://github.com/xfl03/MCCustomSkinLoader/releases)
- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/customskinloader)
- [Modrinth](https://modrinth.com/mod/customskinloader)

### Develop Build

- [GitHub Actions](https://github.com/xfl03/MCCustomSkinLoader/actions)
- [33 Kit（Chinese/中文）](https://3-3.dev/csl-download)

## Contact Us

- [Upstream Telegram @customskinloader](https://t.me/customskinloader)
- [QQ Group（Chinese/中文） 651287593](https://jq.qq.com/?_wv=1027&k=vF16R5tg)

## Supported Loaders

- Forge Legacy and Forge ModLauncher
- NeoForge
- Fabric
- Quilt-compatible Fabric Loader environments

## Feature

### Universal Runtime

One user-facing jar is used across supported loaders. The generated installable artifact is:

```text
Bootstrap/build/libs/CloudXmcAPI_Universal-<version>.jar
```

`Common/build/libs/Common-<version>.jar` is the nested runtime payload and should not be installed directly.

### Support Plenty of Skin Load APIs and Customizable Skin Load List

Supported skin loading APIs:

- [MojangAPI](https://minecraft.wiki/w/Mojang_API)
- CloudXmcAPI (compatible with the [upstream JSON skin protocol](https://github.com/xfl03/CustomSkinLoaderAPI/tree/master/CustomSkinAPI))
- CloudXmcAPIPlus
- [UniSkinAPI](https://github.com/RecursiveG/UniSkinServer/tree/master/doc)
- [ElyByAPI](https://docs.ely.by/en/api.html)
- Legacy

Supported special skin sites and profiles:

- [Glitchless](https://games.glitchless.ru/games/minecraft/)
- [MinecraftCapes](https://minecraftcapes.net/)
- [OptiFineCape](https://optifine.net/home)
- [Cloaks+](https://cloaksplus.com/)
- [Wynntils](https://wynntils.com/) compatible profile support

You can customize the skin load list and load textures from any compatible skin server. Skin server owners can also use ExtraList files to help users add their server.

### HD Skins and Capes Support

CloudXmcAPI can load and process HD skins and capes. OptiFine cape textures are converted to the standard cape format when needed.

### Profile Cache

- Decreases repeated network requests.
- Allows cached profiles to load when the network is unavailable.

### Local Skin

Load skins without a skin server. With the default Legacy paths, place textures under:

```text
.minecraft/CloudXmcAPI/LocalSkin/skins/<USERNAME>.png
.minecraft/CloudXmcAPI/LocalSkin/capes/<USERNAME>.png
.minecraft/CloudXmcAPI/LocalSkin/elytras/<USERNAME>.png
```

### Extra List

Skin servers can provide ExtraList JSON files. Users can put them into `.minecraft/CloudXmcAPI/ExtraList` to add servers to the load list.

### Transparent Texture Support

The render patches are designed to keep skin and cape transparency correct on supported versions.

## Build

The project should compile on Windows, Linux, and macOS with a suitable Java 25 installation.

Windows:

```powershell
.\gradlew.bat clean build --stacktrace
```

Linux/macOS:

```bash
./gradlew clean build --stacktrace
```

GitHub Actions intentionally runs on Windows with PowerShell, but local project builds are not Windows-only.

## Default Load List

- [Mojang](https://minecraft.wiki/w/Mojang_API) (MojangAPI)
- [LittleSkin](https://littleskin.cn/) (CloudXmcAPI)
- [BlessingSkin](http://skin.prinzeugen.net/) (CloudXmcAPI)
- [ElyBy](https://docs.ely.by/en/api.html) (ElyByAPI)
- [TLauncher](https://tlauncher.org/) (ElyByAPI)
- [Glitchless](https://games.glitchless.ru/games/minecraft/) (ElyBy-compatible profile)
- LocalSkin (Legacy)
- [MinecraftCapes](https://minecraftcapes.net/)
- [OptiFineCape](https://optifine.net/home)
- [Cloaks+](https://cloaksplus.com/)

If you want to add another skin server to the default list, please open an [issue](https://github.com/xfl03/MCCustomSkinLoader/issues).

## To Skin Server Owner

CloudXmcAPI is designed for loading textures from many server implementations. It is usually better to support one of CloudXmcAPI's APIs than to copy this mod's internal implementation. If you maintain a skin server, you can provide an ExtraList file or request inclusion in the default load list.

## Development and Contribution

See [CONTRIBUTING.md](CONTRIBUTING.md).

## Copyright & LICENSE

### Major Contributor

- 2013-2014 Jeremy Lam ([JLChnToZ](https://github.com/JLChnToZ))
- 2014-2024 Alexander Xia ([xfl03](https://github.com/xfl03))
- 2020-2026 [ZekerZhayard](https://github.com/ZekerZhayard)

### Binary File

You may use and share the unmodified official binary in modpacks. When used in a modpack, CustomSkinLoader must be listed in the mod list. Do not repost the mod to other websites without permission.

### Source Code

The source code is licensed under GPL-3.0-only. See [LICENSE](LICENSE).

Package `cloudxmcapi` includes code or ideas from:

- [AsteriskTeam/TabIconHackForge](https://gitee.com/AsteriskTeam/TabIconHackForge) (GPLv3)
- [RecursiveG/UniSkinMod](https://github.com/RecursiveG/UniSkinMod) (GPLv3)
- [NekoCaffeine/Alchemy](https://github.com/NekoCaffeine/Alchemy) (GPLv3)

If you redistribute a modified build, change the package name and clearly mark the build as modified to avoid confusion with official CustomSkinLoader releases.
