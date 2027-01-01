# Modules Reference

Osiris V1.1 includes **94 modules** organized across the ClickGUI tabs.

---

## Combat (19)

| Module | Description |
| --- | --- |
| **AimAssist** | Gently steers your aim toward nearby targets while attacking. |
| **AntiBot** | Filters fake NPCs and anti-cheat bots out of targeting. |
| **AntiKnockback** | Reduces or cancels knockback received from hits. |
| **AutoClicker** | Automatically repeats attack clicks while holding the mouse button. |
| **BackTrack** | Briefly delays target position packets to widen hit windows. |
| **BlockHit** | Times sword blocks around your attacks to reduce damage. |
| **Click Assist** | Adds configurable extra left and right clicks while clicking manually (separate LMB/RMB options including block-only and chance). |
| **Displace** | Applies timed yaw offsets and blink steps during combat. |
| **FakeLag** | Queues outgoing packets briefly to simulate network latency. |
| **HitFlick** | Briefly flicks your camera on hit and then restores your aim. |
| **HitSelect** | Times attacks around knockback, crits, or W-taps. |
| **JumpReset** | Jumps automatically on hit to reduce incoming knockback. |
| **KnockbackDelay** | Delays incoming knockback packets until configured timings. |
| **LagRange** | Delays packets dynamically when enemies are within combat range. |
| **Reach** | Extends your maximum attack reach distance. |
| **Reduce** | Reduces incoming knockback by a configurable factor when hitting. |
| **ServerLag** | Delays incoming server packets by a set amount of milliseconds. |
| **SprintReset** | Resets sprinting between hits using packet, legit, or silent modes. |
| **WTap** | Briefly releases forward movement after hits to reset sprint. |

---

## Movement (12)

| Module | Description |
| --- | --- |
| **AntiAFK** | Performs small movements so you are not kicked for idling. |
| **AntiVoid** | Pulls you back safely when falling toward the void. |
| **Eagle** | Automatically sneaks near block edges while bridging. |
| **Freeze** | Temporarily holds your player movement and position packets. |
| **InvWalk** | Lets you walk and turn while inventories or GUIs are open. |
| **Jump45** | Angles diagonal jumps at 45 degrees with a configurable `[jump45]` HUD indicator. |
| **KeepSprint** | Prevents attacks from canceling your sprint or slowing you down. |
| **MoveFix** | Corrects movement keys to match silent server rotations. |
| **NoJumpDelay** | Removes the pause between consecutive jumps while holding space. |
| **NoSlow** | Reduces or removes movement slowdown when blocking, eating, or shooting. |
| **SafeWalk** | Stops you from walking off block edges without sneaking. |
| **Sprint** | Keeps sprint enabled automatically while moving forward. |

---

## Player (18)

| Module | Description |
| --- | --- |
| **AntiFireball** | Turns and swings automatically to deflect incoming fireballs. |
| **AutoBedDef** | Places protective blocks automatically to defend your bed. |
| **AutoBlockIn** | Surrounds you in blocks quickly for protection. |
| **AutoHeal** | Automatically uses healing items when your health drops low. |
| **AutoSwap** | Switches hotbar slots based on item type rules. |
| **AutoTool** | Selects the fastest tool in your hotbar when mining blocks. |
| **BedNuker** | Finds and mines enemy beds and their covering blocks. |
| **ChestStealer** | Loots useful items from open chests and closes them automatically. |
| **DelayRemover** | Removes both left-click hit delay and right-click use delay. |
| **FastPlace** | Reduces the right-click delay for faster block placement. |
| **Freecam** | Detaches your camera to spectate freely without moving your player, with optional nearby-player auto-toggle (`15` blocks). |
| **Gapple** | Eats golden apples automatically when your health falls below a threshold. |
| **InvManager** | Sorts your hotbar, equips armor, and drops useless items. |
| **InventoryClicker** | Repeats clicks inside open inventory screens. |
| **NoRotate** | Ignores forced camera snapbacks from server rotation packets. |
| **Refill** | Moves healing soups or potions from your inventory into your hotbar. |
| **Scaffold** | Places blocks under your feet automatically while moving or towering. |
| **WaterBucket** | Places and picks up water automatically to survive long falls. |

---

## Render (35)

