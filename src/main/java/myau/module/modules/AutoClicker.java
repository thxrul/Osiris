package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.event.types.Priority;
import myau.events.LeftClickMouseEvent;
import myau.events.TickEvent;
import myau.module.Module;
import myau.util.*;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.WorldSettings.GameType;

import java.util.Objects;

public class AutoClicker extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private boolean clickPending = false;
    private long clickDelay = 0L;
    private boolean blockHitPending = false;
    private long blockHitDelay = 0L;
    public final myau.property.properties.ModeProperty mode = new myau.property.properties.ModeProperty("Mode", 0, new String[]{"Normal", "Recorded Clicks"});
    public final BooleanProperty openRecorder = new BooleanProperty("Open Recorder", false);
    public final FloatProperty amplify = new FloatProperty("Amplify", 1.0F, 1.0F, 4.0F, () -> this.mode.getValue() == 1);
    public final IntProperty minCPS = new IntProperty("Min CPS", 8, 1, 20, () -> this.mode.getValue() == 0);
    public final IntProperty maxCPS = new IntProperty("Max CPS", 12, 1, 20, () -> this.mode.getValue() == 0);
    public final BooleanProperty blockHit = new BooleanProperty("Block Hit", false);
    public final FloatProperty blockHitTicks = new FloatProperty("Block Hit Ticks", 1.5F, 1.0F, 20.0F, this.blockHit::getValue);
    public final BooleanProperty weaponsOnly = new BooleanProperty("Weapons Only", true);
    public final BooleanProperty allowTools = new BooleanProperty("Allow Tools", false, this.weaponsOnly::getValue);
    public final BooleanProperty breakBlocks = new BooleanProperty("Break Blocks", true);
    public final FloatProperty range = new FloatProperty("Range", 3.0F, 3.0F, 8.0F, this.breakBlocks::getValue);
    public final FloatProperty hitBoxVertical = new FloatProperty("Hitbox Vertical", 0.1F, 0.0F, 1.0F, this.breakBlocks::getValue);
    public final FloatProperty hitBoxHorizontal = new FloatProperty("Hitbox Horizontal", 0.2F, 0.0F, 1.0F, this.breakBlocks::getValue);

    private static final int SEGMENT_COUNT = 10;
    private static final long SEGMENT_MS = 1000L;
    private static final java.io.File RECORD_FILE = new java.io.File("./config/Osiris/recorded_clicks.json");
    private static final java.util.List<Long> recordedOffsets = new java.util.ArrayList<Long>();
    private static boolean recordedLoaded = false;

    private final java.util.List<Long> shuffledDelays = new java.util.ArrayList<Long>();
    private int delayCursor = 0;

    public static void saveRecordedClicks(java.util.List<Long> offsets) {
        recordedOffsets.clear();
        if (offsets != null) {
            recordedOffsets.addAll(offsets);
        }
        recordedLoaded = true;
        try {
            java.io.File parent = RECORD_FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
            for (Long ts : recordedOffsets) {
                arr.add(new com.google.gson.JsonPrimitive(ts));
            }
            try (java.io.FileWriter fw = new java.io.FileWriter(RECORD_FILE)) {
                fw.write(arr.toString());
            }
        } catch (Exception ignored) {
        }
    }

    private static void ensureRecordedLoaded() {
        if (recordedLoaded) return;
        recordedLoaded = true;
        if (!RECORD_FILE.exists()) return;
        try (java.io.FileReader fr = new java.io.FileReader(RECORD_FILE)) {
            com.google.gson.JsonElement el = new com.google.gson.JsonParser().parse(fr);
            if (el != null && el.isJsonArray()) {
                recordedOffsets.clear();
                for (com.google.gson.JsonElement item : el.getAsJsonArray()) {
                    recordedOffsets.add(item.getAsLong());
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void rebuildShuffledSegments() {
        ensureRecordedLoaded();
        shuffledDelays.clear();
        delayCursor = 0;
        if (recordedOffsets.size() < 2) {
            return;
        }
        java.util.List<java.util.List<Long>> segments = new java.util.ArrayList<java.util.List<Long>>(SEGMENT_COUNT);
        for (int i = 0; i < SEGMENT_COUNT; i++) {
            segments.add(new java.util.ArrayList<Long>());
        }
        for (int i = 1; i < recordedOffsets.size(); i++) {
            long prev = recordedOffsets.get(i - 1);
            long cur = recordedOffsets.get(i);
            long delta = Math.max(25L, Math.min(500L, cur - prev));
            int seg = (int) Math.max(0, Math.min(SEGMENT_COUNT - 1, cur / SEGMENT_MS));
            segments.get(seg).add(delta);
        }
        java.util.Collections.shuffle(segments);
        for (java.util.List<Long> seg : segments) {
            shuffledDelays.addAll(seg);
        }
    }

    private long getNextClickDelay() {
        if (this.mode.getValue() == 1) {
            ensureRecordedLoaded();
            if (recordedOffsets.size() >= 2) {
                if (delayCursor >= shuffledDelays.size()) {
                    rebuildShuffledSegments();
                }
                if (!shuffledDelays.isEmpty()) {
                    long baseDelay = shuffledDelays.get(delayCursor++);
                    float amp = Math.max(1.0F, this.amplify.getValue());
                    return Math.max(25L, Math.round(baseDelay / amp));
                }
            }
        }
        return 1000L / RandomUtil.nextLong(this.minCPS.getValue(), this.maxCPS.getValue());
    }

    private long getBlockHitDelay() {
        return (long) (50.0F * this.blockHitTicks.getValue());
    }

    private boolean isBreakingBlock() {
        return mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectType.BLOCK;
    }

    private boolean canClick() {
        if (!this.weaponsOnly.getValue()
                || ItemUtil.hasRawUnbreakingEnchant()
                || this.allowTools.getValue() && ItemUtil.isHoldingTool()) {
            if (this.breakBlocks.getValue() && this.isBreakingBlock() && !this.hasValidTarget()) {
                GameType gameType12 = mc.playerController.getCurrentGameType();
                return gameType12 != GameType.SURVIVAL && gameType12 != GameType.CREATIVE;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    private boolean isValidTarget(EntityPlayer entityPlayer) {
        if (entityPlayer != mc.thePlayer && entityPlayer != mc.thePlayer.ridingEntity) {
            if (entityPlayer == mc.getRenderViewEntity() || entityPlayer == mc.getRenderViewEntity().ridingEntity) {
                return false;
            } else if (entityPlayer.deathTime > 0) {
                return false;
            } else {
                float borderSize = entityPlayer.getCollisionBorderSize();
                return RotationUtil.rayTrace(entityPlayer.getEntityBoundingBox().expand(
                        borderSize + this.hitBoxHorizontal.getValue(),
                        borderSize + this.hitBoxVertical.getValue(),
                        borderSize + this.hitBoxHorizontal.getValue()
                ), mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch, this.range.getValue()) != null;
            }
        } else {
            return false;
        }
    }

    private boolean hasValidTarget() {
        return mc.theWorld
                .loadedEntityList
                .stream()
                .filter(e -> e instanceof EntityPlayer)
                .map(e -> (EntityPlayer) e)
                .anyMatch(this::isValidTarget);
    }

    public AutoClicker() {
        super("AutoClicker", false);
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() == EventType.PRE) {
            if (this.openRecorder.getValue()) {
                this.openRecorder.setValue(false);
                mc.displayGuiScreen(new myau.ui.impl.clickgui.minimal.ClickRecorderScreen(mc.currentScreen));
                return;
            }
            if (this.clickDelay > 0L) {
                this.clickDelay -= 50L;
            }
            if (this.blockHitDelay > 0L) {
                this.blockHitDelay -= 50L;
            }
            if (mc.currentScreen != null) {
                this.clickPending = false;
                this.blockHitPending = false;
            } else {
                if (this.clickPending) {
                    this.clickPending = false;
                    KeyBindUtil.updateKeyState(mc.gameSettings.keyBindAttack.getKeyCode());
                }
                if (this.blockHitPending) {
                    this.blockHitPending = false;
                    KeyBindUtil.updateKeyState(mc.gameSettings.keyBindUseItem.getKeyCode());
                }
                if (this.isEnabled() && this.canClick() && mc.gameSettings.keyBindAttack.isKeyDown()) {
                    if (!mc.thePlayer.isUsingItem()) {
                        while (this.clickDelay <= 0L) {
                            this.clickPending = true;
                            this.clickDelay = this.clickDelay + this.getNextClickDelay();
                            KeyBindUtil.setKeyBindState(mc.gameSettings.keyBindAttack.getKeyCode(), false);
                            KeyBindUtil.pressKeyOnce(mc.gameSettings.keyBindAttack.getKeyCode());
                        }
                    }
                    if (this.blockHit.getValue()
                            && this.blockHitDelay <= 0L
                            && mc.gameSettings.keyBindUseItem.isKeyDown()
                            && ItemUtil.isHoldingSword()) {
                        this.blockHitPending = true;
                        KeyBindUtil.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), false);
                        if (!mc.thePlayer.isUsingItem()) {
                            this.blockHitDelay = this.blockHitDelay + this.getBlockHitDelay();
                            KeyBindUtil.pressKeyOnce(mc.gameSettings.keyBindUseItem.getKeyCode());
                        }
                    }
                }
            }
        }
    }

    @EventTarget(Priority.LOWEST)
    public void onCLick(LeftClickMouseEvent event) {
        if (this.isEnabled() && !event.isCancelled()) {
            if (!this.clickPending) {
                this.clickDelay = this.clickDelay + this.getNextClickDelay();
            }
        }
    }

    @Override
    public void onEnabled() {
        this.clickDelay = 0L;
        this.blockHitDelay = 0L;
        this.rebuildShuffledSegments();
    }

    @Override
    public void verifyValue(String mode) {
        if (this.openRecorder.getName().equalsIgnoreCase(mode) && this.openRecorder.getValue()) {
            this.openRecorder.setValue(false);
            if (mc.theWorld != null) {
                mc.displayGuiScreen(new myau.ui.impl.clickgui.minimal.ClickRecorderScreen(mc.currentScreen));
            }
            return;
        }
        if (this.minCPS.getName().equalsIgnoreCase(mode)) {
            if (this.minCPS.getValue() > this.maxCPS.getValue()) {
                this.maxCPS.setValue(this.minCPS.getValue());
            }
        } else {
            if (this.maxCPS.getName().equalsIgnoreCase(mode) && this.minCPS.getValue() > this.maxCPS.getValue()) {
                this.minCPS.setValue(this.maxCPS.getValue());
            }
        }
    }

    @Override
    public String[] getSuffix() {
        if (this.mode.getValue() == 1) {
            return new String[]{String.format(java.util.Locale.US, "Rec %.1fx", this.amplify.getValue())};
        }
        return Objects.equals(this.minCPS.getValue(), this.maxCPS.getValue())
                ? new String[]{this.minCPS.getValue().toString()}
                : new String[]{String.format("%d-%d", this.minCPS.getValue(), this.maxCPS.getValue())};
    }
}
