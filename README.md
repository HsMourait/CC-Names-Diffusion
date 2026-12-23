# CC 编号牌 · CC Names

靠近电脑和海龟，就能在方块旁看到编号。单机或服务端也安装编号牌时，接入有线调制解调器的箱子还会显示实时外设名，无需逐个右键。准星对准目标，可查看写 Lua 时用的完整名称，例如 `minecraft:chest_7`。

**[下载 v1.2.0 JAR](https://github.com/xiaofuwill/CC-Names/releases/download/v1.2.0/CC-Names-1.20.1-Forge-1.2.0.jar)** · [所有版本与源码](https://github.com/xiaofuwill/CC-Names/releases) · [使用指南](docs/USAGE.md) · [更新日志](CHANGELOG.md) · [校验值](SHA256SUMS.txt)

| Minecraft | 加载器 | CC:Tweaked | Java | 分支 |
| --- | --- | --- | --- | --- |
| **1.20.1** | Forge ≥ 47.4.10 且 < 48 | **1.105.0 起，含全部 43 个已发布正式版** | 17 | 当前分支 `main` |
| 1.18.2 | Forge 40.3.0 | 1.101.3 | 17 | [CC Names: Diffusion](https://github.com/xiaofuwill/CC-Names/tree/mc/1.18.2-forge) |

上方下载仅适用于 **1.20.1 Forge**，不适用于 Fabric 或 1.18.2。**所有 CC 版本共用同一个编号牌 JAR**，不需要降级或同时安装多份 CC。已用 1.105.0 至 1.122.0 的全部官方正式版及一个开发快照做隔离编译与自动化测试，并非逐版进游戏实测。后续版本不设上限，但需另行验证。[测试清单与复现](DEVELOPMENT.md#compatibility)

![单机：电脑、海龟、有线外设名、供电状态和描边](docs/screenshots/latest-1.1.1-singleplayer.png)

## 安装和使用

1. 退出游戏。将下载的 **JAR** 放入当前实例的 `mods/` 文件夹，与 CC:Tweaked 并列。保留一个 CC 主模组和一个编号牌，移除旧版编号牌。不要安装源码 ZIP。
2. 进入世界，靠近已加载的设备（玩家周围 **20 格**）。电脑和海龟无需接线；普通容器需要先通过有线调制解调器接入。这里显示附近的设备，不是整个网络清单。
3. **F8** 循环切换：穿墙（墙后随距离变淡）→ 仅可见 → 仅准星 → 关闭。可在按键设置中改键。**F1** 同时隐藏界面与标签。联机请遵守服务器规则。

## 服务器也要装吗？

| 能看到什么 | 单机 / 服务器也装 v1.2.0 | 远程服只装客户端 |
| --- | :---: | :---: |
| 电脑、海龟的本机 ID | ✓ | ✓ |
| 电脑的开关机状态 | ✓ | ✓ |
| 海龟的开关机状态 | ✓ | 未知，不画框 |
| 有线外设名 | 实时同步 | 仅本人连接时学到的历史名 |

**想免点击看到实时外设名，联机时需要服务端同步。** 服务器没装时，客户端只能从你正常接入设备时收到的 CC 原版提示中记住名称，不能自动补全已接入的设备。不要为了采集编号而断开正在工作的网络。原有服务端在其支持的 CC 版本上可继续使用；换到其他 CC 版本时，服务端的编号牌也请更新至 1.2.0。

- **蓝色**是电脑 ID，**薄荷绿**是海龟 ID。左侧绿框表示开机，灰框表示关机；**没有框不代表关机**。
- **金色**是实时外设名，**橙色**是可能过期的本地记录，灰色问号表示名称未知。浮签缩写和本机 ID 不能代替 Lua 的完整外设名。
- 服主注意：同步按距离筛选，不按墙体或领地过滤；不会发送容器内容或终端文字。[数据与协议说明](docs/PROTOCOL.md)

<details>
<summary>查看联机效果与历史版本截图</summary>

![1.1.1（服务器截图）：标签、轮廓描边与距离淡化效果](docs/screenshots/latest-1.1.1.png)

1.1.1（服务器截图）：附近标签、轮廓描边与距离淡化效果。

![1.1.1（服务器缓存记录）：多外设标签与轮廓描边](docs/screenshots/latest-1.1.1-server-cache.png)

1.1.1（服务器缓存记录）：服务器环境中的多组外设标签、编号缩写与轮廓描边效果。

![1.0.3：电脑与海龟的供电状态标签，以及有线外设名 barrel_221](docs/screenshots/power-status-and-peripheral.png)

1.0.3：电脑 #0 与海龟 #1 的供电状态框，以及右侧的有线外设名 <code>barrel_221</code>。

![1.0.0：多台电脑、海龟与有线外设附近的标签](docs/screenshots/nearby-labels-crowded.jpg)

1.0.0：附近电脑、海龟与有线外设的编号和“已接入”标签；“已接入”表示有线调制解调器已连接，但对应服务端未安装该模组，因此没有收到具体外设名。

</details>

[使用与排查](docs/USAGE.md) · [历史版本下载](docs/USAGE.md#版本与下载) · [构建与测试](DEVELOPMENT.md) · [开发脚本](dev/README.md) · [英文介绍](https://github.com/xiaofuwill/CC-Names/blob/Description/Description_en.md)

## 许可与声明

[MIT](LICENSE) · Copyright (c) 2026 CC Names contributors。本项目由 AI 开发，仓库所有者提出需求、审核、进行游戏内验证并决定发布。[开发声明与第三方说明](NOTICE.md)。本项目与 Mojang、Microsoft、Forge、CC:Tweaked 无隶属或背书关系。