| Module | Description |
| --- | --- |
| **Ambience** | Customizes client-side time, weather, and snow particle colors. |
| **Animations** | Customizes sword blocking, swing speed, and item transforms. |
| **AntiDebuff** | Hides blindness and nausea screen effects. |
| **AntiObfuscate** | Reveals obfuscated scrambled chat and display text. |
| **ArmorHUD** | Displays equipped armor slots and durability (Horizontal/Vertical, low-durability warning glow). |
| **BedESP** | Highlights beds within 30 blocks, renders defense block icons, and highlights the weakest/exposed side using block count, hardness, and your inventory tools. |
| **BlockOverlay** | Customizes the outline and fill of the block you are looking at. |
| **BreakProgress** | Shows the mining progress of the block currently being broken. |
| **Chams** | Draws entity models cleanly through walls. |
| **Crosshair** | Replaces the vanilla crosshair with a minimal themed dynamic crosshair that tints red on entity targets. |
| **DamageTags** | Shows floating damage and heal numbers above hit players and mobs (with player/mob toggles). |
| **DamageTint** | Adds a red vignette flash around the screen when taking damage. |
| **DashTrail** | Leaves a glowing themed trail of dash bloom particles behind you while moving. |
| **FPSCounter** | Displays your current frame rate in a scaled overlay. |
| **FreeLook** | Lets you orbit your camera without changing your server rotation. |
| **FullBright** | Lights up dark areas using gamma boost or night vision. |
| **HUD** | Renders the active module list and controls global UI scale, font, and color settings. |
| **HitGlow** | Displays a themed additive glow burst when hitting entities. |
| **HitParticleEffects** | Spawns extra visual particles when your attacks connect. |
| **Hotbar** | Replaces the hotbar and XP bar with a sleek overlay (floating 9-slot style in Hades mode). |
| **Indicators** | Points toward incoming fireballs, pearls, arrows, eggs, and snowballs (Static or distance-based Dynamic colors). |
| **InventoryHUD** | Displays your 9×3 main inventory grid in a sleek glass card. |
| **ItemESP** | Highlights dropped items with automatic texture colors, labels, and per-item color customization. |
| **ItemPhysics** | Lays dropped items flat and tumbles them realistically. |
| **Keystrokes** | Displays configurable `W`/`A`/`S`/`D`/`Space`/`LMB`/`RMB` keys; `LMB`/`RMB` show registered in-game CPS (including AutoClicker) while clicking. |
| **NameTags** | Shows scaled player nametags with health, armor, and distance. |
| **NoCameraClip** | Stops the third-person camera from clipping into solid blocks. |
| **NoHurtCam** | Reduces or removes camera shake when taking damage. |
| **Notifications** | Shows animated popup alerts when modules toggle or trigger. |
| **PlayerESP** | Highlights players in 3D or 2D with tracers, tracer arrows, armor bar, and an Osiris dark-pill health bar with accent outline (`Dynamic` or `Static` inside color). `Team` uses each player's actual scoreboard/nameplate team color; `Teams` uses Blue for teammates and Red for enemies. |
| **PotionHUD** | Displays active potion effects in sleek Osiris or Hades cards. |
| **Radar** | Displays nearby players relative to you on a compact minimap. |
| **RenderFixes** | Always-on OptiFine-safe rendering polish for chat, scoreboard, and hotbar. *(Hidden from ClickGUI.)* |
| **Saturation** | Displays AppleSkin-style saturation overlay on top of the hunger bar. |
| **Trajectories** | Draws predicted landing arcs for bows, pearls, and projectiles. |

---

## Misc (Minemen / BedWars / Settings — 10)

| Module | Category | Description |
| --- | --- | --- |
| **AutoWho** | Minemen | Runs `/who` automatically when entering a new match. |
| **BedwarUtils** | BedWars | Tracks upgrades, items, invisibles, and bed threats in BedWars. |
| **AutoAuth** | Settings | Automatically sends login commands on supported servers. |
| **AutoHypixel** | Settings | Automates Hypixel-specific policies and helpers. |
| **ClickGUI** | Settings | Opens the ClickGUI browser; hosts `UI Theme`, `Font`, `Color`, `Accent Mode`, `Shadow`, and `Glass`. |
| **ClientSpoofer** | Settings | Spoofs your client brand as `Vanilla`, `Lunar`, or `Badlion`. |
| **DummyPlayer** | Settings | Spawns a client-side dummy player for testing modules. |
| **FlagDetector** | Settings | Reports server setback and movement correction flags in chat. |
| **NickHider** | Settings | Replaces player names with custom text in displayed elements. |
| **Spammer** | Settings | Sends repeated chat messages at a configurable interval. |
