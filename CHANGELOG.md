# 更新日志

## [1.0.2+26.1.2-fabric]

### 新增

- 增加 Minecraft 26.1.2 Fabric 移植分支。
- 使用非混淆 Fabric Loom、Fabric Loader、Fabric API 和 Fabric Networking API。
- 适配 26.1.2 的 Payload、渲染状态、新 HUD 提取和按键映射 API。
- 保留电脑、海龟、有线外设标签和供电状态显示。

### 验证

- JDK 25 下通过 `compileJava` 与 `compileTestJava`。
- `selfTest` 通过投影、布局、电源、封包和边界检查。
- 完整 `build` 通过，已成功运行 `runServer` 并加载 CC:T 1.120.0。
