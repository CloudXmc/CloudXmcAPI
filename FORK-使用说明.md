# CloudXmcAPI 1.5.14

- 模组名称：CloudXmcAPI
- 模组简介：小云朵养老生存服
- 本次验证目标：Minecraft 1.21.11 / Fabric Loader 0.19.5 / Java 21
- 开发者：xWtree
- 项目组织：https://github.com/CloudXmc

这是基于 CustomSkinLoader 修改的独立发行版，使用 cloudxmcapi Java 包、
cloudxmcapi-bootstrap Fabric ID 和 .minecraft/CloudXmcAPI 数据目录。
保留上游版权、许可证和真实来源链接；相关旧名称只在兼容数据、旧模组识别和来源说明中保留。

## 安装

把 CloudXmcAPI_Universal-1.5.14.jar 放入实际游戏实例的 mods 目录。
使用启动器版本隔离时，应安装到该隔离实例。
请不要重复安装不同版本的 CloudXmcAPI。

服务端需要客户端校验时，将 CloudXmcAPIGuard-1.0.13.jar 放入 plugins，
同时移除旧校验插件 JAR。新插件第一次启用会复制旧插件目录里的 config.yml 和 messages.yml；
原样使用旧默认提示的配置会显示本版新提示，自定义提示保留。

本次新增准入、告知、指纹和封禁联动以 Fabric / Minecraft 1.21.11、
Java 21、Folia 1.21.11 为目标。两端需要一起升级；不要让旧 1.5.2 客户端连接要求 1.5.14 的校验插件。

## 首次连接告知与设备登记

客户端在 Minecraft 1.21.11 发起多人连接前弹出原生系统窗口，列明用途和采样项，
玩家主动点击“同意并连接”后才采样；拒绝或关闭窗口取消本次连接。
这是客户端进入世界后显示的原生游戏内确认界面，不是 Swing 桌面窗口，也不会在聊天里收到请求就默认同意。
同意前不发送模组命中回报，不提供有效设备摘要。

- Windows：硬件 UUID、主板序列号。
- Linux：操作系统允许读取的 product_uuid、board_serial。
- macOS：IOPlatformUUID。

不绕过系统权限；不采样网卡 MAC、磁盘内容、账号密码或文件路径。
原始硬件值只在内存用于本机 SHA-256，不写日志、不保存、不上传。
发给服务器的是按服务器地址隔离的摘要，服务端再用本服密钥 HMAC-SHA256 后保存。
首次成功登记后还会发送一次服内用途提醒。

本机同意记录位于 `.minecraft/CloudXmcAPI/consent.properties`，不含硬件值。
删除该文件并完全退出游戏可撤销后续连接的同意；服务端已有资料需联系管理员处理。
采样失败时不伪造随机指纹；默认配置会拒绝缺少有效摘要的客户端。

## 旧版 CustomSkinLoader / CloudSkinLoader 自动停用

旧版 JAR 可以继续留在 `mods` 目录。Fabric 加载阶段 CloudXmcAPI 会识别旧版皮肤模组的
Mixin 配置，并在运行期自动禁用其 Mixin 注入和旧皮肤实现，让 CloudXmcAPI 保持最高优先级。
此功能不会改名、删除或移动用户的 JAR、缓存和配置文件。

日志中会出现 `runtime-disabled legacy skin mixin`，表示旧模组已被 CloudXmcAPI 在当前进程中自动停用。

共享电脑 / 克隆虚拟机可能误关联；更换硬件、系统可读项或服务器连接地址 / 端口会改变摘要。
客户端回报可以被修改，不能作为不可伪造的身份凭证或作弊证明。

## 模组拦截与查询

客户端只检查 Loader 已加载容器内的限定资源，不扫描其他目录或进程，也不发送完整模组清单。
默认对下面七项进行结构交叉确认：同一个容器内，两个精确核心类的字节码名称、
已声明用于客户端的 Mixin 配置和精确包名必须同时符合官方已知结构，才自动拦截。
只读资源，不加载或初始化第三方类；不按 JAR 文件名、显示名或 hack/client 关键词判定。
改变文件名不影响识别；即使修改 ID，保留完整结构时仍能确认。
这些规则表示存在相应结构，不表示某个作弊功能已经启用：

| 名称 | 精确模组 ID |
|---|---|
| Meteor | meteor-client |
| LiquidBounce | liquidbounce |
| Wurst | wurst |
| BleachHack | bleachhack |
| Trouser Streak | streak-addon |
| Glazed | glazed |
| Baritone | baritone |

