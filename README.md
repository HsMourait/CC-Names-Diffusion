# CC Names: Diffusion

**CC Names: Diffusion 1.1.1** 将 [CC Names 1.1.1](https://github.com/xiaofuwill/CC-Names/tree/09c353d68f079ad67254a42c3486030bd7994ccd) 移植到 Minecraft 1.21.1 Fabric。它为附近的 CC:Tweaked 设备显示编号、外设名称、轮廓和可用的供电状态。

本分支适配 Minecraft 1.21.1、Fabric Loader 0.16.14、Fabric API 0.116.19 和 CC:Tweaked 1.122.0，使用 Java 21 构建和运行。源码调用了 CC:Tweaked 的 `shared` 内部实现类，本分支实际验证的版本为 CC:T 1.122.0。

## 功能

默认显示玩家周围 20 格内已加载的电脑、海龟和有线外设。**F8** 按以下顺序循环，**F1** 隐藏界面时也会隐藏标签和轮廓。

| 模式 | 显示效果 |
| --- | --- |
| 穿墙（默认） | 可见设备保持原色。被遮挡的设备随相机距离淡化，2 格内保留 80% 不透明度，11 格约 50%，20 格及以上约 20%。 |
| 仅可见 | 隐藏从相机到选框中心被方块遮挡的设备。 |
| 仅准星 | 只显示瞄准的设备或调制解调器所连目标，展开完整名称。 |
| 关闭 | 隐藏标签、供电框与轮廓。 |

标签重叠时先保留准星详情，再优先显示可见和较近的设备。放不下标签时仍保留轮廓。电脑的电源状态取自方块，海龟的电源状态需要位置和编号都匹配的服务端快照。**海龟没有电源框表示状态未知**，灰框才表示关机。

## 远程服务器上的名称记忆

双方安装编号牌时，金色名称来自服务器实时快照。服务器只装 CC:Tweaked 时，客户端仍可显示设备编号，并从你正常连接有线调制解调器时收到的 CC 提示学习外设名。只装客户端无法获取海龟电源状态。

- 橙色表示历史名称。贴片式调制解调器标在目标方块上，未知名称显示灰色的 `chest_?` 等类型提示。整块式的历史名称集中标在调制解调器上，因为提示不包含方向。
- 只有 60 个客户端 tick 内能唯一匹配本人点击的连接提示才会被采用。模组不会主动点击或发送查询。再次右键可能断开正在使用的设备。F8 和 F1 只影响显示。
- 缓存按服务器地址和维度分开存入游戏目录的 `ccnames/memory-v1/`，每组最多 4096 条。拆除、断开、改向或目标类型变化会清除相关记录。未加载区块保留记录，同类型原地替换或换周目可能留下旧名称。退出游戏后可以删除缓存文件。

[上游 1.1.1 的单机、服务器和历史名称截图](https://github.com/xiaofuwill/CC-Names/tree/09c353d68f079ad67254a42c3486030bd7994ccd/docs/screenshots) 来自 Minecraft 1.20.1 Forge。移植版的验证范围见 [开发说明](DEVELOPMENT.md)。

## 安装

将本分支的 1.1.1 JAR 和适配的 CC:Tweaked 放入同一游戏实例的 `mods/` 目录。同时安装对应的 Fabric API。升级前先移出旧版编号牌 JAR，保留 CC:Tweaked。

## 构建与验证

开发环境使用 JDK 21、Loom 1.6.12 和 Gradle 8.8。首次构建需要网络下载 Minecraft、Fabric Loom、Fabric API 和 CC:Tweaked 依赖。

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

首次启动请保持联网，让 Gradle 缓存客户端库和游戏资源。缓存完整后即可离线启动。

```powershell
.\gradlew.bat runClient
.\gradlew.bat runClient --offline
```

产物位于 `build/libs/ccnames-1.1.1+1.21.1-fabric-1.122.0.jar`。可以使用 `runClient` 和 `runServer` 启动 Fabric 开发环境。

`selfTest` 覆盖投影与轮廓、距离淡化、显示顺序、供电状态、快照兼容性与本地名称记忆。

## 目录

- `src/main/java/ccnames` 保存 Java 源码。
- `src/main/resources/fabric.mod.json` 保存 Fabric 元数据和依赖声明。
- `src/main/resources/assets/ccnames/lang` 保存中英文语言文件。
- `tests/ccnames` 保存自动化检查。
- `docs/PROTOCOL.md` 说明快照格式与兼容性。

## 分支

本工作树对应 [`mc/1.21.1-fabric`](https://github.com/HsMourait/CC-Names-Diffusion/tree/mc/1.21.1-fabric)。`main` 跟踪上游的 1.20.1 Forge 代码，其他游戏版本和加载器各有[独立分支](https://github.com/HsMourait/CC-Names-Diffusion/branches)。

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。本项目与 Minecraft、Fabric、NeoForge、Forge 和 CC:Tweaked 没有隶属关系，依赖项受其各自许可证约束。
