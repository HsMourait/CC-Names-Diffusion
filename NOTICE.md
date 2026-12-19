# 声明与来源（NOTICE）

## 项目
CC 编号牌（CC Names）— 适用于 Minecraft 1.20.1 Forge 的 CC:Tweaked 附加模组。仓库：https://github.com/xiaofuwill/CC-Names

## AI 开发声明
本项目的模组源码（src/ccnames）、资源（resources）、测试（tests）、构建脚本（build.py）、开发脚本（dev/ 中的 .py 与 .sh）以及仓库文档由 AI 生成。仓库所有者提出需求、审核、进行游戏内验证并决定发布。AI 生成内容可能存在错误或遗漏；编译与自动化测试通过不等于实际游戏、服务器或多人环境验证。

## 许可证
本仓库原创内容按 MIT License 发布，Copyright (c) 2026 CC Names contributors。LICENSE 保留原始许可证文本。

仓库根目录中的各版本 JAR 与源码 ZIP 的哈希见 SHA256SUMS.txt；归档过程中未修改这些二进制文件和 ZIP。

## 第三方组件
本模组编译和运行依赖以下第三方环境，不随本仓库分发其类文件或资源：

- Minecraft 1.20.1（Mojang Studios / Microsoft）
- Minecraft Forge 47.4.10
- CC:Tweaked 1.120.0、1.120.2
- Java 17 兼容运行时（构建使用 JDK 17 或更高版本）

上述名称和项目归其各自权利人所有。CC Names 与 Mojang、Microsoft、Forge、CC:Tweaked 没有隶属、赞助或背书关系，也未获得其官方认可。

## 开发参考文件
dev/ 中的脚本会在本地对已安装的 Minecraft、Forge、CC:Tweaked JAR 调用 javap 或读取映射信息，生成仅供开发时查阅的字节码反汇编、API 签名和名称映射（例如 dev/*.txt、dev/*.api、dev/names.txt）。这些生成物来源于第三方程序，不属于本项目 MIT 许可的覆盖范围，未包含在本仓库中，并由 .gitignore 排除。仓库只包含开发者自写的 dev 脚本与 dev/README.md。需要查阅时，请在拥有合法安装的环境里重新生成。

## 原始文件
- CC-Names-1.0.0-source.zip、CC-Names-1.0.1-source.zip、CC-Names-1.0.2-source.zip 以及三个对应 JAR 是原始发布文件，未作改动。
- 当前根目录 README.md、NOTICE.md、CHANGELOG.md、DEVELOPMENT.md、docs/PROTOCOL.md、dev/README.md 和 SHA256SUMS.txt 是为本仓库整理的说明与归档文件。1.0.0 与 1.0.1 的源码历史保存在标签 v1.0.0、v1.0.1 中。
- dev/ 下的脚本来自原 CC-Names/dev 目录，脚本中可能保留作者开发环境的本机路径（如 PCL 版本目录），在其他机器运行前需要按实际环境修改。
