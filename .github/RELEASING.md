# CC Names: Diffusion 发布操作

默认分支 `Description` 负责发布。七个 `mc/*` 分支收到推送时自动执行 Gradle `build selfTest`，成功后保存 JAR 七天。普通提交不会发布版本。

## 在 GitHub 上手动运行

1. 打开 [CCND GitHub Release](https://github.com/HsMourait/CC-Names-Diffusion/actions/workflows/release.yml)，点击 **Run workflow**。分支保持为 `Description`。
2. 输入模组版本号，如 `1.1.1`，不加 v。选择 `all` 或下表中的单个目标。
3. 选择默认的 `preview` 并运行。检查 `release-bundle` 后，如需正式发布新版本，使用相同版本号和目标重新运行，选择 `publish`。已发布的版本仅可预演。

## 通过 Git 提交预演（可选）

在本地 `Description` 工作树中确认当前分支为 `Description`，没有暂存的其他更改，然后执行以下命令。

```powershell
git pull --ff-only origin Description
git commit --allow-empty -m "ccnd preview 1.1.1 all"
git push origin Description
```

单独检查一个版本时，将 `all` 替换成下表中一项。也可以直接在 GitHub 网页上修改两份日志，用符合格式的提交标题提交至 Description，提交正文留空。只有推送中最后一次提交的完整消息会触发预演或发布。请在 [Actions](https://github.com/HsMourait/CC-Names-Diffusion/actions) 确认触发结果。

| Java | 可选目标 |
| --- | --- |
| 17 | `1.18.2-forge`、`1.19.2-forge`、`1.20.1-fabric` |
| 21 | `1.21.1-fabric`、`1.21.1-neoforge` |
| 25 | `26.1.2-fabric`、`26.1.2-neoforge` |

打开对应记录，下载 `release-bundle`。每个目标包含运行用 JAR、SHA256SUMS.txt 和中英文发布说明。预演允许检查已有版本，无需发布权限。

## 正式发布

1. 先推送目标移植分支。检查各自的 `gradle.properties`、模组元数据和 `CHANGELOG.md`。分支日志首个版本标题沿用 `## [1.1.2] - YYYY-MM-DD` 格式，保留上游同步链接。
2. 更新本分支的 `CHANGELOG_zh.md` 和 `CHANGELOG_en.md`，两份日志都需要有且仅有一个对应的 `## 1.1.2 · YYYY-MM-DD` 小节。版本号仅为示例，发布过程不会改写源码版本。
3. 先使用 `ccnd preview 1.1.2 all` 检查结果。确认后以 `ccnd publish 1.1.2 all` 为完整提交消息推送。单个目标示例为 `ccnd publish 1.1.2 1.21.1-fabric`。每次运行从远端重新读取目标分支并锁定本次构建的提交，预演后若有新提交，请重新预演。
4. 选中的所有目标通过自测和 JAR 校验后，工作流才会用 GitHub 自带的令牌创建草稿。每个版本单独发布，标签指向对应移植分支的构建提交，例如 `v1.1.2-mc1.21.1-fabric-cct1.122.0`。相同标签已存在会终止正式发布。

GitHub 逐条公开草稿，批量发布并非原子操作。若上传或公开途中失败，请在 [Releases](https://github.com/HsMourait/CC-Names-Diffusion/releases) 核对草稿、已发布版本与附件。保留已发布版本，处理未完成的草稿后仅对缺失的目标发出单版本请求。请等待上一项请求完成再提交下一项。
