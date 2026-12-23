# CC Names: Diffusion

Let your CC:Tweaked computers, turtles, and wired peripherals "speak up" around you—no need to open a terminal or trace cables repeatedly. See device IDs, peripheral names, and power states at a glance right in your field of view.

---

## Key Features

### Devices at a Glance

When you approach a computer or turtle, its ID appears right on screen. A **green frame** beside the ID means the device is on, and a **gray frame** means it's off. If a turtle has no frame, its power state is unknown.

Peripherals connected through wired modems get their own labels, too. **Gold** names are synced live, while **orange** names come from local history. If the name is unknown, you'll see a **gray** hint such as `chest_?` or “Linked”.

### Quick Toggle with F8

Press **F8** at any time to cycle through four modes and control screen clutter as needed.

* **Through Walls** is the default. Labels, power frames, and outlines for devices behind walls fade with distance.
* **Visible Only** shows devices with a clear line of sight to the camera.
* **Crosshair Only** shows details only for the device under your crosshair. Aim at a wired peripheral or its modem to see the full peripheral name, if known.
* **Off** hides all labels, power frames, and outlines for a clean view.

Press **F1** to hide labels, power frames, and outlines along with the game interface. Neither F1 nor F8 stops the client from remembering peripheral names.

### Lightweight, Unobtrusive & Ready for Client-Only Use

* **Nearby labels and outlines** appear only for loaded devices within **20 blocks** of you.
* **Labels adjust automatically** to avoid overlap. The device under your crosshair gets priority, followed by devices in plain sight and those closest to you. Even when there's no room for a label, the device outline stays visible.
* **Read-only by design**, the mod uses your position to find nearby devices without changing the world. Synced data never includes terminal text, container contents, inventories, player data, or commands.

### Singleplayer & Multiplayer Ready

In singleplayer worlds and on servers that also have CC Names: Diffusion installed, nearby wired peripheral names and turtle power states sync automatically.

If the server only has CC:Tweaked, **you can still use the mod on the client alone**. You'll see computer and turtle IDs and know whether each computer is on. Turtle power states are unavailable.

- **When you connect a wired peripheral**, the client matches your click on the modem with the CC:Tweaked connection message to remember the name. Without server sync, it can't fill in names for devices that are already connected. Avoid right-clicking again just to check a name, as this can disconnect a device in use.
- **Remembered names** are saved separately for each server address and dimension under `ccnames/memory-v1/` in your game directory. The mod never uploads them to the server. An old name may linger if the server changes worlds or you swap a device for another of the same type in the same spot.
- **If you install the mod on your server**, it syncs device information by distance, regardless of walls, land claims, or player permissions. Visible Only affects what the client displays.

---

## Supported Versions

The table lists the combinations tested for each port. Select a mod version to open its release page.

| Minecraft | Loader | Fabric API | CC:Tweaked | Java | Mod version |
| --- | --- | --- | --- | --- | --- |
| 1.18.2 | Forge 40.3.0 | — | 1.101.3 | 17 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.18.2-forge-cct1.101.3) |
| 1.19.2 | Forge 43.5.0 | — | 1.101.4 | 17 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.19.2-forge-cct1.101.4) |
| 1.20.1 | Fabric Loader 0.16.14 | 0.92.13+1.20.1 | 1.122.0 | 17 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.20.1-fabric-cct1.122.0) |
| 1.21.1 | Fabric Loader 0.16.14 | 0.116.19+1.21.1 | 1.122.0 | 21 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.21.1-fabric-cct1.122.0) |
| 1.21.1 | NeoForge 21.1.265 | — | 1.122.0 | 21 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc1.21.1-neoforge-cct1.122.0) |
| 26.1.2 | Fabric Loader 0.20.1 | 0.155.5+26.1.2 | 1.120.0 | 25 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc26.1.2-fabric-cct1.120.0) |
| 26.1.2 | NeoForge 26.1.2.29-beta | — | 1.120.0 | 25 | [1.1.1](https://github.com/HsMourait/CC-Names-Diffusion/releases/tag/v1.1.1-mc26.1.2-neoforge-cct1.120.0) |

The Forge and NeoForge builds require the exact CC:Tweaked version listed. Fabric builds also require Fabric API. The table shows the minimum versions of Fabric Loader, Fabric API, and CC:Tweaked that the mod declares.

For **Minecraft 1.20.1 Forge**, download the original [CC Names](https://github.com/xiaofuwill/CC-Names) mod.

---

## Credits & License

**CC Names: Diffusion** is a port of the original project **[CC Names](https://github.com/xiaofuwill/CC-Names)**.

The original author granted permission for the port. Material from CC Names retains its **MIT License** and copyright notice. **The Unlicense** applies to HsMourait’s original code, documentation and assets to the extent HsMourait holds the rights. See [LICENSE](https://github.com/HsMourait/CC-Names-Diffusion/blob/Description/LICENSE) for the full terms.
