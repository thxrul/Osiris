package myau.ui.impl.clickgui.minimal;

import myau.Myau;
import myau.module.modules.ClickGUIModule;
import myau.util.font.FontManager;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.Display;

import java.awt.Color;
import java.util.Locale;

public final class MinimalTheme {
    public static final int DEFAULT_ACCENT = 0xFFE87454;
    public static final int WINDOW_BG_BLUR = 0xDE101017;
    public static final int WINDOW_BG_SOLID = 0xF2101017;
    public static final int WINDOW_BORDER = 0x18FFFFFF;
    public static final int RAIL_BG = 0xB80B0B11;
    public static final int RAIL_BORDER = 0x10FFFFFF;
    public static final int CARD_BG_DISABLED = 0x8C12121B;
    public static final int CARD_BG_ENABLED = 0xB814131D;
    public static final int CARD_BORDER_DISABLED = 0x0EFFFFFF;
    public static final int DIVIDER = 0x10FFFFFF;
    public static final int TEXT_PRIMARY = 0xFFF0F0F5;
    public static final int TEXT_SECONDARY = 0xFFD4D4DF;
    public static final int TEXT_DISABLED = 0xFF4F4F5D;
    public static final int ICON_INACTIVE = 0xFF4A4A58;
    public static final int POPOVER_BG = 0xF412121B;
    public static final int CONTROL_BG = 0xCC0D0D14;

    private static boolean fontsReady = false;
    private static boolean useMinecraftFont = false;
    private static myau.util.font.msdf.MsdfFont activeMsdfFont = null;
    private static float activeMsdfSize = 9.0f;
    private static int lastFontDisplayW = -1;
    private static int lastFontDisplayH = -1;
    private static int lastFontGuiScale = -1;
    private static int lastFontIndex = -1;
    private static long lastFontFailMs = 0L;

    // AstolfoVisuals exact palette extracted from ClickGuiScreen / ModuleButton / ArrayListManager / CustomHotbarManager
    public static final int ASTOLFO_WINDOW_BG_BLUR = 0xDC0A0A0E;
    public static final int ASTOLFO_WINDOW_BG_SOLID = 0xF80E0E12;
    public static final int ASTOLFO_WINDOW_BORDER = 0x32FFFFFF;
    public static final int ASTOLFO_RAIL_BG = 0xF2121218;
    public static final int ASTOLFO_RAIL_BORDER = 0xFF262630;
    public static final int ASTOLFO_CARD_BG_DISABLED = 0xEE0A0A0E;
    public static final int ASTOLFO_CARD_BG_ENABLED = 0xFA14141A;
    public static final int ASTOLFO_CONTROL_BG = 0xEE101016;
    public static final int ASTOLFO_POPOVER_BG = 0xF50E0E14;
    public static final int ASTOLFO_TEXT_PRIMARY = 0xFFD7D7E6;
    public static final int ASTOLFO_TEXT_SECONDARY = 0xFF828291;
    public static final int ASTOLFO_TEXT_DISABLED = 0xFF555569;
    public static final int ASTOLFO_ICON_INACTIVE = 0xFF6E6E7D;

    // Vape v4.21 palette extracted from gg.vape.ui.theme.ThemeColors
    public static final int VAPE_WINDOW_BG_BLUR = 0xEA141414;
    public static final int VAPE_WINDOW_BG_SOLID = 0xFA141414;
    public static final int VAPE_WINDOW_BORDER = 0xFF363536;
    public static final int VAPE_RAIL_BG = 0xFA1A191A;
    public static final int VAPE_RAIL_BORDER = 0xFF363536;
    public static final int VAPE_CARD_BG_DISABLED = 0xF51F1E1F;
    public static final int VAPE_CARD_BG_ENABLED = 0xFA252426;
    public static final int VAPE_CONTROL_BG = 0xFF282728;
    public static final int VAPE_POPOVER_BG = 0xFA1A191A;
    public static final int VAPE_TEXT_PRIMARY = 0xFFD1D1D1;
    public static final int VAPE_TEXT_SECONDARY = 0xFFADADAD;
    public static final int VAPE_TEXT_DISABLED = 0xFF7A7A7A;
    public static final int VAPE_ICON_INACTIVE = 0xFF7A7A7A;

