# 开发、构建与验证

## 目标环境

- Minecraft 26.1.2
- Fabric Loader 0.20.1
- Fabric API 0.155.5+26.1.2
- CC:Tweaked 1.120.0
- JDK 25

依赖版本在 `gradle.properties` 和 `src/main/resources/fabric.mod.json` 中声明。源码使用 CC:Tweaked 的内部实现类，当前只声明并验证 CC:T 1.120.0。

## 构建

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

26.1.2 是非混淆 Minecraft 版本，Gradle 使用 Fabric Loom 1.20.2 的 `net.fabricmc.fabric-loom` 插件，不配置映射，也使用普通 `implementation` 依赖。Gradle Wrapper 为 9.9.4，构建和开发运行需要 JDK 25。CC:T 1.120.0 来自 Modrinth Maven `https://api.modrinth.com/maven`，坐标为 `maven.modrinth:gu7yAYhd:D9kw3xjO`。开发运行会从 CC:T JAR 提取其嵌套运行库，避免开发环境遗漏 Cobalt 等库。

产物路径为 `build/libs/ccnames-1.0.2+26.1.2-fabric-1.120.0.jar`。运行数据位于被 Git 忽略的 `run/` 目录。

## 自动化检查

`selfTest` 检查屏幕投影、边界裁剪、标签放置、重叠和简写，电脑与海龟供电状态，六个调制解调器方向，快照封包往返，旧格式快照读取，重复位置和最大数量边界。

## 当前验证记录

- `compileJava`：通过，JDK 25 构建，目标 Fabric Loader 0.20.1、Fabric API 0.155.5 与 CC:T 1.120.0。
- `compileTestJava`：通过。
- `selfTest`：通过，布局、电源、封包和边界检查全部通过。
- `build`：通过，已生成 `ccnames-1.0.2+26.1.2-fabric-1.120.0.jar`。
- `runClient`：尚未进行真实游戏交互验收。
- `runServer`：已成功加载 Fabric 26.1.2、CC Names、CC:Tweaked、Fabric API 及其运行库，并完成世界启动检查。

## 网络与兼容性

Fabric 分支使用 `ServerPlayNetworking` 和 `ClientPlayNetworking` 注册 `ccnames:nearby`，26.1.2 使用 Fabric API 的 `clientboundPlay` Payload 注册表。快照保留没有海龟状态尾段的旧格式读取能力。由于 CC:T 1.120.0 的方块实体和有线调制解调器实现属于 `shared` 内部包，其他 CC:T 版本不在本分支的承诺范围内。

## 分支与工作树

仓库使用版本分支隔离 Minecraft 和加载器 API。当前工作树对应 `mc/26.1.2-fabric`。提交前确认：

```powershell
git branch --show-current
git status
git worktree list
```

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。