`client-detection.yml` 沿用官方 ID 作为结构规则配置键，可移除某项以允许该项；新增字符串不会自动创造识别能力。
只有 ID、单个类、未声明的 Mixin、损坏 / 超限资源或不完整结构，均显示“待核实”，不据此自动拦截。
不同容器的零散线索不会被拼凑为一次确认；选择低误判策略会允许部分未知变种漏检。
KillAura、Aristois、World Downloader、Lumina、Coffee、AntiAFK 和无法独立确认的
Trouser 功能变体显示“未支持识别”，不伪称已经覆盖截图所有项目。
管理员用 `/cloudxmcapi check [玩家]` 查询在线快照；权限 `cloudxmcapi.detect` 默认 op。
Y 表示已知结构交叉确认，N 只表示未发现已知结构，? 表示待核实或未支持。

服务端收到客户端 brand 后尽早执行校验，不再固定等满默认 100 tick。
缺少 / 异常报告默认拒绝；这是加入后的握手阶段踢出，不是登录前的硬件证明。
检测命中默认只拒绝进服，不自动产生永久设备封禁。

## CMI / 原版永久与临时封禁联动

数据源固定为服务端工作目录下的 `banned-players.json`，插件只读，不修改原版文件。
只有 CMI 等插件实际写入该文件的封禁才能同步；本版不读取 CMI 私有数据库，
不宣称支持仅保存在第三方数据库内的临时封禁。

插件启动即异步读取完整历史名单，默认每 2 秒同步一次，可在 `device-access.yml` 调整为 1–300 秒：

- `expires: "forever"` 为永久封禁。
- 有到期时间的记录按原始时区转换成时间戳，剩余时间不因重启重算。
- 过期记录不再生效；实际解除账号封禁、从有效文件移除记录后，撤销该账号产生的设备联动。
- 多个被封账号共用一个设备时，只要仍有有效封禁来源，设备继续被限制。
- 手动设备封禁独立保留；账号解封不会误删其他管理员手动封禁。

名单出现已登记 UUID 时，将其登记设备加入对应封禁来源，并在各玩家实体线程踢出在线关联账号。
同步通常最多约 2 秒，另加全局与至少 1 tick 的实体调度；服务器卡顿会延长响应。
原版账号自身的登录封禁仍由服务器处理，插件不会把连带账号批量写入原版封禁名单。

**历史封禁的边界：** 已有设备登记的账号能直接关联；从未登记过指纹的历史被封账号，
只能继续封账号，无法从 UUID / 玩家名 / 旧封禁原因反推出其电脑。插件不会为此绕过原版封禁让旧被封账号进服采样。
启动时先应用有效封禁，再清理过期普通资料，避免删掉历史被封玩家唯一的已有设备记录。

文件缺失、部分写入、格式异常或超限时，保留最后有效快照；临时封禁仍按既有到期时间失效。
首次尚未成功加载时暂停准入，管理员应检查控制台和文件。
有效空数组 `[]` 才表示原版来源清空；不要靠删除文件进行解封。
修改插件配置后重启插件 / 服务器；不新增本次范围以外的热重载系统。

## 设备管理、保存与删除

权限 `cloudxmcapi.deviceban` 默认 op；命令执行与 Tab 补全分别实现：

```text
/cloudxmcapi deviceban 玩家 [原因]
/cloudxmcapi deviceunban 玩家
/cloudxmcapi deviceforget 玩家
```

这些命令使用已有资料，可处理离线玩家；没有登记记录时会明确提示无法追溯。
`deviceunban` 只解除手动设备封禁；原版名单仍有封禁时，应通过实际维护名单的指令解封或等待到期。
`deviceforget` 删除账号资料，不等于解封；已有封禁来源的设备摘要仍保留到明确解封或到期。
需要解封并删除资料时，先解封再执行 forget，避免删除按名字查找所需的资料。

`device-access.yml` 的 `auto-ban-on-blocked-mod` 默认 false；只有管理员显式改为 true，
才会在禁用结构交叉确认时额外产生永久设备封禁，此类封禁需手动解除；待核实项不触发。

设备记录存于 `plugins/CloudXmcAPIGuard/device-records.yml`：
只保存 UUID、名称、最后登记时间、本服 HMAC 摘要、封禁原因 / 来源及到期时间，
不保存原始硬件值或收到的客户端 SHA-256。请保护并备份密钥 `secret`；不要公开该文件。
普通资料默认保留 180 天，在启动且名单成功加载后清理；有效封禁所需资料保留到解封。
默认账号记录和封禁来源上限各 50000，可配置至 100000；达到上限会拒绝新增，不静默丢弃封禁。
运行期 IO 通过调度封装进入异步线程，合并原子写入；停用全局生命周期最终落盘并关闭回调入口。
玩家提示均在 `detection-messages.yml`，内部日志文案在插件资源 `device-log-messages.properties`。

