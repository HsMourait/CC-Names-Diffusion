# CC编号牌：扩散

让身边的 CC:Tweaked 电脑、海龟和有线外设“开口说话”——无需打开终端或反复翻查线缆，直接在视野中一眼看清设备编号、外设名称与供电状态。

---

## 核心特性

### 一目了然的设备信息

靠近电脑（Computer）与海龟（Turtle）时，就能直接在画面中看到它们的编号。编号旁的**绿框**表示开机，**灰框**表示关机。海龟若没有电源框，说明暂时无法得知它的开关机状态。

通过有线调制解调器接入的外设也有自己的标签。**金色**的名称来自实时同步，**橙色**的名称来自本地历史记录。名称未知时，会以**灰色**显示 `chest_?` 或「已接入」等提示。

### F8 一键切换显示模式

随时按下 **F8**，即可在四种模式之间循环切换，按需控制画面清爽度。

* **穿墙（Through Walls）** 是默认模式。隔着墙也能看到周围的设备，距离越远，墙后的标签、电源框与轮廓就越淡。
* **仅可见（Visible Only）** 只显示视线未被方块遮挡的设备。
* **仅准星（Crosshair Only）** 只查看准星所指设备的详细信息。瞄准外设或相连的有线调制解调器，还能展开已知的外设全名。
* **关闭（Off）** 隐藏全部标签、电源框与轮廓，恢复纯净视野。

按 **F1** 隐藏游戏界面时，标签、电源框与轮廓也会一并隐藏。F1 和 F8 只影响显示，不妨碍客户端记住外设名称。

### 轻量、克制，支持仅客户端安装

* **就近显示**，只为你周围 **20 格**内已加载的设备添加标签与轮廓。
* **标签自动避让**，先为准星所指的设备留出位置，再优先显示看得见、离得近的设备。画面中放不下标签时，仍会保留设备轮廓。
* **只读显示**，不会修改世界状态。模组根据你的位置查找附近的设备，同步数据中不包含终端文本、容器内容、背包物品、玩家数据或命令。

### 单人与多人通用

在单人世界中，或在同样安装了编号牌的服务器上，附近有线外设的名称与海龟的供电状态会自动同步。

如果服务器装有 CC:Tweaked，却没有安装编号牌，**只在客户端安装也能用**。你依然能看到电脑与海龟的编号，以及电脑的开关机状态，但看不到海龟的供电状态。

- **接入有线外设时**，客户端会根据你点击的调制解调器和收到的 CC:Tweaked 连接提示，记住外设名称。没有服务端同步时，客户端无法自动补全已接入设备的名称。别为了查看名称再右键一次，以免断开正在使用的设备。
- **历史名称**按服务器地址和维度分别保存在游戏目录的 `ccnames/memory-v1/` 下，不会上传到服务器。服务器换了存档，或你在原地换上了同类设备，旧名称仍有可能显示。
- **服主请注意**，服务端安装编号牌后，会按距离同步设备信息，不会根据墙体、领地或玩家权限过滤。「仅可见」只影响客户端的显示。

---

## 支持版本

下表列出各移植版已验证的版本组合。点击模组版本号可前往对应的发布页。

| Minecraft | 加载器 | Fabric API | CC:Tweaked | Java | 模组版本 |
| --- | --- | --- | --- | --- | --- |
| 1.18.2 | Forge 40.3.0 | — | 1.101.3 | 17 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.18.2-forge-cct1.101.3) |
| 1.19.2 | Forge 43.5.0 | — | 1.101.4 | 17 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.19.2-forge-cct1.101.4) |
| 1.20.1 | Fabric Loader 0.16.14 | 0.92.13+1.20.1 | 1.122.0 | 17 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.20.1-fabric-cct1.122.0) |
| 1.21.1 | Fabric Loader 0.16.14 | 0.116.19+1.21.1 | 1.122.0 | 21 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.21.1-fabric-cct1.122.0) |
| 1.21.1 | NeoForge 21.1.265 | — | 1.122.0 | 21 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.21.1-neoforge-cct1.122.0) |
| 26.1.2 | Fabric Loader 0.20.1 | 0.155.5+26.1.2 | 1.120.0 | 25 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc26.1.2-fabric-cct1.120.0) |
| 26.1.2 | NeoForge 26.1.2.29-beta | — | 1.120.0 | 25 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc26.1.2-neoforge-cct1.120.0) |

Forge 和 NeoForge 版要求 CC:Tweaked 版本与表中完全一致。Fabric 版还需安装 Fabric API，表中的 Fabric Loader、Fabric API 和 CC:Tweaked 版本均为模组声明的最低版本。

如果使用 **Minecraft 1.20.1 Forge**，请前往原项目 [CC Names](https://github.com/xiaofuwill/CC-Names) 下载。

---

## 项目来源与许可

**CC Names: Diffusion** 是原项目 **[CC Names](https://github.com/xiaofuwill/CC-Names)** 的移植版本。

开始移植前已取得原作者的同意。沿用的原作内容保留 **MIT 许可证**及原版权声明。HsMourait 有权授权的原创代码、文档和素材适用 **The Unlicense**。详见[许可范围与完整条款](https://github.com/HsMourait/CC-Names-Diffusion/blob/Description/LICENSE)。
