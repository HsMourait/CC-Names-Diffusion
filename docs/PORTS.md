# 下载中心与移植协作

[返回下载中心](../README.md#全版本下载中心) · [更新任务](https://github.com/xiaofuwill/CC-Names/actions/workflows/catalog.yml) · [Diffusion 发布记录](https://github.com/HsMourait/CC-Names-Diffusion/releases)

## 需要手动做什么？

正常发布时不需要改表格。主仓库发布正式版时触发更新，并在北京时间 **02:23、08:23、14:23、20:23** 定时读取两个仓库；GitHub 可能延迟执行。若要立刻收录移植版，在上方“更新任务”选择 **Run workflow → main → Run workflow**。结果为 `No catalog changes.` 表示首页已是最新，不会产生空提交。

- 主仓库维护 1.20.1 Forge；[HsMourait](https://github.com/HsMourait) 独立维护移植版。链接指向发布者提供的 JAR，不搬运文件、不合并代码，也不改对方的分支、发布或设置。
- 移植仓库未启用 Issues 时，[移植反馈表单](https://github.com/xiaofuwill/CC-Names/issues/new?template=port.yml) 在主仓库代收，**不会自动转发**。维护者可在公开 Issue 中协调。对方开启 Issues 后，下次刷新会把首页的移植反馈链接指向对方仓库。
- “声明同步至”只摘录 Diffusion 发布说明中明确引用主线提交的同步版本。没有声明就显示“未注明”。不根据分支提交、发布日期或版本号推测工作进度。下载中心不是跨平台兼容性测试结果。

## 收录与保护规则

[生成器](../.github/scripts/catalog.py) 分页读取 GitHub Releases，忽略草稿和预发布。原版标签示例为 `v1.2.0`，移植版示例为 `v1.1.1-mc1.21.1-neoforge-cct1.122.0`。Forge、Fabric、NeoForge 的新游戏版本只要沿用格式即可自动加入。每个游戏版本和加载器组合选数字版本最高的正式包，同版时选 CC 版本较高者；其他构建在发布历史中保留。

仅接受 GitHub 对应仓库和标签下唯一已上传、大小非零的运行 JAR。任务只使用内置令牌，只有原版仓库会执行写入；不下载或执行移植代码。接口失败、既有平台缺失、版本回退、所选包有歧义或文档标记损坏时，不自动覆盖首页。请查看失败步骤，临时故障可重跑；撤回版本或变更命名规则时，应人工核对后调整生成器与测试。推送冲突不会强制覆盖，基于最新主分支重跑即可。

## 本地维护

从仓库根目录运行（Python 3.11+，读取线上版本需已登录的 GitHub CLI）：

```bash
python -m unittest discover -s .github/scripts
python .github/scripts/catalog.py --check
python .github/scripts/catalog.py
git diff -- README.md
```

测试不联网。`--check` 只检查；省略该选项才会写入首页中 `catalog:start` 到 `catalog:end` 之间的区块。说明文字和截图请在区块外编辑。一般的推送和 PR 仅运行只读测试，不自动发布下载或执行外部代码。
