package myau.module.modules;

import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.ui.impl.clickgui.minimal.MinimalClickGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

import java.awt.*;

public class ClickGUIModule extends Module {
    private boolean switchingGuiStyle;

    // ── Color palette (parallel arrays) ──
    public static final int[] COLORS = {
            0xFFE87454, // Coral
            0xFF4FC3F7, // Sky Blue
            0xFF81C784, // Green
            0xFFFF8A65, // Orange
            0xFFBA68C8, // Purple
            0xFFFFD54F, // Yellow
            0xFFFF6B6B, // Red
            0xFF4DB6AC, // Teal
            0xFFFFFFFF, // White
    };
    public static final String[] COLOR_NAMES = {
            "Coral", "Sky Blue", "Green", "Orange", "Purple", "Yellow", "Red", "Teal", "White"
    };

    public static final String[] FONT_NAMES = {
            "Product Sans",
            "Product Sans Medium",
            "Nunito",
            "Tenacity",
            "Tenacity Bold",
            "SF Pro",
            "Proxima",
            "Proxima Bold",
            "Poppins",
            "MSDF Regular",
            "MSDF Medium",
            "MSDF Semibold",
            "MSDF Bold",
            "MSDF RoundBold",
            "MSDF Biko",
            "Minecraft"
    };
    public static final String[] FONT_FILES = {
            "product_sans_regular.ttf",
            "product_sans_medium.ttf",
            "nunito.ttf",
            "tenacity.ttf",
            "tenacity-bold.ttf",
            "San-Francisco-Pro-Fonts.ttf",
            "proxima.ttf",
            "proximabd.ttf",
            "poppins_rg.ttf",
            "msdf:regular",
            "msdf:medium",
            "msdf:semibold",
            "msdf:bold",
            "msdf:roundbold",
            "msdf:biko",
            null
    };

    public ModeProperty uiTheme = new ModeProperty("UI Theme", 0, new String[]{"Osiris", "Hades", "Vape", "Rise"});
    public ModeProperty font = new ModeProperty("Font", 0, FONT_NAMES);
    public ModeProperty accentColor = new ModeProperty("Color", 0, COLOR_NAMES);
    public ModeProperty accentMode = new ModeProperty("Accent Mode", 0, new String[]{"Preset", "Custom", "Rainbow"});
    public ColorProperty customAccent = new ColorProperty("Custom Accent", 0xE87454, () -> this.accentMode.getValue() == 1);
    public BooleanProperty saveGuiState = new BooleanProperty("Save GUI State", true);
    public BooleanProperty shadow = new BooleanProperty("Shadow", true);
    public BooleanProperty glass = new BooleanProperty("Glass", true);

    public IntProperty windowWidth = new IntProperty("Window Width", 600, 300, 1200);
    public IntProperty windowHeight = new IntProperty("Window Height", 400, 200, 800);
    public FloatProperty cornerRadius = new FloatProperty("Corner Radius", 8.0f, 0.0f, 20.0f);

    public boolean isAstolfoVisuals() {
        return this.uiTheme.getValue() == 1;
    }

    public boolean isVapeVisuals() {
        return this.uiTheme.getValue() == 2;
    }

    public boolean isRiseVisuals() {
        return this.uiTheme.getValue() == 3;
    }

    public int getFontIndex() {
        int idx = this.font.getValue();
        if (idx < 0 || idx >= FONT_NAMES.length) {
            return 0;
        }
        return idx;
    }

    public Color getAccentColor() {
        return new Color(getAccentRgb(), true);
    }

    public int getAccentRgb() {
        int mode = accentMode.getValue();
        if (mode == 2) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            return 0xFF000000 | (Color.HSBtoRGB(hue, 0.72f, 0.96f) & 0xFFFFFF);
        }
        if (mode == 1) {
            Integer custom = customAccent.getValue();
            int rgb = custom != null ? custom : 0xE87454;
            return 0xFF000000 | (rgb & 0xFFFFFF);
        }
        int idx = accentColor.getValue();
        if (idx < 0 || idx >= COLORS.length) idx = 0;
        return 0xFF000000 | (COLORS[idx] & 0xFFFFFF);
    }

    public void setPresetAccent(int index) {
        int clamped = Math.max(0, Math.min(COLORS.length - 1, index));
        accentMode.setValue(0);
        accentColor.setValue(clamped);
    }

    public void setCustomAccentRgb(int rgb) {
        accentMode.setValue(1);
        customAccent.setValue(rgb & 0xFFFFFF);
    }

    public void setRainbowAccent(boolean enabled) {
        if (enabled) {
            accentMode.setValue(2);
        } else if (accentMode.getValue() == 2) {
            accentMode.setValue(0);
        }
    }

    public boolean isRainbowAccent() {
        return accentMode.getValue() == 2;
    }

    public boolean isCustomAccent() {
        return accentMode.getValue() == 1;
    }

    public ClickGUIModule() {
        super("ClickGUI", false);
        setKey(Keyboard.KEY_RSHIFT);
    }

    public void openSelectedGui() {
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen screen = getSelectedGui();
        this.switchingGuiStyle = isClickGuiScreen(mc.currentScreen);
        try {
            mc.displayGuiScreen(screen);
        } finally {
            this.switchingGuiStyle = false;
        }
    }

    public boolean isSwitchingGuiStyle() {
        return switchingGuiStyle;
    }

    private boolean isClickGuiScreen(GuiScreen screen) {
        return screen instanceof MinimalClickGui
                || screen instanceof myau.ui.impl.clickgui.minimal.VapeClickGui
                || screen instanceof myau.ui.impl.clickgui.minimal.RiseClickGui;
    }

    public GuiScreen getSelectedGui() {
        if (isVapeVisuals()) {
            return myau.ui.impl.clickgui.minimal.VapeClickGui.getInstance();
        }
        if (isRiseVisuals()) {
            return myau.ui.impl.clickgui.minimal.RiseClickGui.getInstance();
        }
        return MinimalClickGui.getInstance();
    }

    @Override
    public void onEnabled() {
        super.onEnabled();
        if (Minecraft.getMinecraft().theWorld == null) {
            this.setEnabled(false);
            return;
        }
        openSelectedGui();
    }

    @Override
    public void onDisabled() {
        super.onDisabled();
        Minecraft.getMinecraft().displayGuiScreen(null);
        if (Minecraft.getMinecraft().currentScreen == null) {
            Minecraft.getMinecraft().setIngameFocus();
        }
    }
}
