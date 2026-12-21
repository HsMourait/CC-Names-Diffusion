# 更新日志

## [1.0.2+1.21.1-fabric]

### 新增

- 增加 Minecraft 1.21.1 Fabric 移植分支。
- 使用 Fabric Loader、Fabric API 和 Fabric Networking API 替换 Forge/NeoForge 入口与网络注册。
- 保留电脑、海龟、有线外设标签和供电状态显示。

### 验证

- JDK 25 下生成 Java 21 字节码并通过 `compileJava` 与 `compileTestJava`。
- `selfTest` 通过投影、布局、电源、封包和边界检查。
- 完整 `build` 与游戏内 `runClient`、`runServer` 验收在提交前执行。
