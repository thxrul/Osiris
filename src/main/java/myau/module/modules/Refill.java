package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.util.TimerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Upgraded Refill adding Both mode, Vertical column-by-column refill order,
 * Scatter (shuffled) refill order, and fixing the hotbar-full check (slots 0..8 only).
 */
public class Refill extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    public final IntProperty delay = new IntProperty("Delay", 1, 0, 20);
    public final ModeProperty mode = new ModeProperty("Mode", 1, new String[]{"Soup", "Pot", "Both"});
    public final BooleanProperty vertical = new BooleanProperty("Vertical", false);
    public final BooleanProperty scatter = new BooleanProperty("Scatter", false);
    private final TimerUtil time = new TimerUtil();

    public Refill() {
        super("Refill", false, false, "Refills your hotbar with soups and/or healing potions while in inventory.");
    }

    @EventTarget
    public void onUpdate(TickEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || event.getType() != EventType.PRE) {
            return;
        }
        if (!(mc.currentScreen instanceof GuiInventory)) {
            return;
        }
        if (isHotbarFull() || !this.time.hasTimeElapsed(delay.getValue() * 50L)) {
            return;
        }

        List<Integer> candidates = collectCandidates();
        if (candidates.isEmpty()) {
            return;
        }
        if (this.scatter.getValue()) {
            Collections.shuffle(candidates);
        }

        int slot = candidates.get(0);
        mc.playerController.windowClick(0, slot, 0, 1, mc.thePlayer);
        this.time.reset();
    }

    private List<Integer> collectCandidates() {
        List<Integer> slots = new ArrayList<Integer>();
        if (this.vertical.getValue()) {
            for (int col = 0; col < 9; col++) {
                for (int row = 0; row < 3; row++) {
                    int idx = 9 + row * 9 + col;
                    if (matchesMode(mc.thePlayer.inventoryContainer.getSlot(idx).getStack())) {
                        slots.add(idx);
                    }
                }
            }
        } else {
            for (int i = 9; i < 36; i++) {
                if (matchesMode(mc.thePlayer.inventoryContainer.getSlot(i).getStack())) {
                    slots.add(i);
                }
            }
        }
        return slots;
    }

    private boolean matchesMode(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        Item item = stack.getItem();
        int m = mode.getValue();
        boolean isSoup = item == Items.mushroom_stew;
        boolean isPot = item == ItemPotion.getItemById(373);
        if (m == 0) return isSoup;
        if (m == 1) return isPot;
        return isSoup || isPot;
    }

    public static boolean isHotbarFull() {
        for (int i = 0; i < 9; ++i) {
            if (mc.thePlayer.inventory.getStackInSlot(i) == null) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String[] getSuffix() {
        return new String[]{this.mode.getModeString()};
    }
}
