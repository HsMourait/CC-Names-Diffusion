# 更新日志

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 的格式。

## [1.0.2] - 2026-12-22

### Added

- 移植到 Minecraft 1.21.1、Fabric Loader 0.16.14、Fabric API 0.116.19+1.21.1、CC:Tweaked 1.122.0 和 Java 21。
- 保留附近标签、准星详情、有线外设名称同步、电脑与海龟供电状态以及 F8 显示模式。
- 添加覆盖布局、电源状态、封包往返、旧快照兼容和边界条件的 `selfTest`。

### Changed

- 构建版本为 `1.0.2+1.21.1-fabric-1.122.0`，末尾版本号对应 CC:Tweaked。
- 使用 Fabric Payload API 注册并同步附近设备快照。
- 开发环境从 CC:Tweaked 提取 Cobalt 等嵌套运行库。

### Verification

- 已通过构建和自动化自测。客户端标签显示和多人联机仍待实测。
