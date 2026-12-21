# 频道与快照协议（ccnames:nearby）

本文记录 CC 编号牌 1.0.2 的网络协议。1.0.0 与 1.0.1 使用同一个频道名、协议版本和消息编号，但快照到连接列表为止。实现位于 [src/ccnames/CCNames.java](../src/ccnames/CCNames.java)。

## 概要

- 只有服务端向客户端发送快照；客户端没有请求、确认或写入消息。
- 快照只包含：维度、附近已激活有线调制解调器暴露的外设名、附近海龟的编号与供电状态。
- 不包含容器内容、终端文本、背包、玩家数据、命令或按键事件。
- 用于渲染附近标签与供电框；不改变 CC 电脑、海龟、外设或网络连接状态。

## 频道与方向

| 项目 | 值 |
| --- | --- |
| 频道名 | ccnames:nearby（ResourceLocation，命名空间 ccnames，路径 nearby） |
| 协议版本 | "1" |
| 协商 | NeoForge `RegisterPayloadHandlersEvent`，协议版本 "1"，服务端向客户端 |
| 消息类 | CCNames.Snapshot |
| 载荷类型 | `CustomPacketPayload.Type`，资源位置 `ccnames:nearby` |
| 方向 | `PayloadRegistrar.playToClient` |
| 线程 | NeoForge 默认主线程；客户端由 ClientLabels 的接收器处理 |

服务端只向安装并注册该载荷的客户端发送。NeoForge 的非可选载荷要求双方安装本模组，未安装的客户端不会完成该网络注册。

## 发送条件与扫描范围

- 在服务端玩家 tick 的结束阶段（PlayerTickEvent，END），仅处理 ServerPlayer，且玩家 tickCount 能被 10 整除时执行（约每 0.5 秒）。
- 扫描玩家位置周围 20 格（RANGE=20）的已加载区块：只通过 chunkSource.getChunkNow 取区块，不加载新区块、不逐方块扫描；跳过已移除的方块实体；按方块实体位置与玩家位置的欧氏距离平方不超过 400 进行筛选。
- 对 CableBlockEntity：读取线缆方块状态的 MODEM 面，只有 isPeripheralOn() 为真才视为激活；取该面上的 WiredModemPeripheral，读取实时 getNameLocal()[0]。
- 对 WiredModemFullBlockEntity：只有 PERIPHERAL_ON 为真才视为激活；对六个方向分别读取外设。整块式调制解调器可以产生最多六条连接。
- 只接受实时外设名：非 null、非空白、长度不超过 128 个字符。每个玩家最多收集 512 条连接（MAX_LINKS）。
- 对每个 TurtleBlockEntity：读取 getComputerID() 与 getServerComputer()；on 为“实时服务端电脑对象存在且 isOn() 为真”。只读取实时注册表，不会为了取状态而创建电脑或分配编号；未分配的海龟 id 可以是 -1。每个玩家最多收集 512 条海龟状态（MAX_TURTLES）。
- 对每个玩家保存上一次快照（WeakHashMap），快照内容变化，或 tickCount 能被 60 整除时（约每 3 秒）发送一次。

## 快照二进制格式

编码使用 Minecraft FriendlyByteBuf 的字段顺序。除特别注明外，整数为 VarInt。

| 顺序 | 字段 | 编码 | 说明 |
| --- | --- | --- | --- |
| 1 | dimension | ResourceLocation | 快照所属维度 |
| 2 | linkCount | VarInt | 连接条数，读取范围 0 到 512 |
| 3 | links[linkCount] | 重复结构 | 每条连接的调制解调器、面和外设名 |
| 3.1 | modem | BlockPos | 有线调制解调器所在方块；切片式为线缆方块，整块式为调制解调器本体 |
| 3.2 | side | 无符号字节 | 外设暴露的面，为 Minecraft 1.21.1 Direction 枚举的序号 0 到 5 |
| 3.3 | name | String，最多 128 字符 | 实时外设本地名，如 chest_7 |
| 4 | turtleCount | VarInt | 仅当海龟表非空时写入；读取范围 0 到 512；没有尾部数据时视为 0 |
| 5 | turtles[turtleCount] | 重复结构 | 每项为一只海龟的状态 |
| 5.1 | pos | BlockPos | 海龟方块位置 |
| 5.2 | id | VarInt | 海龟电脑编号，未分配时可为 -1 |
| 5.3 | on | boolean | 实时服务端电脑存在且 isOn() |

