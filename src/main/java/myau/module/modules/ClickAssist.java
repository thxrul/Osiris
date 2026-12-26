package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.event.types.Priority;
import myau.events.LeftClickMouseEvent;
import myau.events.RightClickMouseEvent;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.util.ItemUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings.GameType;
import org.lwjgl.input.Mouse;

import java.awt.AWTException;
import java.awt.Robot;
import java.util.LinkedList;

public class ClickAssist extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final int LEFT_BUTTON_MASK = 16;
    private static final int RIGHT_BUTTON_MASK = 4;

    private Robot bot;
    private boolean ignoreNextLeft = false;
    private boolean ignoreNextRight = false;

    private final LinkedList<Long> leftClicks = new LinkedList<>();
    private final LinkedList<Long> rightClicks = new LinkedList<>();

    public final BooleanProperty leftClick = new BooleanProperty("Left Click", true);
    public final FloatProperty chanceLeft = new FloatProperty("Left Chance", 80.0F, 0.0F, 100.0F, this.leftClick::getValue);
    public final BooleanProperty weaponOnly = new BooleanProperty("Weapon Only", true, this.leftClick::getValue);
    public final BooleanProperty onlyWhileTargeting = new BooleanProperty("Only While Targeting", false, this.leftClick::getValue);
    public final BooleanProperty aboveCPSLeft = new BooleanProperty("Above 5 CPS Left", false, this.leftClick::getValue);

    public final BooleanProperty rightClick = new BooleanProperty("Right Click", false);
    public final FloatProperty chanceRight = new FloatProperty("Right Chance", 80.0F, 0.0F, 100.0F, this.rightClick::getValue);
    public final BooleanProperty blocksOnly = new BooleanProperty("Blocks Only", true, this.rightClick::getValue);
    public final BooleanProperty aboveCPSRight = new BooleanProperty("Above 5 CPS Right", false, this.rightClick::getValue);

    public final BooleanProperty disableInCreative = new BooleanProperty("Disable In Creative", true);

    public ClickAssist() {
        super("Click Assist", false, false, "Adds configurable extra left and right clicks while clicking manually.");
    }

    public static boolean evaluateLeftAssist(
            boolean enabled,
            float chance,
            boolean above5Cps,
            int currentCps,
            boolean weaponOnly,
            boolean holdingWeapon,
            boolean onlyWhileTargeting,
            boolean hasEntityTarget,
            double roll
    ) {
        if (!enabled || chance <= 0.0F) {
            return false;
        }
        if (above5Cps && currentCps <= 5) {
            return false;
        }
        if (weaponOnly && !holdingWeapon) {
            return false;
        }
        if (onlyWhileTargeting && !hasEntityTarget) {
            return false;
        }
        if (chance >= 100.0F) {
            return true;
        }
        return roll < chance / 100.0;
    }

    public static boolean evaluateRightAssist(
            boolean enabled,
            float chance,
            boolean above5Cps,
            int currentCps,
            boolean blocksOnly,
            boolean holdingBlock,
            double roll
    ) {
        if (!enabled || chance <= 0.0F) {
            return false;
        }
        if (above5Cps && currentCps <= 5) {
            return false;
        }
        if (blocksOnly && !holdingBlock) {
            return false;
        }
        if (chance >= 100.0F) {
            return true;
        }
        return roll < chance / 100.0;
    }

    private int getLeftCPS() {
        long currentTime = System.currentTimeMillis();
        this.leftClicks.removeIf(time -> currentTime - time > 1000L);
        return this.leftClicks.size();
    }

    private int getRightCPS() {
        long currentTime = System.currentTimeMillis();
        this.rightClicks.removeIf(time -> currentTime - time > 1000L);
        return this.rightClicks.size();
    }

    private boolean shouldDoubleClickLeft() {
        boolean above5 = this.aboveCPSLeft.getValue();
        int cps = above5 ? this.getLeftCPS() : 0;
        boolean holdingWeapon = mc.thePlayer != null && ItemUtil.isHoldingSword();
        boolean hasEntityTarget = mc.objectMouseOver != null && mc.objectMouseOver.entityHit != null;
        return evaluateLeftAssist(
                this.leftClick.getValue(),
                this.chanceLeft.getValue(),
                above5,
                cps,
                this.weaponOnly.getValue(),
                holdingWeapon,
                this.onlyWhileTargeting.getValue(),
                hasEntityTarget,
                Math.random()
        );
    }

    private boolean shouldDoubleClickRight() {
        boolean above5 = this.aboveCPSRight.getValue();
        int cps = above5 ? this.getRightCPS() : 0;
        ItemStack held = mc.thePlayer != null ? mc.thePlayer.getHeldItem() : null;
        boolean holdingBlock = held != null && held.getItem() instanceof ItemBlock;
        return evaluateRightAssist(
                this.rightClick.getValue(),
                this.chanceRight.getValue(),
                above5,
                cps,
                this.blocksOnly.getValue(),
                holdingBlock,
                Math.random()
        );
    }

    private void fixLeftButton() {
        if (this.bot != null && this.ignoreNextLeft && !Mouse.isButtonDown(0)) {
            this.bot.mouseRelease(LEFT_BUTTON_MASK);
            this.ignoreNextLeft = false;
        }
    }

    private void fixRightButton() {
        if (this.bot != null && this.ignoreNextRight && !Mouse.isButtonDown(1)) {
            this.bot.mouseRelease(RIGHT_BUTTON_MASK);
            this.ignoreNextRight = false;
        }
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() == EventType.PRE) {
            this.fixLeftButton();
            this.fixRightButton();
        }
    }

    @EventTarget(Priority.HIGH)
    public void onLeftClick(LeftClickMouseEvent event) {
        if (mc.thePlayer == null || mc.playerController == null) {
            return;
        }

        if (mc.currentScreen != null) {
            this.fixLeftButton();
            this.fixRightButton();
            return;
        }

        if (this.disableInCreative.getValue() && mc.playerController.getCurrentGameType() == GameType.CREATIVE) {
            return;
        }

        if (!this.isEnabled() || event.isCancelled()) {
            return;
        }

        if (this.ignoreNextLeft) {
            this.ignoreNextLeft = false;
            return;
        }

        if (this.aboveCPSLeft.getValue()) {
            this.leftClicks.add(System.currentTimeMillis());
        }

        if (this.bot != null && this.shouldDoubleClickLeft()) {
            this.bot.mouseRelease(LEFT_BUTTON_MASK);
            this.bot.mousePress(LEFT_BUTTON_MASK);
            this.ignoreNextLeft = true;
        }
    }

    @EventTarget(Priority.HIGH)
    public void onRightClick(RightClickMouseEvent event) {
        if (mc.thePlayer == null || mc.playerController == null) {
            return;
        }

        if (mc.currentScreen != null) {
            this.fixLeftButton();
            this.fixRightButton();
            return;
        }

        if (this.disableInCreative.getValue() && mc.playerController.getCurrentGameType() == GameType.CREATIVE) {
            return;
        }

        if (!this.isEnabled() || event.isCancelled()) {
            return;
        }

        if (this.ignoreNextRight) {
            this.ignoreNextRight = false;
            return;
        }

        if (this.aboveCPSRight.getValue()) {
            this.rightClicks.add(System.currentTimeMillis());
        }

        if (this.bot != null && this.shouldDoubleClickRight()) {
            this.bot.mouseRelease(RIGHT_BUTTON_MASK);
            this.bot.mousePress(RIGHT_BUTTON_MASK);
            this.ignoreNextRight = true;
        }
    }

    @Override
    public void onEnabled() {
        this.ignoreNextLeft = false;
        this.ignoreNextRight = false;
        this.leftClicks.clear();
        this.rightClicks.clear();
        try {
            this.bot = new Robot();
        } catch (AWTException e) {
            this.bot = null;
            this.setEnabled(false);
        }
    }

    @Override
    public void onDisabled() {
        this.fixLeftButton();
        this.fixRightButton();
        this.ignoreNextLeft = false;
        this.ignoreNextRight = false;
        this.leftClicks.clear();
        this.rightClicks.clear();
        this.bot = null;
    }
}
