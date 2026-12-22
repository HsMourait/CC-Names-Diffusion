# 频道与快照协议（ccnames:nearby）

本文记录 CC Names 1.1.1 的 Fabric 网络快照。实现位于 [src/main/java/ccnames/CCNames.java](../src/main/java/ccnames/CCNames.java)。

## 概要

- 只有服务端向客户端发送快照，客户端没有请求或写入消息。
- 快照包含维度、附近已激活有线调制解调器暴露的外设名，以及附近海龟的编号和供电状态。
- 不包含容器内容、终端文本、背包、玩家数据、命令或按键事件。

## 频道与发送

| 项目 | 值 |
| --- | --- |
| 频道名 | ccnames:nearby |
| 方向 | 服务端到客户端 |
| 注册 API | Fabric `ServerPlayNetworking` 与 `ClientPlayNetworking` |
| 缓冲区 | Minecraft `FriendlyByteBuf` |

服务端检查客户端是否可发送 `ccnames:nearby`，没有安装本模组的客户端不会收到该快照。

`ServerPlayNetworking.send` 在编码阶段仍会访问传入的缓冲区。发送方交给网络层后不主动释放该缓冲区。

## 扫描范围

- 服务端每 10 tick 检查一次玩家周围 20 格的已加载区块，只使用 `getChunkNow`，不会加载新区块。
- 贴片式和整块式有线调制解调器只收集实时激活的外设名。
- 每名玩家最多同步 512 条连接和 512 条海龟状态，每个名字最多 128 字符。
- 快照变化时发送，或每 60 tick 重发一次保持状态。

## 快照二进制格式

编码使用 `FriendlyByteBuf`，字段顺序如下。

| 顺序 | 字段 | 编码 |
| --- | --- | --- |
| 1 | dimension | ResourceLocation |
| 2 | linkCount | VarInt，范围 0 到 512 |
| 3 | links | modem BlockPos、side 无符号字节、name 字符串 |
| 4 | turtleCount | 可选 VarInt，范围 0 到 512 |
| 5 | turtles | pos BlockPos、id VarInt、on boolean |

没有海龟数据时完全省略尾部字段。读取端在连接列表之后检查缓冲区是否仍有数据，因此可以读取旧版快照。方向序号使用 `Direction.values()`，重复海龟坐标、非法计数和非法面序号会被拒绝。

## 客户端状态

客户端核对数据包来源连接和当前维度。快照超过 100 tick 没有更新时会丢弃。电脑状态来自本地电脑方块状态，海龟状态只在收到位置和编号匹配的服务端数据时显示。

## 客户端名称记忆

`ClientMemory` 只在远程连接上启用。它把本人对有线调制解调器的点击与 CC:T 的可翻译连接或断开提示匹配，不增加网络消息。`NameMemory` 只接受 `chat.computercraft.wired_modem.peripheral_connected` 和 `chat.computercraft.wired_modem.peripheral_disconnected`，一次 1 至 6 个名称，每个最多 128 字符，整个名称列表最多 800 字符。普通文本、超时或位置有歧义的提示会被忽略。

点击与提示之间最多相隔 60 个客户端 tick。连接提示到达后再等待最多 60 tick，确认位置、朝向、目标类型和激活状态。断开时删除记录。贴片式调制解调器只匹配一个名称，整块式的多个名称无法据此确定方向。

每个服务器地址和维度在 `ccnames/memory-v1/` 下单独存储，每组最多 4096 条。文件只记录坐标、面、方块类型与外设名。每 20 tick 检查一次已加载的位置，并把变更写入本地文件，切换维度或退出时也会保存。未加载的位置暂不清除。记录不包含聊天原文，不上传到服务端。

实时快照始终优先。没有有效快照时，客户端可以显示历史名称，无法据此推断海龟电源状态。F8 依次切换穿墙、仅可见、仅准星和关闭。显示数据每 5 tick 或在状态变化时更新，隐藏界面不停止记忆。

相关实现见 [ClientMemory.java](../src/main/java/ccnames/ClientMemory.java)、[NameMemory.java](../src/main/java/ccnames/NameMemory.java) 和 [MemoryChecks.java](../tests/ccnames/MemoryChecks.java)。

## 安全与范围说明

频道只读，由服务端向客户端发送。同步范围按距离决定，不按墙体、领地或权限过滤。客户端只在本地做遮挡和可视检测。不要把本频道当作保护游戏内数据的机制。