## 与旧皮肤模组共存

本版移除了自身对旧模组的禁止共装声明，并在 Fabric Mixin 准备阶段精确停用以下旧配置：
- CustomSkinLoader 15.1：customskinloader-bootstrap
- CustomSkinLoader 14.28：customskinloader
- 旧 CloudSkinLoader r3：cloudskinloader-bootstrap

保留旧 JAR 时，由本版完成皮肤、披风和纹理注入，防止重复修改同一游戏类。
兼容逻辑只匹配上述模组 ID 与对应配置文件组合，不停用其他模组。
本版 Mixin 优先级设置为 2000，高于已检查的旧配置。

如果同时安装 CustomSkinLoader 15.1 和旧 CloudSkinLoader r3，
旧 r3 自己仍声明二者冲突，Fabric 会在任何模组代码执行之前拒绝启动。
因此三包共装时，还需要把 compat/fabric_loader_dependencies.json
放入该游戏实例的 config 目录。这是对旧 r3 的精确依赖覆盖，不修改旧 JAR。

如果 config/fabric_loader_dependencies.json 已存在，不要覆盖整个文件；
将下面一项合并到现有 overrides 对象，保留其他内容：

    "cloudskinloader-bootstrap": {
      "-breaks": {
        "customskinloader-bootstrap": "*"
      }
    }

CustomSkinLoader 14.28 与旧 r3 的组合没有上述声明，因此这一组合不需要覆盖文件。
更早的定制包若和原版使用相同模组 ID，Fabric 仍会判为重复 ID；
本版无法在依赖解析前从模组内部改变其他 JAR 的 ID，此类包不在已验证共存范围。

共存优先机制本次只针对 Fabric。Universal 包仍保留其他加载器模块，
不将 Fabric 的测试结果视为 Forge / NeoForge 共存测试。

## 数据与皮肤源

新版配置文件为 .minecraft/CloudXmcAPI/CloudXmcAPI.json，
日志为 .minecraft/CloudXmcAPI/CloudXmcAPI.log。
本地皮肤文件会依次从旧 CloudSkinLoader/LocalSkin、CustomSkinLoader/LocalSkin 按缺失文件迁移；
不覆盖新文件、不修改旧目录。旧扩展 JAR 使用了原 Java 接口时，需要按新包名重新构建。

皮肤源的实际服务地址仍为 https://cloudskin.top/csl/，显示名称改为 CloudXmcAPI；
没有捏造新的 API 域名。LittleSkin、BlessingSkin 等源地址保持不变，
内部协议类型统一为 CloudXmcAPI / CloudXmcAPIPlus，网络请求格式保持不变。
每次启动仍按本发行版内置列表重建配置，并清理本版缓存。
配置结构版本 15.1 / 41 是内部兼容版本，不是显示的模组版本；
模组元数据、JAR 文件名和客户端握手统一为 1.5.14。

## 构建与验证

客户端：Java 25 执行 ./gradlew :Bootstrap:build。
服务端：./gradlew -p ServerPlugin build，使用 Java 21 工具链。
第三方依赖仍为编译依赖，发行 JAR 不包含第三方依赖；
Universal JAR 内只包含本项目 Bootstrap 和 Common 业务模块。

已执行客户端与服务端 Gradle 构建，以及使用真实 Minecraft 客户端类、
Fabric Loader 和 Mixin 的隔离加载检查：
- 本版单独安装；
- 本版 + CustomSkinLoader 15.1 + 旧 CloudSkinLoader r3（附依赖覆盖）；
- 本版 + CustomSkinLoader 14.28 + 旧 CloudSkinLoader r3。
- 七个无业务执行代码的结构夹具，以及改 ID 的完整结构夹具；
- 仅 ID / 仅部分结构的待核实夹具；
- 相似但不同 ID 的阴性夹具。

各组合检查了 11 个目标类：包含本版注入，不包含旧实现的命名空间调用，
客户端 brand 包含 cloudxmcapi:1.5.14；同意后的回报包含检测位与设备摘要标记。
同意连接入口已验证实际 Mixin 注入；测试只注入合成摘要，从未采样开发机真实硬件。
设备、封禁文件、容量、并发与持久化检查通过；完整项目验证记录随发行包提供。
这不是完整图形客户端游玩测试；尚未验证实际进服皮肤显示和真实 Folia 服务器联机。

## 许可证与来源

上游项目：https://github.com/xfl03/MCCustomSkinLoader
本项目保留 LICENSE 和资源中的原始版权声明，修改版明确标注 CloudXmcAPI。










