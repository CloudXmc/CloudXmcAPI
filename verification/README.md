# 兼容验证探针

这些 Java 探针不进入发行 JAR，运行时需要单独编译、在隔离工作目录启动。

- FabricProbe：使用 Fabric Loader Knot.init 初始化实际 Minecraft 客户端类加载器；
  隔离实例 mods 中安装待测组合，开启 -Dmixin.debug.export=true；
  检查 11 个目标类不含旧实现引用，brand 含 cloudxmcapi:1.5.2。
- GuardProbe：classpath 包含 ServerPlugin 的成品、Folia API、Adventure、
  MiniMessage 及其运行依赖，检查 9 种握手输入和 8 个历史提示签名。
- MigrationProbe：classpath 包含 Common/build/libs/Common.jar；
  第一个参数传入可写的临时目录，检查旧文件迁移和新文件保护。

统一使用 Java 21 编译和运行；用 javac -proc:none -cp <依赖> <探针.java> 编译，
java -cp <探针编译目录及依赖> <探针类名> 运行。
FabricProbe 的参数为 --gameDir <隔离实例> --version 1.21.11。
完整渲染、真实皮肤请求与 Folia 联机仍需在真实环境继续验证。