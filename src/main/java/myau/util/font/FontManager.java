package myau.util.font;

import myau.util.font.impl.FontRenderer;
import myau.util.font.impl.FontUtil;
import myau.util.font.impl.MinecraftFontRenderer;
import net.minecraft.client.gui.ScaledResolution;

import java.util.HashMap;
import java.util.Map;

import static myau.config.Config.mc;

public class FontManager {
    public static FontRenderer
            productSans12, productSans16, productSans18, productSans20;

    private static int prevScale;
    private static int prevFontIndex = -1;

    static {
        initializeFonts();
    }

    public static void initializeFonts() {
        initializeFonts(0);
    }

    public static void initializeFonts(int fontIndex) {
        String[] files = myau.module.modules.ClickGUIModule.FONT_FILES;
        int safeIdx = (fontIndex >= 0 && fontIndex < files.length) ? fontIndex : 0;
        String fontFile = files[safeIdx];

        ScaledResolution sr = new ScaledResolution(mc);
        int scale = sr.getScaleFactor();

        if (fontFile == null || fontFile.startsWith("msdf:")) {
            if (prevFontIndex != safeIdx) {
                prevFontIndex = safeIdx;
                prevScale = scale;
                releaseAllFonts();
            }
            return;
        }

        if (scale != prevScale || safeIdx != prevFontIndex || productSans16 == null) {
            prevScale = scale;
            prevFontIndex = safeIdx;

            releaseAllFonts();

            Map<String, java.awt.Font> locationMap = new HashMap<>();

            productSans12 = new FontRenderer(FontUtil.getResource(locationMap, fontFile, 12));
            productSans16 = new FontRenderer(FontUtil.getResource(locationMap, fontFile, 16));
            productSans18 = new FontRenderer(FontUtil.getResource(locationMap, fontFile, 18));
            productSans20 = new FontRenderer(FontUtil.getResource(locationMap, fontFile, 20));
        }
    }

    public static void releaseAllFonts() {
        productSans12 = destroyFont(productSans12);
        productSans16 = destroyFont(productSans16);
        productSans18 = destroyFont(productSans18);
        productSans20 = destroyFont(productSans20);
    }

    private static FontRenderer destroyFont(FontRenderer font) {
        if (font != null) {
            font.destroy();
        }
        return null;
    }

    public static float getStringWidth(FontRenderer font, String text) {
        return (float) font.getStringWidth(text);
    }

    public static float getHeight(FontRenderer font) {
        return (float) font.getHeight();
    }

    public static MinecraftFontRenderer getMinecraft() {
        return MinecraftFontRenderer.INSTANCE;
    }

}
