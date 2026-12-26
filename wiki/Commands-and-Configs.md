# Commands & Configs

All Osiris chat commands start with a dot (`.`).

## Common Commands

| Command | Description |
| --- | --- |
| `.help` | Lists all available commands. |
| `.list` *(or `.osiris`, `.l`, `.modules`)* | Lists all client modules. |
| `.toggle <module>` | Toggles a module on or off. |
| `.bind <module> <key>` | Binds a module to a keyboard key (or unbinds it). |
| `.config load <name>` | Loads a saved configuration file. |
| `.config save <name>` | Saves your current settings to a named configuration. |
| `.config list` | Lists saved configuration files. |
| `.config folder` | Opens the Osiris config folder on your computer. |
| `.clickgui` | Opens or configures ClickGUI settings (`open`, `save`, `scale`, `corner`). |
| `.friend add/remove/list/clear` | Manages your friend list. |
| `.target add/remove/list/clear` | Manages your target/enemy list. |
| `.<module>` | Views or edits any property on a specific module directly from chat. |

---

## File Locations

Osiris stores all of its data cleanly inside your Minecraft game directory:

- **Configs:** `./config/Osiris/<name>.json`
- **Friends & Enemies:** `./config/Osiris/friends.txt`, `./config/Osiris/enemies.txt`
- **HUD Layout:** `./config/Osiris/hud_layout.json`
- **Main Menu Style:** `./config/Osiris/menu.json`
- **Saved Accounts:** `./osiris.accounts.json`

---

## Troubleshooting

- **Game looks weird with OptiFine Fast Render:** `RenderFixes` stays enabled automatically behind the scenes and handles shader/framebuffer safety when Fast Render is on.
- **UI feels too big or small:** Open `HUD` → `Section: Layout` → adjust `UI Scale Mode` (`Auto` or `Manual`) and `Manual Scale`.
- **Fonts look different than expected:** Open `ClickGUI` → `Font` and switch between TTF fonts, crisp `MSDF` fonts, or vanilla `Minecraft`.
- **Hades sounds don't play:** Toggle `ClickGUI` → `UI Theme` to `Hades` and make sure `HUD` → `Toggle Alerts` / sound option is enabled.
