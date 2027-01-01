package myau;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import myau.command.CommandManager;
import myau.command.commands.*;
import myau.config.Config;
import myau.event.EventManager;
import myau.management.*;
import myau.module.Module;
import myau.module.ModuleManager;
import myau.module.modules.HUD;
import myau.module.modules.Hotbar;
import myau.module.modules.*;
import myau.property.Property;
import myau.property.PropertyManager;
import myau.util.font.FontManager;
import org.lwjgl.opengl.Display;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;

public class Myau {
    public static String clientName = "&7[&6Osiris&7]&r ";
    public static String version;
    private static final String MC_VERSION = "1.8.9";
    public static RotationManager rotationManager;
    public static FloatManager floatManager;
    public static BlinkManager blinkManager;
    public static DelayManager delayManager;
    public static LagManager lagManager;
    public static PlayerStateManager playerStateManager;
    public static FriendManager friendManager;
    public static TargetManager targetManager;
    public static PropertyManager propertyManager;
    public static ModuleManager moduleManager;
    public static NotificationManager notificationManager;
    public static CommandManager commandManager;
    private static boolean anticheatRegistered;

    public Myau() {
        this.init();
    }

    public void init() {
        rotationManager = new RotationManager();
        floatManager = new FloatManager();
        blinkManager = new BlinkManager();
        delayManager = new DelayManager();
        lagManager = new LagManager();
        playerStateManager = new PlayerStateManager();
        friendManager = new FriendManager();
        targetManager = new TargetManager();
        propertyManager = new PropertyManager();
        moduleManager = new ModuleManager();
        notificationManager = new NotificationManager();
        commandManager = new CommandManager();
        EventManager.register(rotationManager);
        EventManager.register(floatManager);
        EventManager.register(blinkManager);
        EventManager.register(delayManager);
        EventManager.register(lagManager);
        EventManager.register(moduleManager);
        EventManager.register(commandManager);
        registerClientAnticheat();
        moduleManager.modules.put(AimAssist.class, new AimAssist());
        moduleManager.modules.put(AntiAFK.class, new AntiAFK());
        moduleManager.modules.put(AntiDebuff.class, new AntiDebuff());
        moduleManager.modules.put(AntiFireball.class, new AntiFireball());
        moduleManager.modules.put(AntiObfuscate.class, new AntiObfuscate());
        moduleManager.modules.put(AntiVoid.class, new AntiVoid());
        moduleManager.modules.put(AutoClicker.class, new AutoClicker());
        moduleManager.modules.put(KnockbackDelay.class, new KnockbackDelay());
        moduleManager.modules.put(AutoHeal.class, new AutoHeal());
        moduleManager.modules.put(AutoTool.class, new AutoTool());
        moduleManager.modules.put(AutoSwap.class, new AutoSwap());
        moduleManager.modules.put(BedNuker.class, new BedNuker());
        moduleManager.modules.put(BedESP.class, new BedESP());
        moduleManager.modules.put(BackTrack.class, new BackTrack());
        moduleManager.modules.put(Hitflick.class, new Hitflick());
        moduleManager.modules.put(FPScounter.class, new FPScounter());
        moduleManager.modules.put(Chams.class, new Chams());
        moduleManager.modules.put(ClickGUIModule.class, new ClickGUIModule());
        moduleManager.modules.put(ChestStealer.class, new ChestStealer());
        moduleManager.modules.put(Eagle.class, new Eagle());
        moduleManager.modules.put(FastPlace.class, new FastPlace());
        moduleManager.modules.put(ServerLag.class, new ServerLag());
        moduleManager.modules.put(FakeLag.class, new FakeLag());
        moduleManager.modules.put(FullBright.class, new FullBright());
        moduleManager.modules.put(HitSelect.class, new HitSelect());
        moduleManager.modules.put(AutoHypixel.class, new AutoHypixel());
        moduleManager.modules.put(HUD.class, new HUD());
        moduleManager.modules.put(Notifications.class, new Notifications());
        moduleManager.modules.put(Hotbar.class, new Hotbar());
        moduleManager.modules.put(Indicators.class, new Indicators());
        moduleManager.modules.put(InventoryClicker.class, new InventoryClicker());
        moduleManager.modules.put(InvManager.class, new InvManager());
        moduleManager.modules.put(InvWalk.class, new InvWalk());
        moduleManager.modules.put(BlockHit.class, new BlockHit());
        moduleManager.modules.put(ClientSpoofer.class, new ClientSpoofer());
        moduleManager.modules.put(ItemESP.class, new ItemESP());
        moduleManager.modules.put(Displace.class, new Displace());
        moduleManager.modules.put(KeepSprint.class, new KeepSprint());
        moduleManager.modules.put(FlagDetector.class, new FlagDetector());
        moduleManager.modules.put(LagRange.class, new LagRange());
        moduleManager.modules.put(Ambience.class, new Ambience());
        moduleManager.modules.put(NameTags.class, new NameTags());
        moduleManager.modules.put(NickHider.class, new NickHider());
        moduleManager.modules.put(NoHurtCam.class, new NoHurtCam());
        moduleManager.modules.put(NoJumpDelay.class, new NoJumpDelay());
        moduleManager.modules.put(NoRotate.class, new NoRotate());
        moduleManager.modules.put(BlockOverlay.class, new BlockOverlay());
        moduleManager.modules.put(BedwarUtils.class, new BedwarUtils());
        moduleManager.modules.put(NoSlow.class, new NoSlow());
        moduleManager.modules.put(AutoAuth.class, new AutoAuth());
        moduleManager.modules.put(MoveFix.class, new MoveFix());
        moduleManager.modules.put(BreakProgress.class , new BreakProgress());
        moduleManager.modules.put(SprintReset.class, new SprintReset());
        moduleManager.modules.put(Radar.class, new Radar());
        moduleManager.modules.put(Reach.class, new Reach());
        moduleManager.modules.put(RenderFixes.class, new RenderFixes());
        moduleManager.modules.put(Refill.class, new Refill());
        moduleManager.modules.put(SafeWalk.class, new SafeWalk());
        moduleManager.modules.put(Scaffold.class, new Scaffold());
        moduleManager.modules.put(AutoBlockIn.class, new AutoBlockIn());
        moduleManager.modules.put(AntiBot.class, new AntiBot());
        moduleManager.modules.put(AutoBedDef.class, new AutoBedDef());
        moduleManager.modules.put(FreeLook.class, new FreeLook());
        moduleManager.modules.put(ItemPhysics.class, new ItemPhysics());
        moduleManager.modules.put(Spammer.class, new Spammer());
        moduleManager.modules.put(Sprint.class, new Sprint());
        moduleManager.modules.put(Trajectories.class, new Trajectories());
        moduleManager.modules.put(Wtap.class, new Wtap());
        moduleManager.modules.put(Keystrokes.class, new Keystrokes());
        moduleManager.modules.put(Crosshair.class, new Crosshair());
        moduleManager.modules.put(ArmorHUD.class, new ArmorHUD());
        moduleManager.modules.put(InventoryHUD.class, new InventoryHUD());
        moduleManager.modules.put(HitGlow.class, new HitGlow());
        moduleManager.modules.put(DashTrail.class, new DashTrail());
        moduleManager.modules.put(Animations.class, new Animations());
        moduleManager.modules.put(AutoGapple.class, new AutoGapple());
        moduleManager.modules.put(HitParticleEffects.class, new HitParticleEffects());
        moduleManager.modules.put(AntiKnockback.class, new AntiKnockback());
        moduleManager.modules.put(AutoWho.class, new AutoWho());
        moduleManager.modules.put(ClickAssist.class, new ClickAssist());
        moduleManager.modules.put(DamageTags.class, new DamageTags());
        moduleManager.modules.put(DamageTint.class, new DamageTint());
        moduleManager.modules.put(DelayRemover.class, new DelayRemover());
        moduleManager.modules.put(DummyPlayer.class, new DummyPlayer());
        moduleManager.modules.put(Freecam.class, new Freecam());
        moduleManager.modules.put(Freeze.class, new Freeze());
        moduleManager.modules.put(Jump45.class, new Jump45());
        moduleManager.modules.put(JumpReset.class, new JumpReset());
        moduleManager.modules.put(NoCameraClip.class, new NoCameraClip());
        moduleManager.modules.put(PlayerESP.class, new PlayerESP());
        moduleManager.modules.put(PotionHUD.class, new PotionHUD());
        moduleManager.modules.put(Reduce.class, new Reduce());
        moduleManager.modules.put(Saturation.class, new Saturation());
        moduleManager.modules.put(WaterBucket.class, new WaterBucket());
        commandManager.commands.add(new BindCommand());
        commandManager.commands.add(new ClickGuiCommand());
        commandManager.commands.add(new ConfigCommand());
        commandManager.commands.add(new DenickCommand());
        commandManager.commands.add(new FriendCommand());
        commandManager.commands.add(new HelpCommand());
        commandManager.commands.add(new HideCommand());
        commandManager.commands.add(new IgnCommand());
        commandManager.commands.add(new ItemCommand());
        commandManager.commands.add(new ListCommand());
        commandManager.commands.add(new ModuleCommand());
        commandManager.commands.add(new PlayerCommand());
        commandManager.commands.add(new ShowCommand());
        commandManager.commands.add(new TargetCommand());
        commandManager.commands.add(new ToggleCommand());
        for (Module module : moduleManager.modules.values()) {
            ArrayList<Property<?>> properties = new ArrayList<>();
            for (final Field field : module.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                final Object obj;
                try {
                    obj = field.get(module);
                } catch (IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
                if (obj instanceof Property<?>) {
                    ((Property<?>) obj).setOwner(module);
                    properties.add((Property<?>) obj);
                }
            }
            if (!module.isHiddenFromGui() && isVisualStyleModule(module.getName())) {
                properties.add(module.ensureVisualStyleProperty());
            }
            propertyManager.properties.put(module, properties);
            EventManager.register(module);
        }
        Config config = new Config("default", true);
        if (config.file.exists()) {
            config.load();
        }
        if (friendManager.file.exists()) {
            friendManager.load();
        }
        if (targetManager.file.exists()) {
            targetManager.load();
        }
        FontManager.initializeFonts();

        Runtime.getRuntime().addShutdownHook(new Thread(config::save));

        me.ksyz.accountmanager.AccountManager.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new myau.ui.impl.mainmenu.MainMenuToggleHandler());

        try (InputStreamReader reader = new InputStreamReader(Objects.requireNonNull(Myau.class.getResourceAsStream("/version.json")), StandardCharsets.UTF_8)) {
            JsonObject modInfo = new JsonParser().parse(reader).getAsJsonObject();
            version = modInfo.get("version").getAsString();
        } catch (Exception e) {
            version = "dev";
        }
        updateDisplayTitle();

    }

    public static String getDisplayTitle() {
        String versionText = version == null || version.isEmpty() ? "dev" : version;
        return "Osiris - " + versionText + " | MC " + MC_VERSION;
    }

    public static void updateDisplayTitle() {
        if (Display.isCreated()) {
            Display.setTitle(getDisplayTitle());
        }
    }

    private static boolean isVisualStyleModule(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(java.util.Locale.ROOT);
        return n.equals("armorhud")
                || n.equals("crosshair")
                || n.equals("fpscounter")
                || n.equals("hotbar")
                || n.equals("hud")
                || n.equals("inventoryhud")
                || n.equals("keystrokes")
                || n.equals("notifications")
                || n.equals("potionhud");
    }

    private void registerClientAnticheat() {
        if (anticheatRegistered) {
            return;
        }

        EventManager.register(new myau.anticheat.flag());
        EventManager.register(new myau.anticheat.AutoBlock());
        EventManager.register(new myau.anticheat.Noslow());
        EventManager.register(new myau.anticheat.KillAura());
        EventManager.register(new myau.anticheat.Scaffold());
        anticheatRegistered = true;
    }
}
