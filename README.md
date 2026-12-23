<p align="center"><img src="logo.png" width="128" alt="CC Names: Diffusion"></p>

# CC Names: Diffusion

**简体中文** · [English](README_en.md)

在 Minecraft 中直接查看附近 CC:Tweaked 电脑与海龟的编号、供电状态，以及接入有线网络的外设名称。将准星对准设备或相连的调制解调器，即可查看详情。

[下载模组](https://github.com/HsMourait/CC-Names-Diffusion/releases) · [中文说明](Description_zh.md) · [English guide](Description_en.md) · [更新日志](CHANGELOG_zh.md) · [Changelog](CHANGELOG_en.md)

![游戏内的设备标签与轮廓](Sundries/Base%20Display%201.png)

## 下载与安装

按 Minecraft 版本和加载器选择对应的 JAR，与 CC:Tweaked 一同放入游戏实例的 `mods` 文件夹。Fabric 版还需安装 Fabric API。完整依赖与各版本下载链接见[支持版本](Description_zh.md#支持版本)。

| Minecraft | 加载器 | Java |
| --- | --- | --- |
| 1.18.2、1.19.2 | Forge | 17 |
| 1.20.1 | Fabric | 17 |
| 1.21.1 | Fabric、NeoForge | 21 |
| 26.1.2 | Fabric、NeoForge | 25 |

**Minecraft 1.20.1 Forge** 由原项目 [CC Names](https://github.com/xiaofuwill/CC-Names) 维护，请前往原仓库下载。

## 显示与联机

按 **F8** 依次切换「穿墙」「仅可见」「仅准星」与「关闭」。默认显示周围 20 格内已加载的设备，墙后的标记随距离淡化。按 **F1** 可随游戏界面一并隐藏标记。

| 功能 | 单人游戏或双端安装 | 联机时仅客户端安装 |
| --- | --- | --- |
| 电脑与海龟编号、电脑供电状态 | 可见 | 可见 |
| 有线外设名称 | 实时同步，金色显示 | 仅显示本人接入时记住的历史名称，橙色显示 |
| 海龟供电状态 | 实时同步 | 未知，不显示电源框 |

电源框为绿色时表示开机，灰色表示关机。服务端按距离同步设备信息，不按墙体、领地或玩家权限过滤。

[更多游戏截图与项目随笔](Sundries/) · [各版本源码](https://github.com/HsMourait/CC-Names-Diffusion/branches) · [发布指南](.github/RELEASING.md)

## 来源与许可

CC Names: Diffusion 经原作者同意，基于 [CC Names](https://github.com/xiaofuwill/CC-Names) 移植。

* **MIT 许可证**适用于沿用的原作内容。分发原作副本或实质性部分时，须保留原作的版权声明与许可声明。
* **The Unlicense** 适用于 HsMourait 有权授权的全部原创贡献，包括代码、文档和素材。

完整条款与适用范围见 [LICENSE](LICENSE)。
