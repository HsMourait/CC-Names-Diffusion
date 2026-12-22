# CC Names: Diffusion

CC Names: Diffusion 为附近的 CC:Tweaked 电脑、海龟和有线调制解调器显示编号、外设名称与供电状态。

本分支适配 Minecraft 1.21.1、Fabric Loader 0.16.14、Fabric API 0.116.19 和 CC:Tweaked 1.122.0，使用 Java 21 构建和运行。源码调用了 CC:Tweaked 的 `shared` 内部实现类，因此依赖范围固定为 CC:T 1.122.0。

## 功能

- F8 在附近标签、仅准星详情和关闭之间切换。
- 显示电脑和海龟的编号及供电状态。
- 显示已连接有线外设的本地名称，并支持准星查看完整名称。
- 只扫描玩家附近已加载区块，不为显示标签加载新区块。
- 服务端通过 Fabric Networking API 同步外设名称和海龟状态。

## 构建与验证

需要 JDK 21。首次构建需要网络下载 Minecraft、Fabric Loom、Fabric API 和 CC:Tweaked 依赖。

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

首次启动请保持联网，让 Gradle 缓存客户端库和游戏资源。缓存完整后即可离线启动。

```powershell
.\gradlew.bat runClient
.\gradlew.bat runClient --offline
```

产物位于 `build/libs/ccnames-1.0.2+1.21.1-fabric-1.122.0.jar`。可以使用 `runClient` 和 `runServer` 启动 Fabric 开发环境。真实游戏内的渲染、多人连接和移动海龟仍需手动验收。

`selfTest` 覆盖投影与布局、电源状态、六面有线调制解调器、快照封包往返、旧快照读取和输入边界。

## 目录

- `src/main/java/ccnames` 保存 Java 源码。
- `src/main/resources/fabric.mod.json` 保存 Fabric 元数据和依赖声明。
- `src/main/resources/assets/ccnames/lang` 保存中英文语言文件。
- `tests/ccnames` 保存自动化检查。
- `docs/PROTOCOL.md` 说明快照格式与兼容性。

## 分支

仓库为每个 Minecraft 版本和加载器使用独立工作树。当前分支为 `mc/1.21.1-fabric`。相关分支包括 `main`、`mc/1.18.2-forge`、`mc/1.19.2-forge`、`mc/1.20.1-fabric`、`mc/1.21.1-fabric`、`mc/26.1.2-neoforge` 和后续 Fabric 分支。

Fabric 的 CC:Tweaked 没有可用的 Minecraft 1.19.2 构建，因此 Fabric 移植从 1.20.1 开始。Fabric 1.20.1、1.21.1 与 26.1.2 会沿用这套实现继续处理。

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。本项目与 Minecraft、Fabric、NeoForge、Forge 和 CC:Tweaked 没有隶属关系，依赖项受其各自许可证约束。
