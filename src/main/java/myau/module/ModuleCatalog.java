package myau.module;

import myau.Myau;
import myau.module.modules.ScriptModule;
import java.util.*;

/** One module catalog shared by every GUI style. */
public final class ModuleCatalog {
    public static final String[] CATEGORIES = {
            "Combat", "Movement", "Render", "Player", "Minemen", "BedWars", "Settings", "Configs"
    };

    private static final Map<String, String> CATEGORIES_BY_NAME = new HashMap<>();
    private static final Map<String, String> DESCRIPTIONS = new HashMap<>();

    static {
        // Combat
        add("AimAssist", "Combat", "Gently steers your aim toward nearby targets while attacking.");
        add("AntiBot", "Combat", "Filters fake NPCs and anti-cheat bots out of targeting.");
        add("AntiKnockback", "Combat", "Reduces or cancels knockback received from hits.");
        add("AutoClicker", "Combat", "Automatically repeats attack clicks while holding the mouse button.");
        add("BackTrack", "Combat", "Briefly delays target position packets to widen hit windows.");
        add("BlockHit", "Combat", "Times sword blocks around your attacks to reduce damage.");
        add("Click Assist", "Combat", "Adds configurable extra left and right clicks while clicking manually.");
        add("Displace", "Combat", "Applies timed yaw offsets and blink steps during combat.");
        add("FakeLag", "Combat", "Queues outgoing packets briefly to simulate network latency.");
        add("HitFlick", "Combat", "Briefly flicks your camera on hit and then restores your aim.");
        add("HitSelect", "Combat", "Times attacks around knockback, crits, or W-taps.");
        add("JumpReset", "Combat", "Jumps automatically on hit to reduce incoming knockback.");
        add("KnockbackDelay", "Combat", "Delays incoming knockback packets until configured timings.");
        add("LagRange", "Combat", "Delays packets dynamically when enemies are within combat range.");
        add("Reach", "Combat", "Extends your maximum attack reach distance.");
        add("Reduce", "Combat", "Reduces incoming knockback by a configurable factor when hitting.");
        add("ServerLag", "Combat", "Delays incoming server packets by a set amount of milliseconds.");
        add("SprintReset", "Combat", "Resets sprinting between hits using packet, legit, or silent modes.");
        add("WTap", "Combat", "Briefly releases forward movement after hits to reset sprint.");

        // Movement
        add("AntiAFK", "Movement", "Performs small movements so you are not kicked for idling.");
        add("AntiVoid", "Movement", "Pulls you back safely when falling toward the void.");
        add("Eagle", "Movement", "Automatically sneaks near block edges while bridging.");
        add("Freeze", "Movement", "Temporarily holds your player movement and position packets.");
        add("InvWalk", "Movement", "Lets you walk and turn while inventories or GUIs are open.");
        add("Jump45", "Movement", "Angles diagonal jumps at 45 degrees with a configurable HUD indicator.");
        add("KeepSprint", "Movement", "Prevents attacks from canceling your sprint or slowing you down.");
        add("MoveFix", "Movement", "Corrects movement keys to match silent server rotations.");
        add("NoJumpDelay", "Movement", "Removes the pause between consecutive jumps while holding space.");
        add("NoSlow", "Movement", "Reduces or removes movement slowdown when blocking, eating, or shooting.");
        add("SafeWalk", "Movement", "Stops you from walking off block edges without sneaking.");
        add("Sprint", "Movement", "Keeps sprint enabled automatically while moving forward.");

        // Render
        add("Ambience", "Render", "Customizes client-side time, weather, and snow particle colors.");
        add("Animations", "Render", "Customizes sword blocking, swing speed, and item transforms.");
        add("AntiDebuff", "Render", "Hides blindness and nausea screen effects.");
        add("AntiObfuscate", "Render", "Reveals obfuscated scrambled chat and display text.");
        add("BedESP", "Render", "Highlights beds, covering defense blocks, and weak or exposed sides.");
        add("BlockOverlay", "Render", "Customizes the outline and fill of the block you are looking at.");
        add("BreakProgress", "Render", "Shows the mining progress of the block currently being broken.");
        add("Chams", "Render", "Draws entity models cleanly through walls.");
        add("DamageTags", "Render", "Shows floating damage and heal numbers above hit players and mobs.");
        add("DamageTint", "Render", "Adds a red vignette flash around the screen when taking damage.");
        add("FPSCounter", "Render", "Displays your current frame rate in a scaled corner overlay.");
        add("FreeLook", "Render", "Lets you orbit your camera without changing your server rotation.");
        add("FullBright", "Render", "Lights up dark areas using gamma boost or night vision.");
        add("HitParticleEffects", "Render", "Spawns extra visual particles when your attacks connect.");
        add("Hotbar", "Render", "Replaces the hotbar and XP bar with a sleek customizable overlay.");
        add("HUD", "Render", "Renders the module list and controls global HUD scale and colors.");
        add("Indicators", "Render", "Points toward incoming fireballs, pearls, arrows, eggs, and snowballs.");
        add("ItemESP", "Render", "Highlights dropped items with automatic texture colors and labels.");
        add("ItemPhysics", "Render", "Lays dropped items flat and tumbles them realistically.");
        add("Keystrokes", "Render", "Displays configurable movement and mouse keys with live CPS counters.");
        add("Crosshair", "Render", "Replaces the vanilla crosshair with a minimal themed dynamic crosshair.");
        add("ArmorHUD", "Render", "Displays equipped armor slots and durability in a sleek card.");
        add("InventoryHUD", "Render", "Displays your 9x3 main inventory grid in a sleek glass card.");
        add("HitGlow", "Render", "Displays a themed additive glow burst when hitting entities.");
        add("DashTrail", "Render", "Leaves a glowing themed trail of dash bloom particles behind you while moving.");
        add("NameTags", "Render", "Shows scaled player nametags with health, armor, and distance.");
        add("NoCameraClip", "Render", "Stops the third-person camera from clipping into solid blocks.");
        add("NoHurtCam", "Render", "Reduces or removes camera shake when taking damage.");
        add("Notifications", "Render", "Shows animated popup alerts when modules toggle or trigger.");
        add("PlayerESP", "Render", "Highlights players in 3D or 2D with health bars and tracers.");
        add("PotionHUD", "Render", "Displays active potion effects in sleek Osiris cards.");
        add("Radar", "Render", "Displays nearby players relative to you on a compact minimap.");
        add("RenderFixes", "Render", "Applies OptiFine-safe rendering polish for chat and scoreboard.");
        add("Saturation", "Render", "Displays saturation, exhaustion, and held food previews on the hunger bar.");
        add("Trajectories", "Render", "Draws predicted landing arcs for bows, pearls, and projectiles.");

        // Player
        add("AntiFireball", "Player", "Turns and swings automatically to deflect incoming fireballs.");
        add("AutoBedDef", "Player", "Places protective blocks automatically to defend your bed.");
        add("AutoBlockIn", "Player", "Surrounds you in blocks quickly for protection.");
        add("AutoHeal", "Player", "Automatically uses healing items when your health drops low.");
        add("AutoSwap", "Player", "Switches hotbar slots based on item type rules.");
        add("AutoTool", "Player", "Selects the fastest tool in your hotbar when mining blocks.");
        add("BedNuker", "Player", "Finds and mines enemy beds and their covering blocks.");
        add("ChestStealer", "Player", "Loots useful items from open chests and closes them automatically.");
        add("DelayRemover", "Player", "Removes both left-click hit delay and right-click use delay.");
        add("FastPlace", "Player", "Reduces the right-click delay for faster block placement.");
        add("Freecam", "Player", "Detaches your camera to spectate freely with nearby-player auto-toggle.");
        add("Gapple", "Player", "Eats golden apples automatically when your health falls below a threshold.");
        add("InvManager", "Player", "Sorts your hotbar, equips armor, and drops useless items.");
        add("InventoryClicker", "Player", "Repeats clicks inside open inventory screens.");
        add("NoRotate", "Player", "Ignores forced camera snapbacks from server rotation packets.");
        add("Refill", "Player", "Moves healing soups or potions from your inventory into your hotbar.");
        add("Scaffold", "Player", "Places blocks under your feet automatically while moving or towering.");
        add("WaterBucket", "Player", "Places and picks up water automatically to survive long falls.");

        // Minemen
        add("AutoWho", "Minemen", "Runs /who automatically when entering a new match.");

        // BedWars
        add("BedwarUtils", "BedWars", "Tracks upgrades, items, invisibles, and bed threats in BedWars.");

        // Settings
        add("AutoAuth", "Settings", "Automatically sends login commands on supported servers.");
        add("AutoHypixel", "Settings", "Automates Hypixel-specific policies and disabler helpers.");
        add("ClickGUI", "Settings", "Opens the ClickGUI module browser and appearance settings.");
        add("ClientSpoofer", "Settings", "Spoofs your client brand as Vanilla, Lunar, or Badlion.");
        add("DummyPlayer", "Settings", "Spawns a client-side dummy player for testing modules.");
        add("FlagDetector", "Settings", "Reports server setback and movement correction flags in chat.");
        add("NickHider", "Settings", "Replaces player names with custom text in displayed elements.");
        add("Spammer", "Settings", "Sends repeated chat messages at a configurable interval.");
    }

    private static void add(String name, String category, String description) {
        CATEGORIES_BY_NAME.put(name.toLowerCase(Locale.ROOT), category);
        DESCRIPTIONS.put(name.toLowerCase(Locale.ROOT), description);
    }

    public static String category(Module module) {
        if (module instanceof ScriptModule) return "Settings";
        return CATEGORIES_BY_NAME.getOrDefault(module.getName().toLowerCase(Locale.ROOT), "Settings");
    }

    public static String description(String name) {
        return DESCRIPTIONS.getOrDefault(name.toLowerCase(Locale.ROOT), "");
    }

    public static List<Module> modules(String category) {
        List<Module> result = new ArrayList<>();
        for (Module module : Myau.moduleManager.allModules()) {
            if (!module.isHiddenFromGui() && category.equalsIgnoreCase(category(module))) {
                result.add(module);
            }
        }
        result.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private ModuleCatalog() { }
}
