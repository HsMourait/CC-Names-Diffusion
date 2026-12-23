<p align="center"><img src="logo.png" width="128" alt="CC Names: Diffusion"></p>

# CC Names: Diffusion

[简体中文](README.md) · **English**

See the IDs and power states of nearby CC:Tweaked computers and turtles, along with the names of wired peripherals, right in Minecraft. Aim at a device or its wired modem to see more details.

[Download](https://github.com/HsMourait/CC-Names-Diffusion/releases) · [Feature guide](Description_en.md) · [Changelog](CHANGELOG_en.md)

![Device labels and outlines in Minecraft](Sundries/Base%20Display%201.png)

## Download and installation

Choose the JAR for your Minecraft version and mod loader. Place it in your instance’s `mods` folder alongside CC:Tweaked. Fabric users also need Fabric API. See [Supported Versions](Description_en.md#supported-versions) for dependency versions and individual downloads.

| Minecraft | Mod loader | Java |
| --- | --- | --- |
| 1.18.2, 1.19.2 | Forge | 17 |
| 1.20.1 | Fabric | 17 |
| 1.21.1 | Fabric, NeoForge | 21 |
| 26.1.2 | Fabric, NeoForge | 25 |

For **Minecraft 1.20.1 Forge**, download the original [CC Names](https://github.com/xiaofuwill/CC-Names) mod from its maintainers.

## Display modes and multiplayer

Press **F8** to cycle through *Through Walls*, *Visible Only*, *Crosshair Only* and *Off*. By default, the mod labels loaded devices within 20 blocks of you. Labels and outlines behind walls fade with distance. Press **F1** to hide them along with the rest of the game interface.

| Feature | Singleplayer or installed on both sides | Multiplayer with the client mod only |
| --- | --- | --- |
| Computer and turtle IDs, computer power states | Visible | Visible |
| Wired peripheral names | Live names in gold | Previously learned names in orange, recorded when you connected the peripherals |
| Turtle power states | Synced live | Unknown, no power frame |

A green frame means the device is on. A gray frame means it is off. Servers sync device information based on distance, regardless of walls, land claims or player permissions.

[More screenshots and project notes (Chinese)](Sundries/) · [Source branches](https://github.com/HsMourait/CC-Names-Diffusion/branches) · [Release guide (Chinese)](.github/RELEASING.md)

## Credits and licensing

CC Names: Diffusion is a port of [CC Names](https://github.com/xiaofuwill/CC-Names), made with the original author’s permission.

* **MIT License** applies to the original CC Names material. Retain its copyright and permission notices when distributing copies or substantial portions.
* **The Unlicense** applies to HsMourait’s original contributions, including code, documentation and assets, to the extent HsMourait holds the rights.

See [LICENSE](LICENSE) for the full terms and the scope of each license.