说明：

- Direction 序号来自 Direction.values() 的顺序，读取端与写入端都调用同一枚举；序号大于等于 6 会被拒绝。
- 海龟状态通过 Map 按方块位置保存；重复坐标不是合法快照。
- dimension 在接收端与当前客户端维度比较；不一致的快照会被忽略。
- 发送端在没有海龟状态时完全不写第 4、5 段。读取端在读完连接列表后检查缓冲区是否仍可读，只有在仍有数据时才读取 turtleCount。

## 兼容性

- 1.0.0 与 1.0.1 服务端只发送第 1 到 3 段。1.0.2 客户端读取时因为缓冲区没有剩余数据，得到空海龟表；不会把“没有状态”推断为关机，而是不画供电框。
- 1.0.2 服务端在海龟表非空时追加第 4、5 段；为空时只发送前缀，因此仅有连接列表的快照可由旧服务端发出，也可由没有海龟状态的 1.0.2 服务端发出。归档测试只验证“1.0.2 客户端读取旧版前缀”，不声称旧客户端能完整处理带海龟状态的 1.0.2 新快照。
- 频道协议版本字符串仍为 "1"，1.0.0、1.0.1、1.0.2 共用一个频道和消息编号。
- 读取端校验：linkCount 与 turtleCount 均须在 0 到 512 之间；face 小于 Direction 枚举长度；海龟位置不重复。违反时抛出 IllegalArgumentException，由 NeoForge 网络层处理为解码错误。
- 名字解码使用 String 最大长度 128 的限制，服务端发送时也只采集不超过 128 字符的实时名字。

## 客户端状态与供电判定

- 客户端收到快照时核对：当前有客户端连接与玩家、数据包来自当前连接，且快照维度等于当前客户端维度；否则丢弃。
- 快照计时 age 在每次收到快照时清零。客户端 tick 中 age 每 tick 加一，当 age 大于 100（约 5 秒）时丢弃快照并清空标签状态。
- F8 在“附近 → 仅准星 → 关闭”之间切换。标签数据每 5 tick 或状态变化时刷新；关闭模式不刷新显示。
- 电脑供电状态来自当前世界中该电脑方块的状态：ComputerState.OFF 显示 OFF（灰色）；ON 与 BLINKING 都显示 ON（绿色）。电脑缺失或无状态时不画框。
- 海龟供电状态仅来自快照中位置相同且编号相同的 TurtlePower。缺失、编号不匹配、快照为空或已过期时显示 NONE，不画框。
- 供电框颜色：ON 为 0xFF56F58A，OFF 为 0xFF9DA4AF；边框与文字间距均为 12 像素；NONE 不留间距。当前没有状态段时旧海龟状态不会被当成关机。
- 读取供电框与标签仅是客户端显示行为，不会发送确认或改变世界。

## 安全与范围说明

- 频道只读、只由服务端发往客户端；协议中没有写入请求。服务端不会下发容器物品、终端屏幕、聊天内容或玩家背包。
- 同步范围由服务端按 20 格距离决定；不按墙体遮挡、领地或权限过滤。客户端只在本地做遮挡与可视检测，不能阻止已安装模组的客户端读取快照内容。
- 该快照不具备额外访问控制，安全性依赖 Minecraft 和 NeoForge 的连接身份与网络传输。不要把本载荷当作保护游戏内数据的机制。
- 非官方服务器或模组可以自行发送构造的快照；客户端会做维度、连接与长度/编号校验，但不会验证服务端身份。请只在可信环境使用。

## 相关源码

- 频道、扫描、快照编码与发送：[CCNames.java](../src/ccnames/CCNames.java)
- 供电枚举与布局计算：[Layout.java](../src/ccnames/Layout.java)
- 客户端接收、快照过期与渲染：[ClientLabels.java](../src/ccnames/ClientLabels.java)
- 封包、供电与版本范围测试：[Checks.java](../tests/ccnames/Checks.java)
