# 开发与构建

## 环境

- Windows，Python 3.11+，JDK 17 或更高版本（编译使用 javac --release 17）。
- Minecraft 1.20.1、Forge 47.4.10、CC:Tweaked 1.105.0 起的任一 1.20.1 Forge 正式版，已安装在一个 PCL 版本目录中。
- 构建使用该版本目录的版本 JSON、mods 中的 CC 原版 JAR，以及 ../../libraries 中的 Forge 与 Minecraft SRG 依赖。不需要 Gradle，也不需要联网。
- 本模组不是 Fabric 模组，也不是通用 Forge 1.20.1 模组；mods.toml 限定 Forge [47.4.10,48)、Minecraft [1.20.1]、CC:Tweaked [1.105.0,)。

## 源码结构

~~~text
src/ccnames/CCNames.java       频道、快照编解码、服务端扫描与发送
src/ccnames/ModemState.java     兼容不同 CC 版本的线缆调制解调器激活判定
src/ccnames/ClientLabels.java   客户端接收、标签、F8 模式、遮挡检测与渲染
src/ccnames/Layout.java         投影、防重叠、模式与供电状态枚举、距离淡化
src/ccnames/Outline.java        选区包围盒的轮廓投影与近裁剪
src/ccnames/ClientMemory.java   远程服连接提示监听、记忆读写与显示查询
src/ccnames/NameMemory.java     按服务器地址/维度的外设名称记忆
tests/ccnames/Checks.java       自动化断言（1.1.1 起包含本地记忆检查调用）
tests/ccnames/MemoryChecks.java 本地记忆解析、持久化与清理断言
resources/META-INF/mods.toml    模组元数据与依赖
resources/assets/ccnames/lang/  中英文语言文件
build.py                        构建与测试脚本
dev/                            开发脚本与说明
~~~

## 构建

在仓库根目录执行：

~~~text
python build.py "你的 HBF 版本目录"
~~~

也可以设置环境变量 `CCNAMES_PROFILE` 后运行 `python build.py`，命令行路径优先。不指定路径也未设置变量时会提示用法。使用版本文件夹本身，不是 `mods` 文件夹。build.py 读取版本目录内同名 JSON（例如 HBF.json）的 libraries 列表，检查 mods 中的 CC:Tweaked .jar 或 .jar.disabled，核对 mods.toml 元数据，然后：

1. 用 javac --release 17 将 src/ccnames 编译到临时目录，并连同 resources 打包成候选 JAR。
2. 为发现的其余 CC 版本逐一独立编译，比较所有 .class 的字节；不一致则报错。
3. 编译 tests，并用 java -ea 运行 ccnames.Checks，将同一候选 JAR 与单个 CC JAR 放在类路径上。断言 CC 类的实际来源、声明范围包含正在测试的版本、排除旧版及允许新版本，并测试投影、电源、封包、边界与本地记忆。
4. 按 mods.toml 的版本号输出 `dist/CC-Names-1.20.1-Forge-1.2.0.jar`。`dist/` 不入库，根目录的原始发布文件不会被覆盖。

build.py 不改变 .jar 与 .jar.disabled 的启用状态。编译与自动化测试通过不等于实际启动游戏、进入服务器或多人联机验证。

<a id="compatibility"></a>
## 1.2.0 兼容性验证 · 2026-12-23