    // Rise 6.9.5 palette extracted from com.alan.clients.ui.click.standard.UIColors
    public static final int RISE_WINDOW_BG_BLUR = 0xE6171A21;
    public static final int RISE_WINDOW_BG_SOLID = 0xFE171A21;
    public static final int RISE_WINDOW_BORDER = 0x1EFFFFFF;
    public static final int RISE_RAIL_BG = 0xF5121419;
    public static final int RISE_RAIL_BORDER = 0x14FFFFFF;
    public static final int RISE_CARD_BG_DISABLED = 0xD91B1F28;
    public static final int RISE_CARD_BG_ENABLED = 0xF0222733;
    public static final int RISE_CONTROL_BG = 0xE6121419;
    public static final int RISE_POPOVER_BG = 0xFA171A21;
    public static final int RISE_TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int RISE_TEXT_SECONDARY = 0xDCFFFFFF;
    public static final int RISE_TEXT_DISABLED = 0x82FFFFFF;
    public static final int RISE_ICON_INACTIVE = 0x82FFFFFF;

    private MinimalTheme() {
    }

    public static boolean isAstolfo() {
        ClickGUIModule gui = guiModule();
        return gui != null && gui.isAstolfoVisuals();
    }

    public static boolean isVape() {
        ClickGUIModule gui = guiModule();
        return gui != null && gui.isVapeVisuals();
    }

    public static boolean isRise() {
        ClickGUIModule gui = guiModule();
        return gui != null && gui.isRiseVisuals();
    }

    public static boolean hasLabeledSidebar() {
        return isAstolfo() || isVape() || isRise();
    }

    /** Background color for a Render module card/overlay given resolved style (0=Osiris, 1=Hades, 2=Vape, 3=Rise). */
    public static int styleCardBg(int style, boolean active) {
        if (style == 2) return active ? VAPE_CARD_BG_ENABLED : VAPE_CARD_BG_DISABLED;
        if (style == 3) return active ? RISE_CARD_BG_ENABLED : RISE_CARD_BG_DISABLED;
        if (style == 1) return active ? ASTOLFO_CARD_BG_ENABLED : ASTOLFO_CARD_BG_DISABLED;
        return active ? CARD_BG_ENABLED : CARD_BG_DISABLED;
    }

    /** Border color for a Render module card/overlay given resolved style (0=Osiris, 1=Hades, 2=Vape, 3=Rise). */
    public static int styleBorder(int style, int accent, boolean active) {
        if (style == 2) return active ? withAlpha(accent, 0.72f) : VAPE_WINDOW_BORDER;
        if (style == 3) return active ? withAlpha(accent, 0.48f) : RISE_WINDOW_BORDER;
        if (style == 1) return active ? withAlpha(accent, 0.55f) : ASTOLFO_WINDOW_BORDER;
        return active ? withAlpha(accent, 0.45f) : WINDOW_BORDER;
    }

    /** Corner radius for a Render module card/overlay given resolved style (0=Osiris, 1=Hades, 2=Vape, 3=Rise). */
    public static float styleRadius(int style) {
        if (style == 2) return 3.5f;
        if (style == 3) return 6f;
        if (style == 1) return 7f;
        return 8f;
    }

    /** Primary text color for a Render module given resolved style (0=Osiris, 1=Hades, 2=Vape, 3=Rise). */
    public static int styleTextPrimary(int style) {
        if (style == 2) return VAPE_TEXT_PRIMARY;
        if (style == 3) return RISE_TEXT_PRIMARY;
        if (style == 1) return ASTOLFO_TEXT_PRIMARY;
        return TEXT_PRIMARY;
    }

    /** Accent color for a Render module given resolved style (0=Osiris, 1=Hades, 2=Vape, 3=Rise). */
    public static int styleAccent(int style, long timeMs, int index) {
        int base = resolveTargetAccent();
        return style == 1 ? astolfoGradient(base, timeMs, index) : base;
    }

