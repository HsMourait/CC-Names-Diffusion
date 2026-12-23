# CC Names: Diffusion 发布操作

默认分支 `Description` 负责发布。七个 `mc/*` 分支收到推送时自动执行 Gradle `build selfTest`，成功后保存 JAR 七天。普通提交不会发布版本。

## 在 GitHub 上手动运行

1. 打开 [CCND GitHub Release](https://github.com/HsMourait/CC-Names-Diffusion/actions/workflows/release.yml)，点击 **Run workflow**。分支保持为 `Description`。
2. 输入模组版本号，如 `1.1.1`，不加 v。选择 `all` 或下表中的单个目标。
3. 选择默认的 `preview` 并运行。检查 `release-bundle` 后，如需正式发布新版本，使用相同版本号和目标重新运行，选择 `publish`。已发布的版本仅可预演。

## Modrinth 与 CurseForge

| 平台 | 项目 ID | [仓库 Actions Secrets](https://github.com/HsMourait/CC-Names-Diffusion/settings/secrets/actions) | 令牌来源 |
| --- | --- | --- | --- |
| Modrinth | [`J2Jr2Xmb`](https://modrinth.com/mod/cc-names-diffusion) | `MODRINTH_TOKEN` | [个人访问令牌](https://modrinth.com/settings/account)，允许读取项目、读取版本及创建版本（`PROJECT_READ`、`VERSION_READ`、`VERSION_CREATE`） |
| CurseForge | `1897085` | `CURSEFORGE_TOKEN` | [作者后台](https://authors.curseforge.com/) 的 [Upload API](https://support.curseforge.com/support/solutions/articles/9000197321-curseforge-upload-api) 令牌 |

在 **New repository secret** 中分别保存令牌。只发布到一站时，仅需该站的令牌。请勿把令牌写入仓库、运行参数或提交消息。

### 补发 GitHub 已有版本

打开 [CCND Modrinth & CurseForge](https://github.com/HsMourait/CC-Names-Diffusion/actions/workflows/platforms.yml)，点击 **Run workflow**，保持分支为 `Description`。例如将 `1.1.1` 的七个目标发往两站，填写 `version` 为 `1.1.1`，选择 `target` 为 `all`、`platform` 为 `both`。也可以仅选一个目标或一个平台。

1. `preview` 只下载 GitHub 正式版附件，核验 SHA-256 和 JAR 内容，生成可下载的 `platform-preview`。预演不需要平台令牌。
2. `check` 额外读取 Modrinth 项目、已有版本和依赖，核对 CurseForge 支持的游戏版本与加载器名称。此操作不会上传文件，也无法确认实际写入权限或 CurseForge 项目审核状态。
3. `publish` 重新执行检查。所选平台的检查全部通过后，逐个上传 GitHub 原始 JAR。运行摘要会记录平台返回的 ID，公开时间取决于平台审核。

Modrinth 的副标题与 CurseForge 的显示名称共用 JAR 内的版本号，格式为 `CC Names: Diffusion 版本号 [加载器]`。首次发布的 `1.1.1` 分别使用「Initial release on Modrinth.」和「Initial release on CurseForge.」，后续版本使用「Updated to version 版本号.」，下方均附 GitHub 英文更新日志链接。仅补发 `1.1.1` 时可选 `modrinth` 和 `remaining-six` 跳过已手动上传的 1.18.2 Forge。

Forge 和 NeoForge 要求指定版本的 CC:Tweaked，Modrinth 会绑定具体依赖版本。Fabric 需要 CC:Tweaked 和 Fabric API。CurseForge 使用项目级依赖，具体版本要求见[支持版本](../Description_zh.md#支持版本)。

### 随新版本同步发布

在 **CCND GitHub Release** 的 `platform` 中选择 `modrinth`、`curseforge` 或 `both`。默认的 `github` 和原有的提交消息命令仅操作 GitHub。同步预演使用当次构建产物。正式发布在 GitHub Release 成功后下载并核验已发布的附件，再提交到所选平台。

平台上传失败不会撤回 GitHub Release 或已经提交的文件。请先核对运行摘要和平台后台，尤其注意审核中的文件。Modrinth 跳过内容相同的文件，同版本号内容不同时停止。CurseForge 上传接口不能列出已有文件，遇到超时或部分失败时，请仅补发确认缺失的平台和目标，避免整批重跑。

修改平台工作流、脚本或测试时，推送至 `Description` 会自动用 `1.1.1` 的七个历史附件执行预演，仅读取 GitHub。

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
