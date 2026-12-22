# 更新日志

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 的格式。

## [1.1.1] - 2026-12-22

### Added

- 同步 [CC Names 1.1.1](https://github.com/xiaofuwill/CC-Names/tree/09c353d68f079ad67254a42c3486030bd7994ccd)，新增设备轮廓、近裁剪和遮挡检测。
- 远程服只装客户端时，可从本人收到的 CC:T 连接提示记住有线外设名。金色为实时同步，橙色为历史记录，未知贴片目标显示灰色类型提示。

### Changed

- F8 改为穿墙、仅可见、仅准星、关闭四档。墙后标签、供电框与轮廓按距离淡化，直接可见的标签优先。
- 使用 Fabric 的画面提取接口绘制轮廓，并按当前图形后端的深度范围裁剪。
- 构建版本更新为 `1.1.1+26.1.2-fabric-1.120.0`，JAR 包含 MIT 许可证并保留旧快照读取能力。没有有效快照时，海龟只显示编号。
- 更新资源包格式以匹配 Minecraft 26.1.2。

### Verification

- 通过 `build` 和 `selfTest`，覆盖轮廓投影、距离淡化、快照与本地记忆边界。
- 在本机专用服务器上验证双端安装和仅客户端安装两种场景，详见 [DEVELOPMENT.md](DEVELOPMENT.md)。

## [1.0.2] - 2026-12-22

### Added

- 移植到 Minecraft 26.1.2、Fabric Loader 0.20.1、Fabric API 0.155.5+26.1.2、CC:Tweaked 1.120.0 和 Java 25。
- 保留附近标签、准星详情、有线外设名称同步、电脑与海龟供电状态以及 F8 显示模式。
- 添加覆盖布局、电源状态、封包往返、旧快照兼容和边界条件的 `selfTest`。

### Changed

- 构建版本为 `1.0.2+26.1.2-fabric-1.120.0`，末尾版本号对应 CC:Tweaked。
- 使用非混淆 Fabric Loom 构建，适配新版按键映射、相机渲染状态和 HUD 提取接口。
- 开发环境从 CC:Tweaked 提取 Cobalt 等嵌套运行库。

### Verification

- 已通过构建和自动化自测。客户端标签显示和多人联机仍待实测。
