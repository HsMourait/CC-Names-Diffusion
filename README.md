# CC Names: Diffusion

**CC Names: Diffusion 1.1.1** 将 [CC Names 1.1.1](https://github.com/xiaofuwill/CC-Names/tree/09c353d68f079ad67254a42c3486030bd7994ccd) 移植到 Minecraft 1.19.2 Forge。它为附近的 CC:Tweaked 设备显示编号、外设名称、轮廓和可用的供电状态。

## 当前分支

| 分支 | 游戏版本 | 加载器 | CC:Tweaked | Java |
| --- | --- | --- | --- | --- |
| `main` | Minecraft 1.20.1 | Forge | 1.120.0 或 1.120.2 | 17 |
| `mc/1.19.2-forge` | Minecraft 1.19.2 | Forge 43.5.0 | 1.101.4 | 17 |

本工作树对应 `mc/1.19.2-forge`。其他游戏版本和加载器见[分支列表](https://github.com/HsMourait/CC-Names-Diffusion/branches)。工作树的使用方法见 [DEVELOPMENT.md](DEVELOPMENT.md)。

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

将本分支的 1.1.1 JAR 和适配的 CC:Tweaked 放入同一游戏实例的 `mods/` 目录。升级前先移出旧版编号牌 JAR，保留 CC:Tweaked。

## 构建与验证

需要 JDK 17 或兼容版本。首次构建需要网络以下载 Minecraft Forge、Gradle 插件及 CC:Tweaked 依赖。CC:Tweaked 1.101.4 从 Modrinth Maven 取得，仓库不保存第三方 JAR。

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

构建产物位于 `build/libs/cc-names-diffusion-1.1.1+1.19.2-1.101.4.jar`，文件名末尾标注其适配的 CC:Tweaked 版本。JAR 包含 MIT 许可证文本。可用以下任务启动 Forge 开发客户端或服务端：

```powershell
.\gradlew.bat runClient
.\gradlew.bat runServer
```

`selfTest` 覆盖投影与轮廓、距离淡化、显示顺序、供电状态、快照兼容性与本地名称记忆。

## 目录

- `src/main/java/ccnames` 保存 1.19.2 移植源码。
- `src/main/resources` 保存 Forge 元数据和语言资源。
- `tests/ccnames` 保存自动化检查。
- `docs/PROTOCOL.md` 说明客户端与服务端使用的快照格式。
- `DEVELOPMENT.md` 记录开发环境、验证状态和发布流程。
- `LICENSE` 保存 MIT 许可证文本。README 中的来源说明及原项目链接记录移植来源。

## 来源与许可证

项目名称为 **CC Names: Diffusion**。此分支移植自原项目 **CC Names**。仓库所有者说明，开始移植前已取得原作者的明确同意。原 MIT 许可证及版权声明保留在 [LICENSE](LICENSE) 中，分发时也应一并保留。

本项目与 Minecraft、Forge、CC:Tweaked 没有隶属或官方背书关系。依赖项受其各自许可证约束。

仓库地址为 [HsMourait/CC-Names-Diffusion](https://github.com/HsMourait/CC-Names-Diffusion)。原仓库地址为 [xiaofuwill/CC-Names](https://github.com/xiaofuwill/CC-Names)。
