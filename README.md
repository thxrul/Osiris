<p align="center">
  <img src="osiris_icon.svg" alt="Osiris Icon" width="128" height="128" />
</p>

<h1 align="center">Osiris V1.1</h1>

<p align="center">
  A clean, lightweight Minecraft 1.8.9 Forge client focused on responsive UI, smooth visuals, and customizable BedWars/PvP utility modules.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.8.9-4ADE80?style=flat-square" alt="Minecraft 1.8.9" />
  <img src="https://img.shields.io/badge/Forge-11.15.1.2318-E87454?style=flat-square" alt="Forge" />
  <img src="https://img.shields.io/badge/Version-V1.1-60A5FA?style=flat-square" alt="Version V1.1" />
  <img src="https://img.shields.io/badge/Java-8-FBBF24?style=flat-square" alt="Java 8" />
</p>

<p align="center">
  <a href="wiki/Home.md">Wiki</a> •
  <a href="#features">Features</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#installation">Installation</a> •
  <a href="#build-from-source">Build From Source</a> •
  <a href="#to-be-implemented">Roadmap</a>
</p>

---

## About Osiris

**Osiris** is a modern, streamlined Minecraft **1.8.9 Forge** client built to look sharp and run fast—even alongside **OptiFine 1.8.9 HD U M5**.

- **Centered, Minimal ClickGUI** (press **Right Shift** in-game) with instant search, concise hover tooltips on every module and option, **per-module `Toggle` / `Hold` bind modes**, and a live accent color picker (Preset, Custom HSV, or Rainbow).
- **Two Complete UI Themes** — switch live between **Osiris** and **Hades** (featuring dark obsidian panels, animated tab indicators, subtle sound effects, custom HUD visuals, and an animated cosmic main menu shader).
- **Vape & Rise GUIs (new in 1.1)** — the ClickGUI now offers **Osiris, Hades, Vape and Rise** themes. Vape and Rise are full 1:1 replicas with their own screens, fonts, icons and animations, and every module (including Misc) appears in all of them.
- **Render Style bar** — a global switch (`Follow GUI / Client / Vape / Rise / Custom`) plus a per-module `Visual Style` for the HUD-type render modules.
- **Click Recorder** — record 10 seconds of real clicking from the AutoClicker. `Recorded Clicks` mode splits it into 10 segments and shuffles them, with an `Amplify` option.
- **Smooth UI animations** — zero-allocation transitions for opening, closing and expanding every GUI element.
- **Animations module** — 1.7/Lunar block modes, old eating/bow/rod, swing speed, item scale and offsets.
- **Flexible Font System** — choose from 6 bundled TTF fonts, 6 crisp **MSDF** fonts, or the vanilla Minecraft font directly from the ClickGUI.
- **Interactive HUD Editor & Config Menu** — drag and resize HUD elements visually, click the pen icon to jump straight to that element's settings, and save/load configs with custom names and Minecraft block icons.
- **OptiFine-Friendly Rendering** — built-in rendering polish keeps the hotbar, overlays, and custom fonts clean with Fast Render enabled.

---

## Screenshots

| HUD Overview | Hades ClickGUI |
| --- | --- |
| ![HUD Overview](docs/screenshots/hud-overview.png) | ![Hades ClickGUI](docs/screenshots/clickgui-hades.png) |

| Accent Changer | Config Menu |
| --- | --- |
| ![Accent Changer](docs/screenshots/accent-changer.png) | ![Config Menu](docs/screenshots/config-menu.png) |

| HUD Editor | HitGlow & Live CPS |
| --- | --- |
| ![HUD Editor](docs/screenshots/hud-editor.png) | ![HitGlow & Live CPS](docs/screenshots/hitglow-cps.png) |

---

## Features

| Category | Highlights |
| --- | --- |
| **Combat (19)** | `AimAssist`, `AutoClicker`, `Click Assist`, `BlockHit`, `BackTrack`, `LagRange`, `Reach`, `SprintReset`, `WTap`, and more |
| **Movement (12)** | `Sprint`, `SafeWalk`, `Eagle`, `InvWalk`, `Jump45` (with HUD indicator), `KeepSprint`, `MoveFix`, `NoSlow`, `AntiVoid` |
| **Player (18)** | `AutoTool`, `AutoBedDef`, `BedNuker`, `ChestStealer`, `InvManager`, `Scaffold`, `Freecam`, `DelayRemover`, `FastPlace` |
| **Render (35)** | `PlayerESP` (2D/3D + pill health bar + tracers), `BedESP` (30-block tool-aware weak-side detector), `Keystrokes`, `PotionHUD`, `ArmorHUD`, `InventoryHUD`, `Crosshair`, `HitGlow`, `DashTrail`, `Saturation`, `HUD`, `Hotbar` |
| **Misc & Settings (10)** | `BedwarUtils`, `AutoWho`, `ClientSpoofer` (Vanilla/Lunar/Badlion), `DummyPlayer`, `NickHider`, `ClickGUI` |