    public static boolean isMinecraftFont() {
        return useMinecraftFont;
    }

    public static boolean isMsdfFont() {
        return activeMsdfFont != null;
    }

    public static int windowBg(boolean glass) {
        if (isVape()) {
            return glass ? VAPE_WINDOW_BG_BLUR : VAPE_WINDOW_BG_SOLID;
        }
        if (isRise()) {
            return glass ? RISE_WINDOW_BG_BLUR : RISE_WINDOW_BG_SOLID;
        }
        if (isAstolfo()) {
            return glass ? ASTOLFO_WINDOW_BG_BLUR : ASTOLFO_WINDOW_BG_SOLID;
        }
        return glass ? WINDOW_BG_BLUR : WINDOW_BG_SOLID;
    }

    public static int windowBorder() {
        if (isVape()) return VAPE_WINDOW_BORDER;
        if (isRise()) return RISE_WINDOW_BORDER;
        return isAstolfo() ? ASTOLFO_WINDOW_BORDER : WINDOW_BORDER;
    }

    public static int railBg() {
        if (isVape()) return VAPE_RAIL_BG;
        if (isRise()) return RISE_RAIL_BG;
        return isAstolfo() ? ASTOLFO_RAIL_BG : RAIL_BG;
    }

    public static int railBorder() {
        if (isVape()) return VAPE_RAIL_BORDER;
        if (isRise()) return RISE_RAIL_BORDER;
        return isAstolfo() ? ASTOLFO_RAIL_BORDER : RAIL_BORDER;
    }

    public static int cardBg(boolean enabled) {
        if (isVape()) {
            return enabled ? VAPE_CARD_BG_ENABLED : VAPE_CARD_BG_DISABLED;
        }
        if (isRise()) {
            return enabled ? RISE_CARD_BG_ENABLED : RISE_CARD_BG_DISABLED;
        }
        if (isAstolfo()) {
            return enabled ? ASTOLFO_CARD_BG_ENABLED : ASTOLFO_CARD_BG_DISABLED;
        }
        return enabled ? CARD_BG_ENABLED : CARD_BG_DISABLED;
    }

    public static int controlBg() {
        if (isVape()) return VAPE_CONTROL_BG;
        if (isRise()) return RISE_CONTROL_BG;
        return isAstolfo() ? ASTOLFO_CONTROL_BG : CONTROL_BG;
    }

    public static int popoverBg() {
        if (isVape()) return VAPE_POPOVER_BG;
        if (isRise()) return RISE_POPOVER_BG;
        return isAstolfo() ? ASTOLFO_POPOVER_BG : POPOVER_BG;
    }

    public static int textPrimary() {
        if (isVape()) return VAPE_TEXT_PRIMARY;
        if (isRise()) return RISE_TEXT_PRIMARY;
        return isAstolfo() ? ASTOLFO_TEXT_PRIMARY : TEXT_PRIMARY;
    }

    public static int textSecondary() {
        if (isVape()) return VAPE_TEXT_SECONDARY;
        if (isRise()) return RISE_TEXT_SECONDARY;
        return isAstolfo() ? ASTOLFO_TEXT_SECONDARY : TEXT_SECONDARY;
    }

    public static int textDisabled() {
        if (isVape()) return VAPE_TEXT_DISABLED;
        if (isRise()) return RISE_TEXT_DISABLED;
        return isAstolfo() ? ASTOLFO_TEXT_DISABLED : TEXT_DISABLED;
    }

    public static int iconInactive() {
        if (isVape()) return VAPE_ICON_INACTIVE;
        if (isRise()) return RISE_ICON_INACTIVE;
        return isAstolfo() ? ASTOLFO_ICON_INACTIVE : ICON_INACTIVE;
    }

    public static float panelRadius() {
        if (isVape()) return 5f;
        if (isRise()) return 7f;
        return isAstolfo() ? 10f : 12f;
    }

    public static float cardRadius() {
        if (isVape()) return 4f;
        if (isRise()) return 6f;
        return isAstolfo() ? 7f : 8f;
    }

