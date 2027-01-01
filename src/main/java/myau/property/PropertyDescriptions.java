package myau.property;

import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ItemSelectorProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.property.properties.TextProperty;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Provides concise, human-readable hover descriptions for module properties.
 *
 * <p>Lookup priority: explicit {@link Property#getDescription()}, module-specific
 * description, shared generic property description, then a clean type-aware fallback.
 * Fully headless-safe (no Minecraft or OpenGL dependencies).</p>
 */
public final class PropertyDescriptions {

    private static final Map<String, String> SPECIFIC = new HashMap<String, String>();
    private static final Map<String, String> GENERIC = new HashMap<String, String>();

    static {
        // HUD
        put("hud", "section", "Switches which group of HUD settings is shown below.");
        put("hud", "ui scale mode", "Switches between automatic display-based scaling and a manual UI scale.");
        put("hud", "manual scale", "Sets the custom UI scale multiplier applied to HUD and ClickGUI.");
        put("hud", "horizontal position", "Anchors the ArrayList to the left or right edge of the screen.");
        put("hud", "vertical position", "Anchors the ArrayList to the top or bottom edge of the screen.");
        put("hud", "offset x", "Sets the horizontal margin between the ArrayList and the screen edge.");
        put("hud", "offset y", "Sets the vertical margin between the ArrayList and the screen edge.");
        put("hud", "font", "Selects the font family used to render HUD elements.");
        put("hud", "background opacity", "Adjusts the transparency of the ArrayList row backgrounds.");
        put("hud", "sidebar", "Controls which side of each ArrayList row shows the accent bar.");
        put("hud", "rounded", "Rounds the outer corners of the ArrayList background.");
        put("hud", "text shadow", "Draws a subtle drop shadow behind HUD text for readability.");
        put("hud", "suffixes", "Displays module mode suffixes next to names in the ArrayList.");
        put("hud", "lowercase", "Renders ArrayList module names in lowercase characters.");
        put("hud", "color mode", "Chooses how HUD accent colors are generated or animated.");
        put("hud", "primary color", "Sets the main custom HUD accent color.");
        put("hud", "secondary color", "Sets the second color used in HUD gradient mode.");
        put("hud", "color speed", "Controls how quickly animated HUD colors cycle.");
        put("hud", "saturation", "Adjusts color saturation for rainbow, chroma, and Astolfo palettes.");
        put("hud", "brightness", "Adjusts color brightness for rainbow, chroma, and Astolfo palettes.");
        put("hud", "hide render", "Hides render-category modules from the ArrayList.");
        put("hud", "hide player", "Hides player-category modules from the ArrayList.");
        put("hud", "hide misc", "Hides misc-category modules from the ArrayList.");
        put("hud", "client info", "Shows client name and version information in the screen corner.");
        put("hud", "chat outline", "Highlights the chat input box with an accent border.");
        put("hud", "blink timer", "Displays a progress indicator while Blink holds packets.");
        put("hud", "toggle sounds", "Plays a click sound when modules are toggled.");
        put("hud", "toggle alerts", "Prints a chat notification whenever a module is toggled.");

        // ClickGUI
        put("clickgui", "ui theme", "Switches the ClickGUI visual style between Osiris, Hades, Vape, and Rise.");
        put("clickgui", "font", "Selects any bundled TTF font, MSDF font, or the vanilla Minecraft font.");
        put("clickgui", "color", "Selects a preset accent color for the ClickGUI.");
        GENERIC.put("visual style", "Sets this render module's style (Follow GUI, Osiris, Hades, Vape, or Rise).");
        put("autoclicker", "open recorder", "Opens the 10-second click recorder window with a live CPS counter.");
        put("autoclicker", "amplify", "Multiplies your recorded click speed/count by this factor.");
        put("autoclicker", "mode", "Switches between Normal CPS randomization and shuffled Recorded Clicks.");

        // Crosshair
        put("crosshair", "length", "Adjusts the length of each crosshair arm.");
        put("crosshair", "gap", "Sets the base spacing around the center of the crosshair.");
        put("crosshair", "thickness", "Adjusts the line thickness of the crosshair arms.");
        put("crosshair", "dot", "Draws a center dot inside the crosshair.");
        put("crosshair", "dynamic", "Expands the crosshair gap while moving, jumping, or swinging.");
        put("crosshair", "target color", "Turns the crosshair red while aiming at a living entity.");

        // ArmorHUD
        put("armorhud", "layout", "Arranges equipped armor slots horizontally or vertically.");
        put("armorhud", "warning glow", "Highlights armor slots in red when durability falls below 25%.");

        // HitGlow & DashTrail
        put("hitglow", "size", "Controls the maximum radius of the hit glow burst.");
        put("hitglow", "duration", "Sets how long each hit glow burst stays visible.");
        put("hitglow", "theme color", "Tints hit glow bursts with your active accent gradient.");
        put("dashtrail", "duration", "Sets how long dash trail particles remain visible.");
        put("dashtrail", "size", "Adjusts the size of dash trail bloom particles.");
        put("dashtrail", "theme color", "Tints dash trail particles with your active accent gradient.");
        put("clickgui", "accent mode", "Switches between preset, custom HSV, and animated rainbow accents.");
        put("clickgui", "custom accent", "Sets the custom RGB accent color when Accent Mode is Custom.");
        put("clickgui", "save gui state", "Remembers the ClickGUI window position and state across opens.");
        put("clickgui", "shadow", "Draws a soft drop shadow beneath the ClickGUI window.");
        put("clickgui", "glass", "Enables translucent background blur behind the ClickGUI window.");
        put("clickgui", "window width", "Configures the saved ClickGUI window width.");
        put("clickgui", "window height", "Configures the saved ClickGUI window height.");
        put("clickgui", "corner radius", "Sets the corner rounding radius for ClickGUI panels.");

        // Click Assist
        put("click assist", "left click", "Adds extra left clicks while you click manually.");
        put("click assist", "left chance", "Sets the percentage chance to trigger an extra left click.");
        put("click assist", "weapon only", "Restricts extra left clicks to when holding a weapon.");
        put("click assist", "only while targeting", "Only triggers extra left clicks while aiming at an entity.");
        put("click assist", "above 5 cps left", "Requires at least 5 manual CPS before assisting left clicks.");
        put("click assist", "right click", "Adds extra right clicks while you click manually.");
        put("click assist", "right chance", "Sets the percentage chance to trigger an extra right click.");
        put("click assist", "blocks only", "Restricts extra right clicks to when holding a placeable block.");
        put("click assist", "above 5 cps right", "Requires at least 5 manual CPS before assisting right clicks.");
        put("click assist", "disable in creative", "Suspends extra clicks while you are in Creative mode.");
        put("click assist", "chance", "Sets the percentage chance to trigger an extra click.");

        // Jump45
        put("jump45", "indicator", "Shows an on-screen pill while Jump45 is enabled.");
        put("jump45", "indicator text", "Customizes the label displayed in the Jump45 indicator.");
        put("jump45", "y offset", "Sets how far above the bottom of the screen the indicator sits.");
        put("jump45", "color mode", "Uses either the active HUD color or a custom indicator color.");
        put("jump45", "color", "Sets the custom text color for the Jump45 indicator.");
        put("jump45", "text shadow", "Draws a drop shadow behind the Jump45 indicator text.");

        // Freecam
        put("freecam", "speed", "Adjusts the movement speed of the detached Freecam camera.");
        put("freecam", "auto toggle", "Automatically disables Freecam when another player gets within 15 blocks.");

        // DelayRemover
        put("delayremover", "left click", "Removes the vanilla cooldown delay after missed left clicks.");
        put("delayremover", "right click", "Removes the vanilla delay between right-click uses and placements.");

        // BedESP
        put("bedesp", "mode", "Selects whether beds are drawn as boxes, outlines, or 3D highlights.");
        put("bedesp", "color", "Chooses the bed highlight color source.");
        put("bedesp", "custom color", "Sets the custom RGB color used for bed highlights.");
        put("bedesp", "opacity", "Controls the fill transparency of rendered bed highlights.");
        put("bedesp", "outline", "Draws crisp wireframe edges around detected beds.");
        put("bedesp", "defense blocks", "Analyzes surrounding bed defense layers and shows a floating summary.");
        put("bedesp", "highlight weak side", "Highlights exposed bed faces in red and weaker sides in amber.");

        // DummyPlayer
        put("dummyplayer", "distance", "Sets how many blocks ahead of you the dummy spawns.");
        put("dummyplayer", "copy armor", "Copies your current armor and held item onto the dummy.");
        put("dummyplayer", "damageable", "Lets hits trigger hurt animations, sound, and health loss on the dummy.");
        put("dummyplayer", "name", "Sets the display name shown above the dummy player (up to 16 chars).");

        // ClientSpoofer
        put("clientspoofer", "mode", "Selects which client brand name is sent to the server.");
        put("clientspoofer", "custom brand", "Sets a custom client brand string when supported.");

        // ItemESP
        put("itemesp", "opacity", "Controls the fill transparency of item highlight boxes.");
        put("itemesp", "outline", "Draws an outline around highlighted dropped items.");
        put("itemesp", "item count", "Displays the stack size next to highlighted ground items.");
        put("itemesp", "auto scale", "Scales item labels smoothly based on distance from the camera.");
        put("itemesp", "all items", "Highlights every dropped item instead of only selected entries.");
        put("itemesp", "color mode", "Chooses between item-matched colors and the client accent color.");
        put("itemesp", "items", "Selects which specific items to highlight and customize their colors.");

        // PlayerESP
        put("playeresp", "mode", "Selects the ESP style used to highlight players.");
        put("playeresp", "2d style", "Switches between full box and corner-bracket 2D outlines.");
        put("playeresp", "health bar", "Shows a vertical health bar alongside highlighted players.");
        put("playeresp", "health bar color", "Dynamic shifts from green to red with health; Static uses your chosen color.");
        put("playeresp", "health bar static color", "Sets the inside fill color when Health Bar Color is set to Static.");
        put("playeresp", "armor bar", "Shows an armor durability bar alongside highlighted players.");
        put("playeresp", "tracers", "Draws lines from your crosshair toward highlighted players.");
        put("playeresp", "tracer arrows", "Shows directional arrows around the crosshair for off-screen players.");
        put("playeresp", "tracer opacity", "Adjusts the transparency of tracer lines and arrows.");
        put("playeresp", "color mode", "Team: uses each player's actual scoreboard/nameplate team color. Teams: uses Blue for teammates and Red for enemies. HUD: uses the active HUD color. Custom: uses your picked color.");
        put("playeresp", "color", "Sets the custom color for PlayerESP highlights.");
        put("playeresp", "max distance", "Hides PlayerESP rendering for players beyond this distance.");
        put("playeresp", "players", "Includes neutral players in PlayerESP rendering.");
        put("playeresp", "friends", "Includes players on your friends list in PlayerESP.");
        put("playeresp", "enemies", "Includes players on your enemies list in PlayerESP.");
        put("playeresp", "self", "Highlights your own player model while in third person.");
        put("playeresp", "bots", "Includes detected anti-cheat bots in PlayerESP rendering.");

        // Indicators
        put("indicators", "scale", "Adjusts the size of off-screen projectile indicator arrows.");
        put("indicators", "offset", "Sets the distance of projectile indicators from the crosshair.");
        put("indicators", "color mode", "Chooses how projectile indicator colors are assigned.");
        put("indicators", "color", "Sets the custom color for projectile indicators.");
        put("indicators", "direction check", "Only alerts for projectiles heading toward your position.");
        put("indicators", "fireballs", "Tracks incoming fireballs with directional indicators.");
        put("indicators", "pearls", "Tracks incoming ender pearls with directional indicators.");
        put("indicators", "arrows", "Tracks incoming arrows with directional indicators.");
        put("indicators", "eggs", "Tracks incoming thrown eggs with directional indicators.");
        put("indicators", "snowballs", "Tracks incoming snowballs with directional indicators.");

        // DamageTags
        put("damagetags", "players", "Shows floating damage numbers when players take damage.");
        put("damagetags", "mobs", "Shows floating damage numbers when mobs take damage.");

        // Saturation
        put("saturation", "held food preview", "Previews hunger and saturation gained from your held food item.");
        put("saturation", "exhaustion bar", "Displays your current hunger exhaustion progress above the food bar.");

        // Keystrokes
        put("keystrokes", "w", "Shows the forward movement key.");
        put("keystrokes", "a", "Shows the left strafe key.");
        put("keystrokes", "s", "Shows the backward movement key.");
        put("keystrokes", "d", "Shows the right strafe key.");
        put("keystrokes", "space", "Shows the jump bar.");
        put("keystrokes", "lmb", "Shows the left mouse button.");
        put("keystrokes", "rmb", "Shows the right mouse button.");
        put("keystrokes", "show cps", "Displays live clicks per second on LMB and RMB.");

        // Hotbar
        put("hotbar", "xp bar", "Replaces the vanilla XP bar with a styled modern bar.");
        put("hotbar", "xp mode", "Selects the visual style and fill mode for the custom XP bar.");
        put("hotbar", "xp glass", "Adds a frosted glass backdrop behind the custom XP bar.");
        put("hotbar", "xp level", "Displays your current experience level on the custom XP bar.");
        put("hotbar", "xp text format", "Controls how the XP level and progress text is formatted.");
        put("hotbar", "xp color 1", "Sets the start color of the custom XP bar gradient.");
        put("hotbar", "xp color 2", "Sets the end color of the custom XP bar gradient.");
        put("hotbar", "xp height", "Adjusts the thickness of the custom XP bar in pixels.");
        put("hotbar", "xp radius", "Adjusts the corner rounding radius of the custom XP bar.");
        put("hotbar", "xp y offset", "Shifts the custom XP bar vertically relative to the hotbar.");
        put("hotbar", "health y offset", "Shifts the health and hunger bars vertically above the hotbar.");

        // AimAssist
        put("aimassist", "mode", "Selects the aiming curve and targeting algorithm.");
        put("aimassist", "horizontal speed", "Controls how fast AimAssist rotates yaw toward the target.");
        put("aimassist", "vertical speed", "Controls how fast AimAssist rotates pitch toward the target.");
        put("aimassist", "smoothing", "Softens aim movement to look more natural and less snappy.");
        put("aimassist", "safe zone", "Stops adjusting aim once your crosshair is within the target zone.");
        put("aimassist", "noise", "Adds subtle randomized jitter to avoid robotic aim paths.");
        put("aimassist", "noise min yaw", "Sets the minimum horizontal aim jitter offset.");
        put("aimassist", "noise max yaw", "Sets the maximum horizontal aim jitter offset.");
        put("aimassist", "noise min pitch", "Sets the minimum vertical aim jitter offset.");
        put("aimassist", "noise max pitch", "Sets the maximum vertical aim jitter offset.");
        put("aimassist", "noise speed", "Controls how quickly aim jitter oscillates.");
        put("aimassist", "range", "Sets the maximum target distance in blocks for AimAssist.");
        put("aimassist", "fov", "Limits targeting to entities inside this field-of-view cone.");
        put("aimassist", "weapons only", "Only assists aim while you are holding a weapon.");
        put("aimassist", "allow tools", "Allows axes and pickaxes to trigger weapon-only checks.");
        put("aimassist", "bot check", "Ignores entities detected as anti-cheat bots.");
        put("aimassist", "teams", "Skips players identified as teammates.");

        // AutoClicker
        put("autoclicker", "min cps", "Sets the lower bound of randomized clicks per second.");
        put("autoclicker", "max cps", "Sets the upper bound of randomized clicks per second.");
        put("autoclicker", "block hit", "Periodically right-clicks to block-hit while attacking.");
        put("autoclicker", "block hit ticks", "Sets how many ticks each automatic block-hit is held.");
        put("autoclicker", "weapons only", "Only auto-clicks when holding a sword or weapon.");
        put("autoclicker", "allow tools", "Treats tools like axes and pickaxes as valid weapons.");
        put("autoclicker", "break blocks", "Pauses clicking suppression so you can mine blocks normally.");
        put("autoclicker", "range", "Sets the reach threshold for detecting a target before mining.");
        put("autoclicker", "hitbox vertical", "Expands vertical target check tolerance when deciding to break blocks.");
        put("autoclicker", "hitbox horizontal", "Expands horizontal target check tolerance when deciding to break blocks.");

        // NoSlow
        put("noslow", "sword mode", "Selects the bypass method used while blocking with a sword.");
        put("noslow", "swap delay", "Sets the slot-swap delay in ticks for swap-based NoSlow modes.");
        put("noslow", "no attack", "Prevents attacking while sword NoSlow is active.");
        put("noslow", "sword motion", "Sets your retained movement speed while blocking with a sword.");
        put("noslow", "sword sprint", "Allows sprinting while blocking with a sword.");
        put("noslow", "only kill aura auto block", "Limits sword NoSlow to when KillAura is auto-blocking.");
        put("noslow", "food mode", "Selects the bypass method used while eating or drinking.");
        put("noslow", "food motion", "Sets your retained movement speed while consuming food or potions.");
        put("noslow", "food sprint", "Allows sprinting while eating food or drinking potions.");
        put("noslow", "bow mode", "Selects the bypass method used while drawing a bow.");
        put("noslow", "bow motion", "Sets your retained movement speed while charging a bow.");
        put("noslow", "bow sprint", "Allows sprinting while drawing a bow.");
        put("noslow", "anti-switch", "Prevents unwanted hotbar slot switches while using items.");

        // Scaffold
        put("scaffold", "rotations", "Selects how Scaffold aims toward placed block faces.");
        put("scaffold", "telly start rotation min speed", "Sets minimum yaw/pitch turn speed at the start of a telly jump.");
        put("scaffold", "telly start rotation max speed", "Sets maximum yaw/pitch turn speed at the start of a telly jump.");
        put("scaffold", "telly normal rotation min speed", "Sets minimum turn speed during regular telly bridging.");
        put("scaffold", "telly normal rotation max speed", "Sets maximum turn speed during regular telly bridging.");
        put("scaffold", "move fix", "Adjusts movement keys to match rotated Scaffold yaw.");
        put("scaffold", "sprint", "Controls whether sprinting is allowed while bridging.");
        put("scaffold", "ground motion", "Scales movement speed while bridging on the ground.");
        put("scaffold", "air motion", "Scales movement speed while bridging in mid-air.");
        put("scaffold", "speed motion", "Scales movement speed while you have a Speed potion effect.");
        put("scaffold", "tower", "Selects the vertical towering method when holding jump.");
        put("scaffold", "hypixel tower", "Uses Hypixel-tuned motion timing while towering up.");
        put("scaffold", "safe", "Adds placement safety checks to reduce missed bridge blocks.");
        put("scaffold", "safe delay ticks", "Sets the extra tick delay applied in safe placement mode.");
        put("scaffold", "keep y", "Maintains your starting Y level while jumping across gaps.");
        put("scaffold", "keep y on press", "Only activates Keep Y while holding the jump key.");
        put("scaffold", "no keep y on jump potion", "Disables Keep Y automatically while under Jump Boost.");
        put("scaffold", "multi place", "Allows placing multiple blocks per tick when needed.");
        put("scaffold", "safe walk", "Prevents walking off block edges while Scaffold is active.");
        put("scaffold", "swing", "Plays the arm swing animation when placing blocks.");
        put("scaffold", "item spoof", "Visually hides hotbar switching while placing blocks.");
        put("scaffold", "block counter", "Shows how many bridge blocks remain in your hotbar.");
        put("scaffold", "eagle", "Automatically sneaks near block edges while bridging.");
        put("scaffold", "edge distance", "Sets how close to an edge you must be before Eagle sneaks.");
        put("scaffold", "sneak delay", "Sets how long Eagle holds sneak after crossing an edge.");
        put("scaffold", "blocks per sneak", "Sets how many blocks are placed between Eagle sneaks.");
        put("scaffold", "outline esp", "Highlights the target block placement face in the world.");
        put("scaffold", "outline color", "Selects the color source for Scaffold's placement outline.");

        // NameTags
        put("nametags", "mode", "Selects the visual layout used for floating nametags.");
        put("nametags", "scale", "Adjusts the base size of rendered nametags.");
        put("nametags", "auto scale", "Automatically scales nametags relative to entity distance.");
        put("nametags", "background", "Controls the nametag backdrop or its opacity.");
        put("nametags", "background opacity", "Adjusts the transparency of the nametag backdrop.");
        put("nametags", "background border", "Draws a thin border around each nametag panel.");
        put("nametags", "only name", "Hides health, distance, and armor details to show only names.");
        put("nametags", "shadow", "Draws a drop shadow behind nametag text.");
        put("nametags", "distance", "Displays entity distance in meters on each nametag.");
        put("nametags", "health", "Displays entity health on each nametag.");
        put("nametags", "health display", "Chooses between numeric HP, hearts, or percentage formatting.");
        put("nametags", "heart symbol", "Appends a heart icon beside the entity health readout.");
        put("nametags", "armor", "Displays equipped armor and held items above entities.");
        put("nametags", "enchantments", "Shows abbreviated enchantment labels above rendered gear.");
        put("nametags", "durability", "Shows remaining durability percentages on worn items.");
        put("nametags", "effects", "Displays active potion effects on entities.");
        put("nametags", "show invis", "Renders nametags for invisible entities.");
        put("nametags", "show self", "Renders your own nametag while in third-person view.");
        put("nametags", "players", "Shows nametags above neutral players.");
        put("nametags", "friends", "Shows nametags above players on your friends list.");
        put("nametags", "enemies", "Shows nametags above players on your enemies list.");
        put("nametags", "bosses", "Shows nametags above boss entities.");
        put("nametags", "mobs", "Shows nametags above hostile mobs.");
        put("nametags", "creepers", "Shows nametags above creepers.");
        put("nametags", "endermen", "Shows nametags above endermen.");
        put("nametags", "blazes", "Shows nametags above blazes.");
        put("nametags", "animals", "Shows nametags above passive animals.");
        put("nametags", "self", "Shows your own nametag in third person.");
        put("nametags", "bots", "Shows nametags above detected anti-cheat bots.");
        put("nametags", "friend color", "Sets the highlight color used for friends' nametags.");
        put("nametags", "enemy color", "Sets the highlight color used for enemies' nametags.");

        // Radar
        put("radar", "color", "Selects the color theme for radar dots and accents.");
        put("radar", "position", "Sets the corner anchor used to place the radar widget.");
        put("radar", "offset x", "Sets the horizontal margin from the anchored screen edge.");
        put("radar", "offset y", "Sets the vertical margin from the anchored screen edge.");
        put("radar", "radar radius", "Adjusts the size and detection radius of the radar circle.");
        put("radar", "dot radius", "Adjusts the size of entity marker dots on the radar.");
        put("radar", "players", "Shows nearby neutral players on the radar.");
        put("radar", "friends", "Shows nearby friends on the radar.");
        put("radar", "enemies", "Shows nearby enemies on the radar.");
        put("radar", "bots", "Shows detected anti-cheat bots on the radar.");
        put("radar", "show pvp", "Highlights nearby combat targets distinctively on the radar.");
        put("radar", "fill color", "Sets the background fill color of the radar widget.");
        put("radar", "outline color", "Sets the outer border color of the radar widget.");
        put("radar", "cross color", "Sets the color of the radar crosshair lines.");

        // SprintReset
        put("sprintreset", "mode", "Selects the sprint-reset technique used on hits for extra knockback.");
        put("sprintreset", "only while sprinting", "Triggers sprint resets only when you are already sprinting.");
        put("sprintreset", "only while moving", "Triggers sprint resets only when movement keys are pressed.");
        put("sprintreset", "reset on crit", "Allows sprint resetting on critical hit landings.");
        put("sprintreset", "smart reset", "Adapts reset timing based on target state and combat spacing.");
        put("sprintreset", "fast reset", "Shortens the sprint release window for quicker re-acceleration.");

        // BackTrack
        put("backtrack", "range", "Sets the maximum distance to track delayed enemy positions.");
        put("backtrack", "adaptive", "Dynamically scales packet delay based on distance and latency.");
        put("backtrack", "normal delay", "Sets the fixed packet hold delay in milliseconds.");
        put("backtrack", "adaptive delay", "Sets the maximum packet delay when Adaptive mode is enabled.");
        put("backtrack", "release on hit", "Flushes held packets immediately after landing a hit.");
        put("backtrack", "interrupt lag range", "Pauses LagRange while BackTrack is actively holding packets.");
        put("backtrack", "players", "Allows BackTrack to target neutral players.");
        put("backtrack", "teams", "Skips players on the same team.");
        put("backtrack", "bot check", "Ignores entities flagged as anti-cheat bots.");
        put("backtrack", "esp", "Renders the enemy's true server-side hitbox while backtracking.");

        // LagRange
        put("lagrange", "delay", "Sets the maximum packet hold duration in milliseconds.");
        put("lagrange", "range", "Sets the distance threshold within which LagRange activates.");
        put("lagrange", "weapons only", "Only activates LagRange while holding a weapon.");
        put("lagrange", "allow tools", "Allows tools to satisfy the Weapons Only requirement.");
        put("lagrange", "bot check", "Ignores entities flagged as anti-cheat bots.");
        put("lagrange", "teams", "Skips teammates when checking for nearby targets.");
        put("lagrange", "show position", "Draws a marker at your delayed server-side position.");

        // Shared generic fallback descriptions
        GENERIC.put("mode", "Selects the operating mode for this module.");
        GENERIC.put("color", "Sets the custom color used by this module.");
        GENERIC.put("color mode", "Chooses how this module picks or animates its color.");
        GENERIC.put("scale", "Adjusts the rendered size multiplier.");
        GENERIC.put("range", "Sets the maximum activation range in blocks.");
        GENERIC.put("fov", "Limits targeting to entities inside this field-of-view angle.");
        GENERIC.put("opacity", "Controls the transparency level.");
        GENERIC.put("outline", "Draws an outline around rendered elements.");
        GENERIC.put("players", "Applies this feature to neutral players.");
        GENERIC.put("mobs", "Applies this feature to hostile mobs.");
        GENERIC.put("friends", "Applies this feature to players on your friends list.");
        GENERIC.put("enemies", "Applies this feature to players on your enemies list.");
        GENERIC.put("self", "Includes your own player entity.");
        GENERIC.put("bots", "Includes entities detected as anti-cheat bots.");
        GENERIC.put("teams", "Ignores players identified as teammates.");
        GENERIC.put("bot check", "Skips entities identified as anti-cheat bots.");
        GENERIC.put("weapons only", "Only activates while you are holding a weapon.");
        GENERIC.put("weapon only", "Only activates while you are holding a weapon.");
        GENERIC.put("blocks only", "Only activates while you are holding a placeable block.");
        GENERIC.put("allow tools", "Allows tools such as axes and pickaxes to pass weapon checks.");
        GENERIC.put("speed", "Adjusts the speed multiplier for this feature.");
        GENERIC.put("delay", "Sets the delay between actions.");
        GENERIC.put("min delay", "Sets the minimum randomized delay.");
        GENERIC.put("max delay", "Sets the maximum randomized delay.");
        GENERIC.put("min cps", "Sets the minimum clicks per second.");
        GENERIC.put("max cps", "Sets the maximum clicks per second.");
        GENERIC.put("chance", "Sets the percentage probability of triggering.");
        GENERIC.put("left click", "Enables this behavior for left-click input.");
        GENERIC.put("right click", "Enables this behavior for right-click input.");
        GENERIC.put("offset x", "Sets the horizontal position offset.");
        GENERIC.put("offset y", "Sets the vertical position offset.");
        GENERIC.put("horizontal", "Adjusts the horizontal component.");
        GENERIC.put("vertical", "Adjusts the vertical component.");
        GENERIC.put("distance", "Sets the distance threshold in blocks.");
        GENERIC.put("max distance", "Sets the maximum distance in blocks.");
        GENERIC.put("shadow", "Draws a subtle drop shadow behind rendered elements.");
        GENERIC.put("text shadow", "Draws a drop shadow behind text for better contrast.");
        GENERIC.put("glass", "Enables a translucent glass blur effect.");
        GENERIC.put("rounded", "Rounds the corners of the rendered panel.");
        GENERIC.put("auto scale", "Automatically adjusts size based on distance or display scale.");
        GENERIC.put("health bar", "Displays a health bar indicator.");
        GENERIC.put("armor bar", "Displays an armor indicator.");
        GENERIC.put("tracers", "Draws directional tracer lines to targets.");
        GENERIC.put("indicator", "Shows an on-screen status indicator while active.");
        GENERIC.put("indicator text", "Customizes the text displayed inside the indicator.");
        GENERIC.put("y offset", "Shifts the vertical position offset.");
        GENERIC.put("auto toggle", "Automatically disables this module when safety conditions trigger.");
        GENERIC.put("defense blocks", "Analyzes blocks defending a bed and displays a summary.");
        GENERIC.put("highlight weak side", "Highlights exposed or under-defended bed sides.");
        GENERIC.put("copy armor", "Copies your currently equipped armor and held item.");
        GENERIC.put("damageable", "Allows hits to deal simulated damage and hurt effects.");
        GENERIC.put("name", "Sets the display name.");
        GENERIC.put("held food preview", "Previews hunger and saturation gained from held food.");
        GENERIC.put("exhaustion bar", "Displays your current hunger exhaustion progress.");
    }

    private PropertyDescriptions() {
    }

    private static void put(String moduleLower, String propLower, String description) {
        SPECIFIC.put(moduleLower + ":" + propLower, description);
    }

    /**
     * Returns a concise, single-sentence description for {@code property}.
     * Returns {@code ""} only when {@code property} is {@code null}.
     */
    public static String describe(Module module, Property<?> property) {
        if (property == null) {
            return "";
        }

        String own = property.getDescription();
        if (own != null && !own.trim().isEmpty()) {
            return own.trim();
        }

        String propName = property.getName() != null ? property.getName().trim() : "";
        String propLower = propName.toLowerCase(Locale.ROOT);
        String moduleLower = (module != null && module.getName() != null)
                ? module.getName().trim().toLowerCase(Locale.ROOT)
                : "";

        if (!moduleLower.isEmpty() && !propLower.isEmpty()) {
            String specific = SPECIFIC.get(moduleLower + ":" + propLower);
            if (specific != null) {
                return specific;
            }
        }

        if (!propLower.isEmpty()) {
            String generic = GENERIC.get(propLower);
            if (generic != null) {
                return generic;
            }
        }

        String label = propName.isEmpty() ? "this setting" : propName;
        if (property instanceof BooleanProperty) {
            return "Toggles " + label + " on or off.";
        }
        if (property instanceof ModeProperty) {
            return propLower.endsWith("mode")
                    ? "Selects the " + label + " option."
                    : "Selects which " + label + " mode to use.";
        }
        if (property instanceof ColorProperty) {
            return "Chooses the color used for " + label + ".";
        }
        if (property instanceof PercentProperty) {
            return "Adjusts the percentage value for " + label + ".";
        }
        if (property instanceof IntProperty) {
            return "Sets the integer value for " + label + ".";
        }
        if (property instanceof FloatProperty) {
            return "Adjusts the decimal value for " + label + ".";
        }
        if (property instanceof ItemSelectorProperty) {
            return "Selects which items are enabled and how they are colored.";
        }
        if (property instanceof TextProperty) {
            return "Sets the text value for " + label + ".";
        }
        return "Configures the " + label + " setting.";
    }
}
