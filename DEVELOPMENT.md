# 开发、构建与验证

## 目标环境

- Minecraft 26.1.2
- Fabric Loader 0.20.1
- Fabric API 0.155.5+26.1.2
- CC:Tweaked 1.120.0
- JDK 25

依赖版本在 `gradle.properties` 和 `src/main/resources/fabric.mod.json` 中声明。源码使用 CC:Tweaked 的内部实现类，本分支验证使用 CC:T 1.120.0。

## 构建

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

26.1.2 是非混淆 Minecraft 版本，Gradle 使用 Fabric Loom `1.20-SNAPSHOT`（本次解析为 1.20.2）的 `net.fabricmc.fabric-loom` 插件，不配置映射，也使用普通 `implementation` 依赖。Gradle Wrapper 为 9.9.4，构建和开发运行需要 JDK 25。CC:T 1.120.0 来自 Modrinth Maven `https://api.modrinth.com/maven`，坐标为 `maven.modrinth:gu7yAYhd:D9kw3xjO`。开发运行会从 CC:T JAR 提取其嵌套运行库，避免开发环境遗漏 Cobalt 等库。

产物路径为 `build/libs/ccnames-1.1.1+26.1.2-fabric-1.120.0.jar`。运行数据位于被 Git 忽略的 `run/` 目录。

## 自动化检查

`selfTest` 运行带断言的 Java 检查程序。测试在独立临时目录读写名称记忆。

- 显示与布局覆盖 F8 四档、可见优先、301 个距离样本、颜色透明度、重叠避让、视口与近平面裁剪，以及 2000 组随机相机变换。
- 电源和网络覆盖电脑与海龟状态、调制解调器六面、完整和旧格式快照、最大条数、非法方向与重复位置。
- 名称记忆覆盖原生提示、整块式多名称、60 tick 边界、歧义点击、延迟激活、持久化、清理和 4096 条上限。

## 1.1.1 验证记录

- 已在依赖缓存齐全的环境运行 `.\gradlew.bat --offline build selfTest`，并检查 JAR 内的版本、模组依赖、类文件和中英文语言资源。
- 在独立开发目录中用本机专用服务器和测试客户端联机。双方安装时验证海龟状态、外设快照及四档显示。服务端未安装编号牌时，客户端能加入并从连接提示记住箱子的名称，海龟不显示电源框。断开外设后会删除对应名称。测试用的按键和交互代码仅存在于临时副本。
- 还需人工检查移动海龟、密集设备、光影和多名玩家同时操作的场景。

启动游戏前，确认 `run/` 中的存档和端口设置。首次运行 `.\gradlew.bat runClient` 需要联网下载客户端库和游戏资源，缓存完整后可加 `--offline`。只执行 `build` 可能不会下载全部客户端资源。

## 网络与兼容性

Fabric 分支使用 `ServerPlayNetworking` 和 `ClientPlayNetworking` 注册 `ccnames:nearby`，26.1.2 使用 Fabric API 的 `clientboundPlay` Payload 注册表。快照保留没有海龟状态尾段的旧格式读取能力。由于 CC:T 1.120.0 的方块实体和有线调制解调器实现属于 `shared` 内部包，其他 CC:T 版本不在本分支的承诺范围内。

## 分支与工作树

仓库使用版本分支隔离 Minecraft 和加载器 API。当前工作树对应 `mc/26.1.2-fabric`。提交前确认：

```powershell
git branch --show-current
git status
git worktree list
```

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。