来源：[CC 官方 Maven](https://maven.squiddev.cc/cc/tweaked/cc-tweaked-1.20.1-forge/maven-metadata.xml) 与 [Modrinth 的 Forge 1.20.1 发布列表](https://modrinth.com/mod/cc-tweaked/versions?g=1.20.1&l=forge)。42 份 JAR 与 Modrinth 的 SHA-512 一致；另有 Maven 发布的 1.109.7 和开发快照 1.109.0-SNAPSHOT（20231025.094704-1）。以下范围的补丁号均包含两端，未发布的 1.120.1 不计入。

| CC:Tweaked 正式版 | 数量 | 隔离编译、字节码对比与同包断言 |
| --- | ---: | --- |
| 1.105.0、1.106.0–1、1.107.0、1.108.0–4、1.109.0–7 | 17 | 通过；无 isPeripheralOn() |
| 1.110.0–3、1.111.0、1.112.0、1.113.0–1、1.114.0–4 | 13 | 通过 |
| 1.115.0–1、1.116.0–2、1.117.0–1、1.118.0、1.119.0 | 9 | 通过 |
| 1.120.0、1.120.2、1.121.0、1.122.0 | 4 | 通过 |

测试环境：Minecraft 1.20.1、Forge 47.4.10、JDK 25（目标 Java 17）。43 个正式版逐一编译出相同的模组字节码；额外快照单独构建的 JAR 与正式候选包逐字节相同。六个方向各测频道开关 × 外设接入的四种组合，并验证纯线缆不激活。未做游戏内实测。后续版本允许加载不代表已获验证。

复现：将官方 JAR 单独放入测试目录（不要把多个 CC 放进游戏），文件名为 `cc-tweaked-1.20.1-forge-版本.jar`，可追加 `.disabled`。快照版本用其 mods.toml 中的 1.109.0-SNAPSHOT。构建不下载依赖，也不包含 CC 本体。未指定 `--cc-dir` 时读取所选实例的 mods；默认串行，`--jobs` 可选 1–8。

~~~text
python build.py "你的 HBF 版本目录" --cc-dir "单独存放 CC 的测试目录" --jobs 3
~~~

## 发布文件核验

~~~text
python dev/release.py --verify-archives
python dev/release.py --compare
~~~

- 第一条只需 Python 3.11+，无需游戏或 JDK。只读检查根目录 SHA-256 清单、JAR 和源码 ZIP 配对、CRC 与模组版本。向 main 推送或发起拉取请求时，GitHub Actions 运行这项检查及脚本语法检查，**不执行游戏依赖的 Java 测试**。
- 第二条在构建成功后使用，校验候选 JAR，并与同版本归档逐条比较解压后的内容。编译器版本不同可能产生不同字节码。构建固定 ZIP 时间戳，因此即使所有条目一致，归档整体哈希也可能与旧版不同。
- 新版本没有历史 JAR 可比时，直接运行 `python dev/release.py` 校验候选包。两种候选包检查成功后均生成 `dist/` 下的源码 ZIP。当前源码包包含更新后的文档和工具，不是历史发布 ZIP 的副本。

## 自动化测试覆盖

- 屏幕投影、裁剪、防重叠与 #数字短名。
- 1.1.1 四档 F8 顺序、遮挡与“仅可见”判定、301 个距离样本的透明度与 ARGB 淡化、可见标签优先。
- 轮廓投影、外轮廓边、视口/近平面裁剪与 2000 组随机相机变换。
- 所有 ComputerState：OFF 关闭，ON 与 BLINKING 均视为开机；供电颜色与间距；海龟状态缺失、编号不符时不着色。
- 512 条海龟状态、旧快照（没有尾部海龟段）、重复位置、非法海龟数与非法连接数、非法面序号。
- Minecraft 封包往返（0、1、6、512 条连接）、CC 六面与激活状态、Maven 版本范围。
- 远程服本地记忆（1.1.0 起）：CC 连接/断开系统消息解析、整块式多名列表、点击超时与歧义、延迟激活、损坏缓存跳过、地址/维度隔离、持久化、断开清除与方块变化清理。

## 归档验证（1.0.3–1.1.1，2026-12-22）

从三个版本的原始源码 ZIP 解出完整源码，在 JDK 25.0.3 和本机 HBF 版本目录的 Forge/CC 库下重新构建；源 ZIP 未修改：

- CC:Tweaked 1.120.0 与 1.120.2 两种环境均成功编译，测试全部 PASS。
- 1.0.3：生成 30,447 字节 JAR；与原始 CC-Names-1.20.1-Forge-1.0.3.jar 比较，20 个条目名称一致，逐条字节无差异。
- 1.1.0：生成 45,687 字节 JAR；与原始 1.1.0 JAR 比较，28 个条目名称一致，逐条字节无差异。
- 1.1.1：生成 47,047 字节 JAR；与原始 1.1.1 JAR 比较，28 个条目名称一致，逐条字节无差异。
- 归档环境不允许 build.py 使用 tempfile.TemporaryDirectory（无法在临时目录下创建子目录），所以使用固定构建目录脚本执行等价的 javac、JAR 打包与 java -ea 测试；未修改源码、build.py 或原始产物。
- 本次没有重建 1.0.0–1.0.2；1.0.2 在 2026-12-20 的重建结果见下一节，1.0.0 与 1.0.1 只核对原始产物哈希。

## 归档验证（1.0.2，2026-12-20）

使用 1.0.2 源码 ZIP 中的源码，在本机 JDK 25.0.3 和 HBF 版本目录的 Forge/CC 库下重新构建：

- CC:Tweaked 1.120.0 与 1.120.2 两种环境均成功编译，测试全部 PASS。
- 生成 26,768 字节的 JAR；与仓库中的原始 CC-Names-1.20.1-Forge-1.0.2.jar 比较，17 个条目名称一致，逐条字节无差异。
- 归档环境不允许使用 tempfile.TemporaryDirectory，因此用固定构建目录运行等价的 javac、JAR 打包与 java -ea 测试；未修改 build.py 或 1.0.2 源码。
- 1.0.0 与 1.0.1 在归档中只核对 JAR/源码 ZIP 的 SHA-256 与 ZIP 成员，不声称重新构建或重新测试。

## 开发脚本

dev/ 保存开发时用于查看 Forge/CC API、反汇编字节码、检查显示与聊天路由、比较多个 CC 版本差异、核对同步逻辑和发布文件的脚本（当前 21 个 .py/.sh 脚本）。它们是过程性工具，不是运行模组所需，使用 `CCNAMES_PROFILE` 选择本机版本目录。用途、生成物与运行方式见 [dev/README.md](dev/README.md)。由第三方程序生成的 .txt、.api 与 names.txt 不在仓库中。

## 协议文档

服务端到客户端的频道 ccnames:nearby、快照二进制格式、可选海龟状态段、客户端四档与遮挡/淡化规则、本地记忆格式及兼容性见 [docs/PROTOCOL.md](docs/PROTOCOL.md)。

## 发布流程

1. 更新 resources/META-INF/mods.toml 中的版本号，核对依赖范围、版本检查、README、使用指南与 CHANGELOG。
2. 准备目标 CC 版本矩阵，运行构建，确认每个版本的测试均通过。再执行 `python dev/release.py` 检查候选文件。
3. 只把新版本的一对文件从 dist/ 复制到根目录，追加 SHA256SUMS.txt，执行 `python dev/release.py --verify-archives`。不要覆盖旧版本；发布前另行完成[游戏内验收](docs/USAGE.md)。
4. 提交、打新版本标签并创建 Release，附上与根目录完全相同的 JAR 和源码 ZIP。保留历史标签与校验值。

## 许可证

MIT License，见 [LICENSE](LICENSE)。本项目为 AI 开发，详见 [NOTICE.md](NOTICE.md)。
