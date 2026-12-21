# 频道与快照协议（ccnames:nearby）

本文记录 CC Names 1.0.2 的 Fabric 网络快照。实现位于 [src/main/java/ccnames/CCNames.java](../src/main/java/ccnames/CCNames.java)。

## 概要

- 只有服务端向客户端发送快照，客户端没有请求或写入消息。
- 快照包含维度、附近已激活有线调制解调器暴露的外设名，以及附近海龟的编号和供电状态。
- 不包含容器内容、终端文本、背包、玩家数据、命令或按键事件。

## 频道与发送

| 项目 | 值 |
| --- | --- |
| 频道名 | ccnames:nearby |
| 方向 | 服务端到客户端 |
| 注册 API | Fabric `ServerPlayNetworking`、`ClientPlayNetworking` 与 `PayloadTypeRegistry.clientboundPlay()` |
| 缓冲区 | Minecraft `FriendlyByteBuf` |

服务端检查客户端是否可发送 `ccnames:nearby`，没有安装本模组的客户端不会收到该快照。

## 扫描范围

- 服务端每 10 tick 检查一次玩家周围 20 格的已加载区块，只使用 `getChunkNow`，不会加载新区块。
- 贴片式和整块式有线调制解调器只收集实时激活的外设名。
- 每名玩家最多同步 512 条连接和 512 条海龟状态，每个名字最多 128 字符。
- 快照变化时发送，或每 60 tick 重发一次保持状态。

## 快照二进制格式

编码使用 `FriendlyByteBuf`，字段顺序如下。26.1.2 的官方类型名为 `Identifier`。

| 顺序 | 字段 | 编码 |
| --- | --- | --- |
| 1 | dimension | Identifier |
| 2 | linkCount | VarInt，范围 0 到 512 |
| 3 | links | modem BlockPos、side 无符号字节、name 字符串 |
| 4 | turtleCount | 可选 VarInt，范围 0 到 512 |
| 5 | turtles | pos BlockPos、id VarInt、on boolean |

没有海龟数据时完全省略尾部字段。读取端在连接列表之后检查缓冲区是否仍有数据，因此可以读取旧版快照。方向序号使用 `Direction.values()`，重复海龟坐标、非法计数和非法面序号会被拒绝。

## 客户端状态

客户端核对数据包来源连接和当前维度。快照超过 100 tick 没有更新时会丢弃。F8 在附近、仅准星和关闭之间切换，标签每 5 tick 或状态变化时刷新。电脑状态来自本地电脑方块状态，海龟状态只在收到位置和编号匹配的服务端数据时显示。

## 安全与范围说明

频道只读，由服务端向客户端发送。同步范围按距离决定，不按墙体、领地或权限过滤。客户端只在本地做遮挡和可视检测。不要把本频道当作保护游戏内数据的机制。
