# Better HUD – Unofficial Forge 1.20.1 Port

An unofficial port of the original [Better HUD](https://www.curseforge.com/minecraft/mc-mods/better-hud) mod to **Forge 1.20.1**.

The original mod adds a wide range of configurable HUD elements to Minecraft, each with its own toggle and, for most, adjustable position and appearance.

> **Port Notice**
> This version is maintained by the community and is **not** an official release by the original author. The port aims to preserve the core functionality and configuration logic of the original mod, though some features may behave slightly differently due to platform differences. If you encounter crashes or bugs, please report them on this port's issue tracker rather than to the original mod's official channels.

## Features

The port inherits most HUD widgets from the original mod, including:

### Equipment & Inventory
- **Armor Bars** – Shows name and durability of held tools and armor.
- **Hand Bar** – Displays main-hand and off-hand item status and durability.
- **Arrow Count** – Shows arrow count in hotbar and inventory while holding a bow.
- **Full Inventory Indicator** – Displays a text warning when your inventory is full.

### World & Position
- **Coordinates** – Displays X, Y, Z at the top of the screen.
- **Compass** – Shows current facing direction at the top of the screen.
- **Biome** – Displays the current biome name.
- **Light Level** – Shows the light level of the block the player is standing on.
- **Block Viewer** – Displays the name of the block you're looking at.
- **Distance** – Shows planar distance to the targeted block, up to 200 blocks.

### Combat & Survival
- **Food/Health Stats** – Numeric display of health, hunger, and saturation.
- **Mob Info** – Shows name, health, and other details of the mob you're looking at.
- **Potion Bar** – Displays active potion effect icons at screen center; icons fade as duration runs out.
- **Heal Indicator** – A green plus sign indicates whether natural health regeneration is active.
- **Food Indicator** – A flashing steak icon appears when hunger is near 0, flashing faster as hunger drops.

### Time & System
- **Clock** – Displays in-game time and date; a bed icon appears when you can sleep.
- **FPS Display** – Shows current framerate.
- **CPS Display** – Shows clicks per second.
- **System Clock** – Displays system time (disabled by default).

### Other Indicators & Effects
- **Experience Info** – Shows XP needed to level up and the current level cap.
- **Enchant Indicator** – An enchanted book icon indicates when enchanting is available.
- **Breed Indicator** – Shows remaining breedable time and required items for animals.
- **Horse Info** – Displays jump height and speed of the selected horse.
- **Item Pickup** – Shows name and icon of picked-up items with a running count.
- **Sign Reader** – Displays sign contents in the HUD when aiming at a sign within 200 blocks.
- **Blood Splatters** – Screen blood effect when hit, fading over time.
- **Water Drops** – Water droplet effect on screen when raining or underwater.

## New Feature: Automatic Yielding

When the [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) mod is detected, the mod automatically disables its own HUD features that duplicate Jade's, yielding to Jade: block names, target health bars (including overhead display), crosshair distance, and speed/jump height when aiming at horses.

You can disable the **"Prefer Jade for duplicate info"** option in the settings.

## Configuration

Press **U** (default) to open the HUD configuration screen, where you can toggle features, adjust positions, and customize styles. The keybind can be changed in Controls settings.


## Reporting Issues

Found a bug or have a feature request? Please open an issue on the [issue tracker](https://github.com/BarryAlen777/better-hud-Reborn/issues) with:
- A description of the problem
- Steps to reproduce
- Crash report / log (if applicable)
- Mod version and Forge version

## Notes

- This is an unofficial port and is not affiliated with the original author.
- Back up your saves before use.
- For bug reports or feature requests, please use this port's issue tracker.

## 🔗 相关链接
- Curseforge：https://www.curseforge.com/minecraft/mc-mods/better-hud-reborn
- MC百科：https://www.mcmod.cn/class/34194.html
