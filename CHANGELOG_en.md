# CC Names: Diffusion · Changelog

The following updates apply to the seven ported versions listed in the table. Changes specific to a version are listed separately.

| Minecraft | Loader |
| --- | --- |
| 1.18.2, 1.19.2 | Forge |
| 1.20.1 | Fabric |
| 1.21.1, 26.1.2 | Fabric, NeoForge |

Download links and installation requirements can be found in [Supported Versions](Description_zh.md#支持版本). The Minecraft 1.20.1 Forge version is maintained by the original project; see the [original project changelog](https://github.com/xiaofuwill/CC-Names/blob/main/CHANGELOG.md).

---

## 1.1.1 · 2026-12-22

### Display Modes and Device Outlines

* **F8** now cycles through four modes in order: “Through-Wall,” “Visible Only,” “Crosshair Only,” and “Off.”
* **Through-Wall** mode is enabled by default. Devices occluded by blocks are still displayed; their labels, power boxes, and outlines gradually fade as distance increases. When switched to **Visible Only** mode, markers for occluded devices are hidden.
* Added **device outlines**. When labels overlap, details for the device under the crosshair are shown first, followed by information for devices in line of sight and those closer to the player. When there is insufficient space to display labels, device outlines are still retained.

### Peripheral Names and Power Status in Multiplayer

* When **CC Names: Diffusion** is installed only on the client, after a player connects a wired peripheral, the client can remember the peripheral name based on CC:Tweaked's connection hints. Historical names are saved separately by server and dimension and remain viewable after reconnecting.
* **Gold** indicates real-time synchronized names; **orange** indicates historical names. When the name is unknown, gray hints such as `chest_?` or “Connected” are displayed.
* Names of connected peripherals cannot be automatically completed from local records. Right-clicking the wired modem again may disconnect the existing connection.
* Real-time synchronization of peripheral names and turtle power status requires **CC Names: Diffusion** to be installed on both the client and server. No power box next to the turtle ID indicates unknown status; a gray box indicates powered off.

### Multiplayer Improvements for Specific Versions

* **1.18.2 and 1.19.2 Forge** support installing CC Names: Diffusion only on the client and connecting to servers with only CC:Tweaked installed.
* For **1.19.2 Forge**, when directly connecting to servers through the launcher, peripheral name records for different servers are also saved separately.
* **1.20.1 Fabric** fixed an issue where synchronizing nearby device information could cause the connection to drop.

---

## 1.0.2 · 2026-12-22

### Initial Release

* All seven ported versions support displaying the IDs and power on/off status of nearby computers and turtles, as well as the names of wired peripherals. Aim the crosshair at a peripheral to view its full name.
* Press **F8** to cycle through three modes: “Nearby,” “Crosshair Only,” and “Off.”