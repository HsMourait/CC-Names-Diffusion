# 开发脚本（dev）

这里保存 CC Names 开发期间使用的自写脚本，用于查看 Forge/CC 的 API、反汇编相关字节码、核对 CC 两个版本的差异、检查显示/聊天/内存实现，以及验证发布文件。它们属于开发记录，不是运行模组所需。脚本可能依赖本机的 PCL 版本目录、两份 CC:Tweaked JAR（1.120.0 与 1.120.2）、Forge SRG 库和 javap；在其他机器上运行前请设置环境变量。脚本与本文档同样由 AI 生成，按 MIT License 发布。

## 重要：未包含的第三方生成文件

原始 CC-Names/dev 目录还包含开发时生成的参考文件：

- dev/*.txt：对 CC:Tweaked 类运行 javap -p -c 得到的字节码反汇编，例如 CableBlock.txt、TurtleBlockEntity.txt、WiredModemPeripheral.txt。
- dev/*.api：对 Minecraft、Forge 类运行 javap -public 得到的 API 签名，例如 GuiGraphics.api、FriendlyByteBuf.api。
- dev/names.txt：由本机 Mojang 与 MCP 映射文件转换出的方法名称映射，约 160 KB。
- dev/__pycache__/：运行脚本产生的 Python 字节码缓存。

它们由第三方 JAR 或映射文件生成，不属于本项目 MIT 许可的覆盖范围，没有包含在本仓库中，.gitignore 也已排除 dev/*.txt、dev/*.api、dev/names.txt 以及 __pycache__。需要查阅时，请在拥有合法安装的环境里用下列脚本重新生成；不要把这些生成物提交回本仓库。dev/ 目录只跟踪 21 个自写脚本与本文档。

## 先决条件

- 在 PowerShell 中运行 `$env:CCNAMES_PROFILE = '你的 HBF 版本目录'`，或在 Git Bash 中运行 `export CCNAMES_PROFILE='你的 HBF 版本目录'`。建议使用绝对路径。
- 从仓库根目录执行下方示例。Python 工具相对脚本位置写入 dev/，不要求仓库目录叫 CC-Names。使用 javap 查看 CC 类时请保留一个已启用的受支持 CC JAR。版本对比需要两个版本，其中一个可以是 .jar.disabled。
- 第三方参考文件不会自动随仓库提供；build.py 的构建与测试不需要这些文件。

## 脚本一览

| 脚本 | 用途 |
| --- | --- |
| api.py | 对 Minecraft/Forge 类运行 javap -public，把签名写入 dev/类名.api。参数可用 f:/m:/c: 前缀代替 net.minecraftforge./net.minecraft./com.mojang.blaze3d.。 |
| blockstate.py | 导入 build，查看 StateHolder/GuiGraphics 的属性方法与已安装 CC 中 ComputerBlock 的类型。 |
| chatAPI.py | 导入 build，检查 Forge 客户端聊天/网络事件与 CC ChatHelpers、CableBlockEntity、WiredModemFullBlockEntity 的字节码；查看连接提示的文本复制与外设名格式。使用临时目录。 |
| chatroute.py | 导入 build，反汇编 ServerData、ForgeHooksClient、Minecraft、ClientPacketListener 与 ChatListener，检查客户端聊天事件路由方式。 |
| checksync.py | 导入 build，反汇编 TurtleBrain.writeDescription 中的同步字段，并查看 Forge IndexedMessageCodec 的解码实现。 |
| compare_cc.py | 在 mods 目录中比较 CC:Tweaked 1.120.0 与 1.120.2 的 mods.toml 与所选类是否字节一致。 |
| compat.py | 在 Forge 47.4.10 JAR 中查找引用 IGNORE_ALL_VERSION 的类。 |
| dump.sh | 批量调用 map.py 与 api.py 重新生成 names.txt 和部分 .api 文件的示例命令。 |
| env.py | 从 build.py 共享版本目录与 libraries 路径；直接运行时打印已安装模组信息和 HBF 库列表。 |
| inspect_display.py | 扫描本机 mods 中 Jade/JadeAddons/AdvancedPeripherals 与 CC:Tweaked 的类名，查看显示集成与 CC 外设名 API 的候选。 |
| localname.py | 比较两个 CC 版本中 WiredModemPeripheral.getNameLocal() 的字节码实现。 |
| map.py | 读取 Minecraft 客户端映射与 MCP 配置，按命令行给出的类名打印方法名称映射；dump.sh 将其输出重定向到 names.txt。 |
| map_outline.sh | 调用 map.py 的示例，查询 BlockBehaviour$BlockStateBase 与 MultiBufferSource$BufferSource 的映射名称。 |
| method.py | 按类名与正则表达式筛选方法并打印 javap -p -c 输出；用法如 类名:正则。 |
| method.sh | method.py 的示例调用，用于反汇编若干 Forge/Minecraft 方法。 |
| outline_api.py | 导入 build，用 javap 查看 GuiGraphics、BlockBehaviour$BlockStateBase、VoxelShape、AABB、VertexConsumer 中轮廓渲染相关方法的签名与字节码。 |
| power.py | 导入 build，对两个 CC 版本反汇编 ComputerBlock、ComputerState、TurtleBlockEntity、TurtleBrain 等类的供电相关方法。 |
| probe.py | 不带参数时列出 CC JAR 中相关类；带类简单名时生成 dev/类名.txt 字节码反汇编。 |
| release.py | `--verify-archives` 只读核对根目录归档；无参数时校验 dist/ 的候选 JAR 并在 dist/ 打包源码；`--compare` 额外逐条对照同版本已发布 JAR。 |
| render.py | 查看 LevelRenderer、GameRenderer、ForgeHooksClient、NetworkRegistry 中与渲染阶段、位姿栈和网络有关的字节码。 |
| verify.sh | method.py 的示例调用，核对若干映射方法名。 |

## 生成参考文件的示例

在仓库根目录设置好上述环境变量后：

~~~bash
# 查看 CC 类名
python dev/probe.py

# 反汇编某个 CC 类到 dev/类名.txt
python dev/probe.py WiredModemPeripheral

# 重新生成名称映射（输出较长）
python dev/map.py Connection Font KeyMapping Options Minecraft > dev/names.txt
~~~

dump.sh 与 verify.sh、method.sh 中包含更多作者实际使用的调用示例。生成的文件已经列入 .gitignore；提交前请确认没有把第三方反汇编或映射误加入暂存区。release.py 不会重写根目录中的已发布文件。

## 与构建的关系

正式的构建、测试与 1.0.3–1.1.1、1.0.2 归档验证记录见 [../DEVELOPMENT.md](../DEVELOPMENT.md)；网络与快照格式、四档显示和本地记忆见 [../docs/PROTOCOL.md](../docs/PROTOCOL.md)。build.py 的编译与自动化测试不依赖本目录脚本或任何未发布的参考转储。