    public static float controlRadius() {
        if (isVape()) return 3f;
        if (isRise()) return 5f;
        return isAstolfo() ? 4f : 6f;
    }

    /** Two-stop flowing gradient modeled on AstolfoVisuals' ThemeManager.getThemedColor(index). */
    public static int astolfoGradient(int accentRgb, long timeMs, int index) {
        int base = 0xFF000000 | (accentRgb & 0xFFFFFF);
        float[] hsv = rgbToHsv(base);
        int second = hsvToRgb(hsv[0] + 0.085f, Math.min(1f, hsv[1] * 0.9f), Math.min(1f, hsv[2] * 1.05f));
        float wave = 0.5f + 0.5f * (float) Math.sin((timeMs * 0.0024) - (index * 0.42));
        return blend(base, second, wave);
    }

    public static int withAlpha(int argb, float alpha) {
        float clamped = clamp01(alpha);
        int a = Math.round(clamped * 255f);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int lighten(int rgb, float amount) {
        float t = clamp01(amount);
        int a = rgb & 0xFF000000;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r = Math.round(r + (255 - r) * t);
        g = Math.round(g + (255 - g) * t);
        b = Math.round(b + (255 - b) * t);
        return a | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static int darken(int rgb, float amount) {
        float t = 1f - clamp01(amount);
        int a = rgb & 0xFF000000;
        int r = Math.round(((rgb >> 16) & 0xFF) * t);
        int g = Math.round(((rgb >> 8) & 0xFF) * t);
        int b = Math.round((rgb & 0xFF) * t);
        return a | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static int blend(int c1, int c2, float t) {
        float f = clamp01(t);
        int a1 = (c1 >>> 24) & 0xFF;
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF;
        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * f);
        int r = Math.round(r1 + (r2 - r1) * f);
        int g = Math.round(g1 + (g2 - g1) * f);
        int b = Math.round(b1 + (b2 - b1) * f);
        return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static int hsvToRgb(float h, float s, float v) {
        float wrappedH = h - (float) Math.floor(h);
        float clampedS = clamp01(s);
        float clampedV = clamp01(v);
        return 0xFF000000 | (Color.HSBtoRGB(wrappedH, clampedS, clampedV) & 0xFFFFFF);
    }

    public static float[] rgbToHsv(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return Color.RGBtoHSB(r, g, b, null);
    }

    public static String formatHex(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
    }

    public static Integer parseHex(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.trim();
        if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1).trim();
        }
        if (cleaned.length() != 6) {
            return null;
        }
        for (int i = 0; i < 6; i++) {
            char c = cleaned.charAt(i);
            boolean valid = (c >= '0' && c <= '9')
                    || (c >= 'a' && c <= 'f')
                    || (c >= 'A' && c <= 'F');
            if (!valid) {
                return null;
            }
        }
        try {
            return Integer.parseInt(cleaned, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static int resolveTargetAccent() {
        ClickGUIModule gui = guiModule();
        return gui != null ? gui.getAccentRgb() : DEFAULT_ACCENT;
    }

    public static ClickGUIModule guiModule() {
        if (Myau.moduleManager == null) {
            return null;
        }
        try {
            Object module = Myau.moduleManager.getModule("ClickGUI");
            return module instanceof ClickGUIModule ? (ClickGUIModule) module : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // FontManager's static initializer touches GL and ScaledResolution, so never reference it until fontsReady.
    public static void markFontsReady() {
        try {
            if (!Display.isCreated()) {
                return;
            }
            ClickGUIModule gui = guiModule();
            int fontIdx = gui != null ? gui.getFontIndex() : 0;
            String spec = ClickGUIModule.FONT_FILES[fontIdx];
            boolean mcFont = spec == null;
            boolean msdf = spec != null && spec.startsWith("msdf:");

            Minecraft mc = Minecraft.getMinecraft();
            int dw = mc != null ? mc.displayWidth : Display.getWidth();
            int dh = mc != null ? mc.displayHeight : Display.getHeight();
            int gs = (mc != null && mc.gameSettings != null) ? mc.gameSettings.guiScale : -1;

            if (fontsReady && dw == lastFontDisplayW && dh == lastFontDisplayH && gs == lastFontGuiScale && fontIdx == lastFontIndex) {
                return;
            }
            if (!fontsReady && fontIdx == lastFontIndex && lastFontFailMs > 0L && (System.currentTimeMillis() - lastFontFailMs) < 5000L) {
                return;
            }
            FontManager.initializeFonts(fontIdx);
            if (msdf) {
                activeMsdfFont = myau.util.font.msdf.MsdfFont.get(spec.substring(5));
                useMinecraftFont = activeMsdfFont == null;
            } else {
                activeMsdfFont = null;
                useMinecraftFont = mcFont;
            }
            fontsReady = true;
            lastFontDisplayW = dw;
            lastFontDisplayH = dh;
            lastFontGuiScale = gs;
            lastFontIndex = fontIdx;
            lastFontFailMs = 0L;
        } catch (Throwable ignored) {
            fontsReady = false;
            activeMsdfFont = null;
            lastFontFailMs = System.currentTimeMillis();
        }
    }

    public static FontRenderer titleFont() {
        activeMsdfSize = 10.5f;
        return (fontsReady && !useMinecraftFont && activeMsdfFont == null) ? FontManager.productSans18 : null;
    }

    public static FontRenderer bodyFont() {
        activeMsdfSize = 9.0f;
        return (fontsReady && !useMinecraftFont && activeMsdfFont == null) ? FontManager.productSans16 : null;
    }

    public static FontRenderer smallFont() {
        activeMsdfSize = 7.4f;
        return (fontsReady && !useMinecraftFont && activeMsdfFont == null) ? FontManager.productSans12 : null;
    }

    public static FontRenderer descriptionFont() {
        activeMsdfSize = 11.5f;
        return (fontsReady && !useMinecraftFont && activeMsdfFont == null) ? FontManager.productSans20 : null;
    }

    public static float textWidth(FontRenderer font, String text) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        if (activeMsdfFont != null && isDisplayReady()) {
            return activeMsdfFont.getStringWidth(text, activeMsdfSize);
        }
        if (useMinecraftFont && isDisplayReady()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.fontRendererObj != null) {
                return mc.fontRendererObj.getStringWidth(text);
            }
        }
        if (!fontsReady || font == null) {
            return text.length() * 5.5f;
        }
        return (float) font.getStringWidth(text);
    }

    public static float textHeight(FontRenderer font) {
        if (activeMsdfFont != null && isDisplayReady()) {
            return activeMsdfFont.getHeight(activeMsdfSize);
        }
        if (useMinecraftFont && isDisplayReady()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.fontRendererObj != null) {
                return mc.fontRendererObj.FONT_HEIGHT;
            }
        }
        if (!fontsReady || font == null) {
            return 10f;
        }
        return (float) font.getHeight();
    }

    public static void drawText(FontRenderer font, String text, float x, float y, int color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (activeMsdfFont != null && isDisplayReady()) {
            activeMsdfFont.drawString(text, x, y, activeMsdfSize, color);
        } else if (!useMinecraftFont && fontsReady && font != null) {
            font.drawString(text, x, y, color);
        } else if (isDisplayReady()) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.fontRendererObj != null) {
                mc.fontRendererObj.drawString(text, x, y, color, false);
            }
        }
    }

    public static String fit(FontRenderer font, String text, float maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0f) {
            return "";
        }
        if (textWidth(font, text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        float ellipsisWidth = textWidth(font, ellipsis);
        if (ellipsisWidth > maxWidth) {
            return "";
        }
        int len = text.length();
        while (len > 0 && textWidth(font, text.substring(0, len)) + ellipsisWidth > maxWidth) {
            len--;
        }
        return len <= 0 ? ellipsis : text.substring(0, len) + ellipsis;
    }

    private static boolean isDisplayReady() {
        try {
            return Display.isCreated();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private static int clamp255(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
