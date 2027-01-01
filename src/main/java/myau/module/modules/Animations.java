package myau.module.modules;

import myau.Myau;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.ModeProperty;

/**
 * Clean 1.7/1.8/modern animation module modeled after Polyfrost/OverflowAnimationsV2 features.
 * When disabled, vanilla Minecraft 1.8.9 sword blocking and item rendering run 100% untouched.
 */
public class Animations extends Module {
    public final ModeProperty blockMode = new ModeProperty("Block Mode", 0, new String[]{"1.7", "Lunar", "Vanilla"});
    public final BooleanProperty oldEating = new BooleanProperty("Old Eating", true);
    public final BooleanProperty oldBow = new BooleanProperty("Old Bow", true);
    public final BooleanProperty oldRod = new BooleanProperty("Old Rod", true);
    public final BooleanProperty noEquipReset = new BooleanProperty("No Equip Reset", false);
    public final FloatProperty swingSpeed = new FloatProperty("Swing Speed", 1.0F, 0.5F, 2.0F);
    public final FloatProperty itemScale = new FloatProperty("Item Scale", 1.0F, 0.5F, 1.5F);
    public final FloatProperty offsetX = new FloatProperty("Offset X", 0.0F, -0.5F, 0.5F);
    public final FloatProperty offsetY = new FloatProperty("Offset Y", 0.0F, -0.5F, 0.5F);
    public final FloatProperty offsetZ = new FloatProperty("Offset Z", 0.0F, -0.5F, 0.5F);

    public Animations() {
        super("Animations", true, false, "Restores 1.7-style block-hitting, eating, bow, rod, and held-item positioning.");
    }

    public static Animations getInstance() {
        if (Myau.moduleManager == null) {
            return null;
        }
        Module m = Myau.moduleManager.modules.get(Animations.class);
        return m instanceof Animations ? (Animations) m : null;
    }

    @Override
    public String[] getSuffix() {
        return new String[]{this.blockMode.getModeString()};
    }
}
