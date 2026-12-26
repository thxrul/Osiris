package myau.module.modules;

import myau.config.AnimationConfig;
import myau.config.AnimationMode;
import myau.module.Module;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;

/**
 * Animations Module
 * Original logic by syuto/animations-1.6, integrated into Uzi
 */
public class Animations extends Module {

    private static final String[] MODES = new String[]{"Vanilla", "Exhibition", "ETB", "Sigma", "Dortware", "Plain",
            "Spin", "Avatar", "Swong", "Swang", "Swank", "Styles",
            "Nudge", "Punch", "Jigsaw", "Slide",
            "Swing", "Old", "Push", "Dash", "Slash", "Scale", "Swonk", "Stella",
            "Small", "Edit", "Rhys", "Stab", "Float", "Remix", "Xiv", "Winter",
            "Yamato", "Slide Swing", "Small Push", "Reverse", "Invent", "Leaked",
            "Aqua", "Astro", "Fadeaway", "Astolfo", "Astolfo Spin", "Moon",
            "Moon Push", "Smooth", "Tap 1", "Tap 2", "Sigma 3", "Sigma 4",
            "1.8"};

    public final ModeProperty mode = new ModeProperty("Mode", 0, MODES);
    public final ModeProperty render = new ModeProperty("Render", 1, new String[]{"Blocking", "Always"});

    public final IntProperty scale = new IntProperty("Scale", 100, 50, 150);
    public final FloatProperty itemSize = new FloatProperty("Item Size", 0.0F, -0.5F, 0.5F);
    public final FloatProperty blockPosX = new FloatProperty("Block Pos X", 0.0F, -1.0F, 1.0F);
    public final FloatProperty blockPosY = new FloatProperty("Block Pos Y", 0.0F, -1.0F, 1.0F);
    public final FloatProperty blockPosZ = new FloatProperty("Block Pos Z", 0.0F, -1.0F, 1.0F);
    public final IntProperty swingSpeed = new IntProperty("Swing Speed", 0, 0, 100);

    public Animations() {
        super("Animations", true, false, "Customizes player animations like swinging and blocking.");
    }

    @Override
    public void onEnabled() {
        syncConfig();
    }

    @Override
    public void onDisabled() {
        AnimationConfig.setEnabled(false);
    }

    private void syncConfig() {
        AnimationConfig.setEnabled(true);
        AnimationMode[] modes = AnimationMode.values();
        if (mode.getValue() < modes.length) {
            AnimationConfig.setMode(modes[mode.getValue()]);
        }
        AnimationConfig.setRenderMode(render.getValue());
        AnimationConfig.setScale(scale.getValue());
        AnimationConfig.setItemSize(itemSize.getValue());
        AnimationConfig.setBlockPosX(blockPosX.getValue());
        AnimationConfig.setBlockPosY(blockPosY.getValue());
        AnimationConfig.setBlockPosZ(blockPosZ.getValue());
        AnimationConfig.setSwingSpeed(swingSpeed.getValue());
    }

    public void onUpdate() {
        if (this.isEnabled()) {
            syncConfig();
        }
    }

    @Override
    public String[] getSuffix() {
        String modeName = mode.getModeString();
        return new String[]{modeName.isEmpty() ? "?" : modeName};
    }
}