For a complete guide to every feature, module, command, and setting, see the **[Osiris Wiki](wiki/Home.md)**.

---

## Release Notes

### V1.1

**New**
- Vape and Rise ClickGUI themes (selectable alongside Osiris and Hades), with imported fonts and icons.
- Global Render Style bar and per-module Visual Style (Client / Vape / Rise).
- AutoClicker Click Recorder, `Recorded Clicks` mode (10-segment shuffle) and `Amplify`.
- Smooth animations across all GUIs.
- Rewritten Animations module (1.7/Lunar/Vanilla block modes, Old Eating/Bow/Rod, No Equip Reset, Swing Speed, Item Scale, Offsets).
- Upgraded WaterBucket, AntiAFK, AutoTool, WTap, Sprint, Reach and Refill.
- Version now shows as Osiris 1.1 instead of "dev".

**Fixes**
- Sword blocking: removed the old animation mixins that altered block rendering.
- BedESP weak-side detection now works with mixed blocks (e.g. wood plus one obsidian side) and with multiple tools; best pickaxe level and best speed are tracked independently.
- BedESP block icons (obsidian, end stone, wood, glass and others) no longer show as missing textures.
- Vape/Rise GUIs: fixed squashed layout (scissor scaling), text snapping and truncation, and missing Misc modules.
- Removed Visual Style from modules that draw nothing (AntiObfuscate, AntiDebuff, etc.).

---

## To Be Implemented

- **Legit Mode** — no cheats; functions as a normal client similar to Lunar or Badlion.
- **Injection** — inject into a running Lunar, Forge, or Vanilla Minecraft instance.
- **Modern Sodium-Based Performance Improvements** — rendering and chunk-performance optimizations inspired by Sodium.

---

## Installation

1. Install **Minecraft Forge 1.8.9** (`11.15.1.2318`).
2. Download **`Osiris-V1.1.jar`** from the **Releases** page.
3. Place `Osiris-V1.1.jar` into your `.minecraft/mods/` folder.
4. Launch Minecraft with your Forge 1.8.9 profile. *(Optional: works with OptiFine 1.8.9 HD U M5.)*
5. Press **Right Shift** in a world to open the ClickGUI.

> **Tip:** To switch between the **Vanilla** and **Osiris** main menus, click the toggle pill in the **bottom-right corner** of the title screen.

---

## Build From Source

Building Osiris yourself only takes a few minutes.

### Prerequisites
- **Git**
- **JDK 8** (recommended: [Eclipse Temurin 8](https://adoptium.net/temurin/releases/?version=8))
- Internet connection on the first build (Gradle downloads Forge & Minecraft dependencies automatically)

### Step 1 — Clone the repository
```bash
git clone https://github.com/thxrul/Osiris.git
cd Osiris
```

### Step 2 — Set `JAVA_HOME_8_X64`
Gradle uses the `JAVA_HOME_8_X64` environment variable to locate Java 8.

- **Windows (PowerShell):**
  ```powershell
  $env:JAVA_HOME_8_X64 = "C:\Program Files\Eclipse Adoptium\jdk-8.0.x-hotspot"
  ```
- **Linux / macOS:**
  ```bash
  export JAVA_HOME_8_X64="/path/to/your/jdk8"
  ```

### Step 3 — Build the JAR
- **Windows:**
  ```powershell
  .\gradlew.bat build --console=plain
  ```
- **Linux / macOS:**
  ```bash
  ./gradlew build --console=plain
  ```

### Step 4 — Find your compiled mod
When the build finishes (`BUILD SUCCESSFUL`), your ready-to-use mod JAR is located at:
```text
build/libs/Osiris-V1.1.jar
```
Drop it into `.minecraft/mods/` and launch!

> **Troubleshooting:** If Gradle says it cannot find Java 8, double-check that `JAVA_HOME_8_X64` points directly to the JDK folder (the folder containing `bin/`), not to `bin/` itself.

---

## GitHub Releases

This repository includes a GitHub Actions workflow ([`.github/workflows/gradle.yml`](.github/workflows/gradle.yml)) that:
- Compiles and runs all unit tests on every push and pull request.
- Automatically creates a **GitHub Release** with `Osiris-V1.1.jar` attached whenever you push a version tag (e.g. `git tag V1.1 && git push origin V1.1`).

---

## Credits

See **[wiki/Credits.md](wiki/Credits.md)** for dependency and library attributions.

## License

Licensed under the terms in [LICENSE](LICENSE).
