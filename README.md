# Nametags Enhancer

A standalone **Meteor Client** addon for **Minecraft 26.2 and 26.3** that enhances Meteor's built-in `Nametags` module with a Future-style player nametag layout, vanilla-matched 3D scaling, and optimized dropped item labels.

> **Version support:** This project is developed for **Minecraft 26.2/26.3** and the matching **Meteor Client 26.2/26.3**. The same source tree builds a separate jar for each supported version; other Minecraft versions are not supported.

## Requirements

- Minecraft **26.2** or **26.3**
- Meteor Client matching the Minecraft version (`26.2-SNAPSHOT` / `26.3-SNAPSHOT` artifacts used for building)
- Fabric Loader **0.19.5+** for 26.3, **0.20.1+** for 26.2
- Java **25** (required by Minecraft 26.x and the build toolchain)

## Installation

1. Install Fabric Loader and Meteor Client for your Minecraft version (26.2 or 26.3).
2. Build the matching jar (see [Building](#building)) or use a prebuilt jar:
   - Minecraft 26.3: `nametags-enhancer-1.0.0-fabric-26.3.jar`
   - Minecraft 26.2: `nametags-enhancer-1.0.0-fabric-26.2.jar`
3. Put the matching jar into your `mods` folder.
4. Enable Meteor's `Nametags` module and the addon's `Nametags Enhancer` module in the **Render** category.
5. Configure the settings from the `Nametags Enhancer` module screen.

## Features and Settings

All settings are in the `Nametags Enhancer` module screen:

| Setting | Default | Description |
| --- | --- | --- |
| `info-order` | `name, gamemode, ping, health, distance` | Order of player nametag info parts. Comma- or space-separated; valid keys: `name`, `gamemode`, `health`, `ping`, `distance`. Ping is displayed without brackets (`123ms`), distance with brackets (`[12.3m]`). |
| `item-scale` | `2.0` | Scale of the 6-slot armor/hand item row above player nametags. |
| `world-space-scale` | `true` | Matches vanilla nametag / TextDisplay 3D world-space size. Near tags grow as you approach, using the camera FOV and vanilla's `0.025` blocks-per-font-pixel text size. When disabled, Meteor's original distance scaling is used. |
| `far-lock-distance` | `50.0` | Beyond this distance world-space shrinking stops and the tag keeps a fixed screen size. The size never drops below the original Nametags minimum (`0.5x`) so distant tags stay readable. Visible when `world-space-scale` is on. |
| `main-hand-name` | `true` | Shows the main-hand item name centered above the player nametag. It is placed above the item/enchant display when those are enabled. |
| `main-hand-name-scale` | `0.5` | Text scale of the main-hand item name. |
| `durability-above` | `true` | Moves Meteor's original durability text above each item instead of overlapping the icon. Still respects Nametags' own `durability` setting. |
| `durability-scale` | `0.5` | Text scale of the durability percentage/number above items. |
| `dropped-item-optimization` | `true` | Optimizes dropped item labels: all white text (name and count), no background, and a fixed screen-space size independent of distance. |
| `dropped-item-size` | `1.0` | Fixed screen scale of dropped item labels. Visible when `dropped-item-optimization` is on. |

### Layout details

- Enchantments overlap the item icons: they start at the top-left of each icon (the old durability text position), are left aligned, and extend downward. If they would reach the nametag text below, the whole item block and everything above it shift upward.
- Player nametag segments are rendered in the configured `info-order`; missing keys are appended in default order instead of disappearing.
- The enhancer only changes Meteor's `Nametags` module—other Meteor modules that use `NametagUtils` keep their original scaling behavior.
- Old default values saved from earlier local builds are migrated once on activation, without overwriting values customized by the user.

## Building

The project uses Fabric Loom's non-obfuscated mode (Mojang names at runtime, no remap step), matching Meteor Client's own 26.x build. The default target is Minecraft 26.3.

For Minecraft 26.3:

```bash
./gradlew clean build
```

For Minecraft 26.2:

```bash
./gradlew clean build -Pminecraft_version=26.2 -Ploader_version=0.20.1
```

On Windows, use `gradlew.bat` in place of `./gradlew`.

Artifacts:

```text
build/libs/nametags-enhancer-1.0.0-fabric-26.3.jar
build/libs/nametags-enhancer-1.0.0-fabric-26.2.jar
```

The build downloads the selected Minecraft version, the matching Meteor Client snapshot (`26.3-SNAPSHOT` or `26.2-SNAPSHOT`) and Fabric Loader as compile-time dependencies. A Java 25 toolchain is required.

## Project Structure

```text
src/main/java/com/dalict/nametagsenhancer/
  NametagsEnhancerAddon.java          # Meteor addon entrypoint
  modules/NametagsEnhancer.java       # Module and settings
  mixin/NametagsMixin.java            # Mixins into Meteor Nametags
  render/EnhancedNametagRenderer.java # Future-style player/item renderer
  render/WorldSpaceNametagScale.java  # Vanilla world-space scale calculation
src/main/resources/
  fabric.mod.json
  nametags-enhancer.mixins.json
```

## License

[MIT](LICENSE)
