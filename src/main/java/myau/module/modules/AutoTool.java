package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.util.ItemUtil;
import myau.util.KeyBindUtil;
import myau.util.TimerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;

/**
 * Upgraded AutoTool adding best-weapon switching, instant weapon swap, and
 * configurable swap-back delay adapted from osiris_bestof/auto_tool.
 */
public class AutoTool extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private int currentToolSlot = -1;
    private int previousSlot = -1;
    private int tickDelayCounter = 0;
    private final TimerUtil swapBackTimer = new TimerUtil();
    private boolean swapBackPending = false;

    public final IntProperty switchDelay = new IntProperty("Delay", 0, 0, 5);
    public final BooleanProperty swapWeapon = new BooleanProperty("Swap Weapon", true);
    public final BooleanProperty instantWeaponSwap = new BooleanProperty("Instant Weapon", true);
    public final BooleanProperty switchBack = new BooleanProperty("Switch Back", true);
    public final IntProperty switchBackDelay = new IntProperty("Back Delay", 100, 0, 1000);
    public final BooleanProperty sneakOnly = new BooleanProperty("Sneak Only", false);

    public AutoTool() {
        super("AutoTool", false, false, "Automatically swaps to the best tool for blocks or strongest weapon for entities.");
    }

    public boolean isKillAura() {
        return false;
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || event.getType() != EventType.PRE || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (this.currentToolSlot != -1 && this.currentToolSlot != mc.thePlayer.inventory.currentItem) {
            this.currentToolSlot = -1;
            this.previousSlot = -1;
            this.swapBackPending = false;
        }

        boolean attacking = mc.gameSettings.keyBindAttack.isKeyDown()
                && !mc.thePlayer.isUsingItem()
                && !isKillAura()
                && mc.currentScreen == null;
        boolean sneakOk = !this.sneakOnly.getValue() || KeyBindUtil.isKeyDown(mc.gameSettings.keyBindSneak.getKeyCode());

        int targetSlot = -1;
        boolean isEntitySwap = false;

        if (attacking && sneakOk && mc.objectMouseOver != null) {
            if (mc.objectMouseOver.typeOfHit == MovingObjectType.BLOCK && mc.objectMouseOver.getBlockPos() != null) {
                targetSlot = ItemUtil.findInventorySlot(
                        mc.thePlayer.inventory.currentItem,
                        mc.theWorld.getBlockState(mc.objectMouseOver.getBlockPos()).getBlock()
                );
            } else if (mc.objectMouseOver.typeOfHit == MovingObjectType.ENTITY && this.swapWeapon.getValue()) {
                int bestWeapon = findBestWeaponSlot();
                if (bestWeapon != -1) {
                    targetSlot = bestWeapon;
                    isEntitySwap = true;
                }
            }
        }

        if (targetSlot != -1) {
            this.swapBackPending = false;
            boolean ready = (isEntitySwap && this.instantWeaponSwap.getValue())
                    || this.tickDelayCounter >= this.switchDelay.getValue();
            if (ready && mc.thePlayer.inventory.currentItem != targetSlot) {
                if (this.previousSlot == -1) {
                    this.previousSlot = mc.thePlayer.inventory.currentItem;
                }
                mc.thePlayer.inventory.currentItem = this.currentToolSlot = targetSlot;
            }
            this.tickDelayCounter++;
        } else {
            this.tickDelayCounter = 0;
            if (this.switchBack.getValue() && this.previousSlot != -1) {
                if (!this.swapBackPending) {
                    this.swapBackPending = true;
                    this.swapBackTimer.reset();
                }
                if (this.swapBackTimer.hasTimeElapsed(this.switchBackDelay.getValue())) {
                    mc.thePlayer.inventory.currentItem = this.previousSlot;
                    this.currentToolSlot = -1;
                    this.previousSlot = -1;
                    this.swapBackPending = false;
                }
            } else {
                this.currentToolSlot = -1;
                this.previousSlot = -1;
                this.swapBackPending = false;
            }
        }
    }

    private int findBestWeaponSlot() {
        int bestSlot = -1;
        double bestScore = -1.0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(i);
            if (stack == null || stack.getItem() == null) continue;
            Item item = stack.getItem();
            if (!(item instanceof ItemSword) && !(item instanceof ItemAxe)) continue;
            double score = ItemUtil.getAttackBonus(stack);
            if (item instanceof ItemSword) {
                score += 0.01;
            }
            if (score > bestScore) {
                bestScore = score;
                bestSlot = i;
            }
        }
        return bestSlot;
    }

    @Override
    public void onDisabled() {
        this.currentToolSlot = -1;
        this.previousSlot = -1;
        this.tickDelayCounter = 0;
        this.swapBackPending = false;
    }
}
