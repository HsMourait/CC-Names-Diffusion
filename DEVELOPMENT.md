# 开发、构建与验证

## 目标环境

- Minecraft 1.21.1
- NeoForge 21.1.265
- CC:Tweaked 1.122.0 Beta
- JDK 21

依赖版本在 `gradle.properties` 和 `resources/META-INF/neoforge.mods.toml` 中声明。源码使用 CC:Tweaked 的内部实现类，当前只声明并验证 CC:T 1.122.0。

## 构建

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

Gradle 使用 NeoForge ModDev 插件创建开发环境。CC:T 1.122.0 依赖来自 Modrinth Maven `https://api.modrinth.com/maven`，坐标为 `maven.modrinth:gu7yAYhd:2jhB1Ii4`。

产物路径为 `build/libs/ccnames-1.0.2+1.21.1-1.122.0.jar`。运行数据位于被 Git 忽略的 `run/` 目录。

## 自动化检查

`selfTest` 检查屏幕投影、边界裁剪、标签放置、重叠和简写，电脑与海龟供电状态，六个调制解调器方向，快照封包往返，旧格式快照读取，重复位置和最大数量边界。

## 当前验证记录

- `compileJava`：通过，JDK 21，目标 NeoForge 21.1.265 与 CC:T 1.122.0。
- `selfTest`：通过，布局、电源、封包和边界检查全部通过。
- `build`：通过，已生成 `ccnames-1.0.2+1.21.1-1.122.0.jar`，并检查 `META-INF/neoforge.mods.toml` 的依赖范围。
- `runClient`：已成功加载 CC Names、CC:Tweaked 和 NeoForge，完成资源重载、声音和纹理初始化，未发现本模组加载异常，随后手动中断进程。
- `runServer`：尚未进行真实游戏交互验收。

## 网络与兼容性

1.21.1 分支使用 NeoForge `RegisterPayloadHandlersEvent` 注册 `CustomPacketPayload`。快照保留没有海龟状态尾段的旧格式读取能力。由于 CC:T 1.122.0 的方块实体和有线调制解调器实现属于 `shared` 内部包，其他 CC:T 版本不在本分支的承诺范围内。

## 分支与工作树

仓库使用版本分支隔离 Minecraft 和加载器 API。当前工作树对应 `mc/1.21.1-neoforge`。提交前确认：

```powershell
git branch --show-current
git status
git worktree list
```

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。
