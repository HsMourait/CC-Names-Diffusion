# 网络频道与快照格式

本文说明 CC Names 1.1.1 在 1.18.2 Forge 分支中 `ccnames:nearby` 的实现。对应源码位于 [CCNames.java](../src/main/java/ccnames/CCNames.java)，客户端处理位于 [ClientLabels.java](../src/main/java/ccnames/ClientLabels.java)。

## 频道

- 频道为 `ccnames:nearby`，协议版本字符串为 `1`，消息编号为 `0`。
- 消息只从服务端发往客户端，使用 Forge `PLAY_TO_CLIENT` 方向。
- 单人游戏的内存连接会发送快照。远程连接只向已声明该频道的客户端发送。
- 快照用于附近有线外设名和海龟电源状态的显示。消息不包含容器内容、终端文本、背包、玩家数据或命令。

Forge 通过 `NetworkRegistry.acceptMissingOr(PROTOCOL)` 允许一方缺少频道。双方都装有编号牌时，仍要求协议版本匹配。

## 采集与发送

- 服务端在玩家 tick 的结束阶段，每 10 tick 检查一次玩家周围 20 格内的已加载区块。
- 扫描通过 `ChunkSource.getChunkNow` 获取区块，不触发新区块加载。方块实体按与玩家位置的三维距离筛选。
- 贴片式调制解调器只有在 `CableModemVariant` 的名称以 `Peripheral` 结尾时读取其对应面的外设能力。整块式调制解调器只有 `PERIPHERAL_ON` 状态为真时读取各面的外设。
- 外设名从 `WiredModemPeripheral.getNameLocal()` 读取。只接受非空白且不超过 128 个字符的名称。
- 海龟状态包含实时电脑编号和 `isOn()` 结果。未分配编号可以为负值。每个玩家的快照最多收集 512 条连接和 512 条海龟状态。
- 快照变化时发送。若内容未变化，仍每 60 tick 发送一次以刷新客户端状态。

服务器按距离决定同步对象，不按墙体、领地或权限过滤。客户端才会执行视线遮挡检查。不要将此显示频道视为访问控制或隐私边界。

## 字段顺序

使用 Minecraft `FriendlyByteBuf` 编码。整数为 VarInt，除非另有说明。

| 顺序 | 字段 | 编码 | 内容 |
| --- | --- | --- | --- |
| 1 | `dimension` | ResourceLocation | 快照维度 |
| 2 | `linkCount` | VarInt | 连接条数，范围 0 至 512 |
| 3 | `links` | 重复结构 | 每项包含调制解调器方块坐标、面序号和名称 |
| 3.1 | `modem` | BlockPos | 调制解调器或线缆方块坐标 |
| 3.2 | `side` | 无符号字节 | `Direction.values()` 中的面序号 |
| 3.3 | `name` | 字符串 | 外设名称，最多 128 个字符 |
| 4 | `turtleCount` | VarInt，可选 | 海龟状态条数，范围 0 至 512 |
| 5 | `turtles` | 重复结构 | 每项包含坐标、编号和供电标志 |
| 5.1 | `pos` | BlockPos | 海龟方块坐标 |
| 5.2 | `id` | VarInt | 海龟电脑编号 |
| 5.3 | `on` | boolean | 服务端实时电脑对象存在且处于开机状态 |

没有海龟状态时发送端省略 `turtleCount` 和 `turtles`。接收端在读取连接项后检查缓冲区，若没有剩余字节则将海龟状态视为空表，以兼容早期只带连接列表的快照。

## 校验与客户端行为

- 接收端拒绝超出 512 条的连接数或海龟数，以及无效方向序号和重复海龟坐标。
- 接收端确认数据来自当前连接，且快照维度与客户端当前维度一致。
- 客户端快照超过 100 tick 未刷新后作废。缺少海龟状态或编号不匹配时不显示海龟电源框。
- 电脑方块状态 `OFF` 显示为关机，其余已定义电脑状态显示为开机。
- 快照只携带显示所需的名称、坐标、编号和开关状态，不改变世界状态。

## 客户端名称记忆

`ClientMemory` 只在远程连接上启用。它把本人对有线调制解调器的点击与 CC:T 的可翻译连接或断开提示匹配，不增加网络消息。`NameMemory` 只接受 `chat.computercraft.wired_modem.peripheral_connected` 和 `chat.computercraft.wired_modem.peripheral_disconnected`，一次 1 至 6 个名称，每个最多 128 字符，整个名称列表最多 800 字符。普通文本、超时或位置有歧义的提示会被忽略。

在 CC:T 1.101.3 中，原生连接提示也会使用 `ChatType.CHAT` 和全零发送者 UUID。只有系统消息或这种系统来源的聊天消息会交给翻译键解析器。

点击与提示之间最多相隔 60 个客户端 tick。连接提示到达后再等待最多 60 tick，确认位置、朝向、目标类型和激活状态。断开时删除记录。贴片式调制解调器只匹配一个名称，整块式的多个名称无法据此确定方向。

直接用 `--server` 启动而没有服务器列表记录时，以当前远程连接的主机与端口作为地址。每个服务器地址和维度在 `ccnames/memory-v1/` 下单独存储，每组最多 4096 条。文件只记录坐标、面、方块类型与外设名。每 20 tick 检查一次已加载的位置，并把变更写入本地文件，切换维度或退出时也会保存。未加载的位置暂不清除。记录不包含聊天原文，不上传到服务端。

实时快照始终优先。没有有效快照时，客户端可以显示历史名称，无法据此推断海龟电源状态。F8 依次切换穿墙、仅可见、仅准星和关闭。显示数据每 5 tick 或在状态变化时更新，隐藏界面不停止记忆。

相关实现见 [ClientMemory.java](../src/main/java/ccnames/ClientMemory.java)、[NameMemory.java](../src/main/java/ccnames/NameMemory.java) 和 [MemoryChecks.java](../tests/ccnames/MemoryChecks.java)。

自动化封包和边界测试位于 [Checks.java](../tests/ccnames/Checks.java)。
