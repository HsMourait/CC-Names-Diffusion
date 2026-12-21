# 更新日志

## [Unreleased]

### Added

- 移植到 Minecraft 26.1.2、NeoForge 26.1.2.29-beta、CC:Tweaked 1.120.0 和 Java 25。
- 保留附近标签、准星详情、有线外设名称同步、电脑与海龟供电状态以及 F8 显示模式。
- 添加 NeoForge `CustomPacketPayload` 网络实现和 Gradle ModDev 构建环境。
- 保留布局、电源、封包往返、旧快照兼容和边界条件的 `selfTest`。

### Changed

- 当前开发版本标记为 `1.0.2+26.1.2-1.120.0`。
- 使用 CC:T 1.120.0 的 `AbstractComputerBlockEntity`、`CableBlockEntity`、`WiredModemFullBlockEntity` 和 `TurtleBlockEntity`。

### Verification

- `compileJava`、`selfTest` 和 `build` 已通过。
- 真实游戏客户端、服务器和多人联机行为仍需手动验收。
