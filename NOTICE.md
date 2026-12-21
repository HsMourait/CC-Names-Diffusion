# 声明与来源（NOTICE）

## 项目

CC 编号牌（CC Names: Diffusion）是 CC:Tweaked 的附加模组。本分支适配 Minecraft 1.21.1 Fabric。仓库：https://github.com/xiaofuwill/CC-Names

## AI 开发声明

本分支的模组源码、资源、测试和文档由 AI 生成。仓库所有者提出需求、审核并决定发布。AI 生成内容可能存在错误或遗漏，编译与自动化测试通过不等于实际游戏、服务器或多人环境验证。

## 许可证

本仓库原创内容按 MIT License 发布，Copyright (c) 2026 CC Names contributors。LICENSE 保留原始许可证文本。

## 第三方组件

本模组编译和运行依赖以下第三方环境，不随本仓库分发其类文件或资源：

- Minecraft 1.21.1（Mojang Studios / Microsoft）
- Fabric Loader 0.16.14
- Fabric API 0.116.19+1.21.1
- CC:Tweaked 1.122.0
- Java 25 构建环境，Java 21 兼容运行时

上述名称和项目归其各自权利人所有。CC Names 与 Mojang、Microsoft、Fabric、CC:Tweaked 没有隶属、赞助或背书关系，也未获得其官方认可。

## 代码依赖说明

源码调用 CC:Tweaked 的 `shared` 内部实现类，用于读取有线调制解调器和电脑方块实体状态。这是当前分支限定 CC:T 1.122.0 的原因。
