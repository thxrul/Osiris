package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.PickEvent;
import myau.events.RaytraceEvent;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.PercentProperty;
import net.minecraft.client.Minecraft;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Random;

/**
 * Upgraded Reach adding Only While Sprinting, Disable In Water, and Vertical Check
 * adapted from osiris_bestof/reach.
 */
public class Reach extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final DecimalFormat df = new DecimalFormat("0.0#", new DecimalFormatSymbols(Locale.US));
    private final Random theRandom = new Random();
    private boolean expanding = true;

    public final FloatProperty range = new FloatProperty("Range", 3.1F, 3.0F, 6.0F);
    public final PercentProperty chance = new PercentProperty("Chance", 100);
    public final BooleanProperty onlyWhileSprinting = new BooleanProperty("Only Sprinting", false);
    public final BooleanProperty disableInWater = new BooleanProperty("Disable In Water", false);
    public final BooleanProperty verticalCheck = new BooleanProperty("Vertical Check", false);

    public Reach() {
        super("Reach", false, false, "Extends attack reach distance with configurable safety checks.");
    }

    private boolean isAllowed() {
        if (mc.thePlayer == null) {
            return this.expanding;
        }
        if (this.disableInWater.getValue() && (mc.thePlayer.isInWater() || mc.thePlayer.isInLava())) {
            return false;
        }
        if (this.onlyWhileSprinting.getValue() && !mc.thePlayer.isSprinting()) {
            return false;
        }
        if (this.verticalCheck.getValue() && mc.objectMouseOver != null && mc.objectMouseOver.entityHit != null) {
            double dy = Math.abs(mc.objectMouseOver.entityHit.posY - mc.thePlayer.posY);
            if (dy > 0.25) {
                return false;
            }
        }
        return this.expanding;
    }

    @EventTarget
    public void onPick(PickEvent event) {
        if (this.isEnabled() && isAllowed()) {
            event.setRange(this.range.getValue().doubleValue());
        }
    }

    @EventTarget
    public void onRaytrace(RaytraceEvent event) {
        if (this.isEnabled() && isAllowed()) {
            event.setRange(Math.max(event.getRange(), this.range.getValue().doubleValue() + 0.5));
        }
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (this.isEnabled() && event.getType() == EventType.PRE) {
            this.expanding = this.theRandom.nextDouble() <= (double) this.chance.getValue() / 100.0;
        }
    }

    @Override
    public String[] getSuffix() {
        return new String[]{df.format(this.range.getValue())};
    }
}
