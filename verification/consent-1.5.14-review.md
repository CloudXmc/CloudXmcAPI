# 1.5.14 入服许可修复记录

目标客户端：Fabric / Minecraft 1.21.11（协议 774）；服务端：Paper / Folia 1.21.11。

## 修改前记录

| 级别 | 入口与调用链 | 当前上下文 / 所有者 | 跨边界值 | 结束与清理 | 命中规则 |
| --- | --- | --- | --- | --- | --- |
| must_fix | 系统聊天包 → ClientConsentGate → 原生游戏内 Screen | 网络线程 → 游戏客户端线程；旧版本曾使用桌面 EDT | 包文本与连接句柄 | 原实现异常/无桌面直接当拒绝；改为游戏内确认界面，错误单独提示 | 客户端功能错误，参照规则 6、8 |
| must_fix | 许可 worker → sendCommand / disconnect | 后台线程；实际所有者为客户端线程 | 原来反复取实时连接；改为快照和连接身份校验 | 断线中断 worker、清除会话；旧结果丢弃 | 客户端参照规则 6、8 |
| must_fix | brand 回调 → 全局缓存硬件摘要 | 任意新连接；之前同意不能授权另一个服务器 | 原来无请求就发送设备标记 | brand 仅携带版本；设备标记仅在本次服务器请求已获同意后返回 | 同意边界、规则 8 |
| must_fix | PlayerJoin → EntityTaskRegistry → pollHandshake | 玩家实体上下文 | UUID、挑战字符串、回执字符串 | 退出/超时/停用清除；任务最少 1 tick | 规则 1、2、3、6、7、8 |
| must_fix | consent command → wakeConsentChecks | 玩家上下文 → global 遍历，重复安排空任务 | 玩家句柄 | 删除空唤醒；已有实体轮询下 tick 处理 | 规则 1、6、7、8 |
| must_fix | 验证完成 → global Bukkit.broadcast | global；收件人所有者是各玩家实体 | 不可变 Component | 逐个实体任务发送，停用关闭追踪器 | 规则 1、6、7、8 |
| suggested_fix | 没有回执 → 独立许可时限后提示超时 | 实体上下文 | 等待计数 | 独立配置 180 秒，超时与明确拒绝区分 | 功能性 |
| defer | DeviceAccessStore / ban IO 锁的全局审查 | 本次不改设备存储算法 | 既有存储记录 | 独立审查；不宣称本修复证明整插件线程安全 | 规则 8 |
| uncertain | 用户服务端 Not a JSON object: null | 缺少堆栈，无法定位插件 | 两行日志 | 不归因、不据此修改 JSON 逻辑 | 证据不足 |

本次修改链没有 PlayerRespawnEvent、PlayerTeleportEvent、PlayerChangedWorldEvent、WorldLoadEvent、WorldUnloadEvent。静态检查不能替代真实 Folia 服务器测试。
