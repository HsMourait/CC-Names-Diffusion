# 开发、构建与验证

## 目标环境

- Minecraft 1.19.2
- Minecraft Forge 43.5.0
- CC:Tweaked 1.101.4
- JDK 17

依赖版本在 `gradle.properties` 和 `src/main/resources/META-INF/mods.toml` 中声明。源码使用 CC:Tweaked 的内部实现类，因此当前仅声明并验证 CC:Tweaked 1.101.4。

## 构建

在本工作树根目录运行：

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

Gradle Wrapper 会下载项目构建所需组件。CC:Tweaked 1.101.4 依赖来自 Modrinth Maven `https://api.modrinth.com/maven`，不需要把 JAR 复制到仓库。CC:Tweaked 官方 Maven 的 1.19.2 列表没有 1.101.4，因此本分支固定使用 Modrinth 上的对应构建。

产物路径为 `build/libs/cc-names-diffusion-1.1.1+1.19.2-1.101.4.jar`。版本号末尾注明适配的 CC:Tweaked 版本。可用 `runClient` 和 `runServer` 启动 Forge 开发环境。运行数据和配置位于被 Git 忽略的 `run/` 目录。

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

## 分支与工作树

本工作树对应 `mc/1.19.2-forge`。以下检查命令从 `Work-1.20.1-Forge` 工作树运行。

```powershell
git worktree list
git -C "..\Work-1.19.2-Forge" status
```

如果本地已有该分支且没有检出到其他工作树，可运行 `git worktree add "..\Work-1.19.2-Forge" mc/1.19.2-forge`。提交前确认 `git branch --show-current` 和 `git status`。

## 发布检查

1. 确认分支、游戏版本、Forge 与 CC:Tweaked 版本。
2. 更新 `gradle.properties` 中的 `mod_version` 和相关文档。构建时会将版本号写入 `mods.toml`。
3. 运行 `build` 与 `selfTest`，再按需要启动客户端和服务端。
4. 检查 `build/libs` 中产物的 `META-INF/mods.toml`、依赖范围和 JAR 内容。
5. 将对应 JAR 与源码发布到项目的发行页，并保留 MIT 许可证及版权声明。

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。移植来源和第三方依赖信息记载在 [README.md](README.md)。
