package myau.ui.impl.clickgui.minimal;

import myau.module.modules.ClickGUIModule;
import myau.util.AnimationUtil;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;

public class AccentChangerPopover {
    private static final float WIDTH = 204f;
    private static final float HEIGHT = 228f;
    private static final float RADIUS = 10f;
    private static final float PAD_X = 12f;
    private static final float MARGIN = 8f;

    private static final float PILL_W = 46f;
    private static final float PILL_H = 16f;
    private static final float PILL_Y_OFFSET = 8f;

    private static final float SWATCH_Y_OFFSET = 32f;
    private static final float SWATCH_R = 6.5f;

    private static final float SV_Y_OFFSET = 56f;
    private static final float SV_W = 180f;
    private static final float SV_H = 94f;

    private static final float HUE_Y_OFFSET = 158f;
    private static final float HUE_W = 180f;
    private static final float HUE_H = 10f;

    private static final float FOOTER_Y_OFFSET = 182f;
    private static final float FOOTER_H = 24f;
    private static final float HEX_W = 118f;
    private static final float RESET_W = 54f;
    private static final float FOOTER_GAP = 8f;

    private float x;
    private float y;
    private boolean open;
    private float openAnim;
    private boolean typing;
    private boolean draggingSatVal;
    private boolean draggingHue;

    private float hue = 0.036f;
    private float sat = 0.64f;
    private float val = 0.91f;
    private String hexInput = MinimalTheme.formatHex(MinimalTheme.DEFAULT_ACCENT);
    private int lastSyncedRgb = MinimalTheme.DEFAULT_ACCENT;
    private int lastExternalRgb = MinimalTheme.DEFAULT_ACCENT;
    private boolean hasSynced;

    public AccentChangerPopover() {
        syncFromRgb(MinimalTheme.DEFAULT_ACCENT);
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
        if (open) {
            int current = MinimalTheme.resolveTargetAccent();
            syncFromRgb(current);
            this.lastExternalRgb = current;
            this.hasSynced = true;
        } else {
            this.typing = false;
            this.draggingSatVal = false;
            this.draggingHue = false;
        }
    }

    public void toggle() {
        setOpen(!open);
    }

    public boolean isTyping() {
        return typing;
    }

    public boolean isDragging() {
        return draggingSatVal || draggingHue;
    }

    public void setAnchor(float x, float y, float maxRight, float maxBottom) {
        float clampedMaxX = Math.max(MARGIN, maxRight - WIDTH - MARGIN);
        float clampedMaxY = Math.max(MARGIN, maxBottom - HEIGHT - MARGIN);
        this.x = Math.max(MARGIN, Math.min(x, clampedMaxX));
        this.y = Math.max(MARGIN, Math.min(y, clampedMaxY));
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return WIDTH;
    }

    public float getHeight() {
        return HEIGHT;
    }

    public boolean contains(float mx, float my) {
        return mx >= x && mx <= x + WIDTH && my >= y && my <= y + HEIGHT;
    }

    public void draw(float mx, float my, float delta, int currentAccentRgb) {
        float dt = delta > 0f ? Math.min(delta, 0.1f) : 0.016f;
        openAnim = AnimationUtil.animateSmooth(open ? 1f : 0f, openAnim, 16f, dt);

        ClickGUIModule gui = MinimalTheme.guiModule();
        int syncRgb = gui != null ? gui.getAccentRgb() : currentAccentRgb;
        if (draggingSatVal) {
            updateSatValFromMouse(mx, my);
            applyCustomColor();
        } else if (draggingHue) {
            updateHueFromMouse(mx);
            applyCustomColor();
        } else if (!typing && (!hasSynced || (syncRgb & 0xFFFFFF) != (lastExternalRgb & 0xFFFFFF))) {
            syncFromRgb(syncRgb);
            lastExternalRgb = syncRgb;
            hasSynced = true;
        }

        if (!open && openAnim < 0.01f) {
            openAnim = 0f;
            return;
        }

        float anim = Math.max(0f, Math.min(1f, openAnim));
        int accent = 0xFF000000 | (currentAccentRgb & 0xFFFFFF);
        boolean rainbow = gui != null && gui.isRainbowAccent();
        boolean presetActive = gui != null && !gui.isRainbowAccent() && !gui.isCustomAccent();
        int activePreset = presetActive ? gui.accentColor.getValue() : -1;

        float scale = 0.94f + 0.06f * anim;
        float cx = x + WIDTH * 0.5f;
        float cy = y + HEIGHT * 0.5f;

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0f);
        GlStateManager.scale(scale, scale, 1f);
        GlStateManager.translate(-cx, -cy, 0f);

        // Container shadow, glass background, and accent-tinted border.
        MinimalRenderer.drawShadow(x, y, WIDTH, HEIGHT, RADIUS, 14f, 0.52f * anim);
        int bg = scaleAlpha(MinimalTheme.popoverBg(), anim);
        int border = scaleAlpha(MinimalTheme.blend(MinimalTheme.windowBorder(), accent, 0.32f), anim);
        MinimalRenderer.drawRoundedRectBorder(x, y, WIDTH, HEIGHT, RADIUS, 1f, bg, border);

        // Header: title, live hex readout, and Chroma toggle pill.
        FontRenderer bodyFont = MinimalTheme.bodyFont();
        FontRenderer smallFont = MinimalTheme.smallFont();
        float titleY = y + 10f + (12f - MinimalTheme.textHeight(bodyFont)) * 0.5f;
        MinimalTheme.drawText(bodyFont, "Accent", x + PAD_X, titleY, scaleAlpha(MinimalTheme.textPrimary(), anim));

        float pillX = x + WIDTH - PAD_X - PILL_W;
        float pillY = y + PILL_Y_OFFSET;
        boolean pillHover = open && isInside(mx, my, pillX, pillY, PILL_W, PILL_H);
        int pillFill = rainbow
                ? MinimalTheme.withAlpha(accent, (pillHover ? 0.34f : 0.26f) * anim)
                : scaleAlpha(pillHover ? MinimalTheme.lighten(MinimalTheme.controlBg(), 0.06f) : MinimalTheme.controlBg(), anim);
        int pillBorder = rainbow
                ? MinimalTheme.withAlpha(accent, 0.88f * anim)
                : scaleAlpha(pillHover ? MinimalTheme.blend(MinimalTheme.windowBorder(), accent, 0.45f) : MinimalTheme.windowBorder(), anim);
        MinimalRenderer.drawRoundedRectBorder(pillX, pillY, PILL_W, PILL_H, PILL_H * 0.5f, 1f, pillFill, pillBorder);

        String chromaLabel = "Chroma";
        float chromaW = MinimalTheme.textWidth(smallFont, chromaLabel);
        float chromaH = MinimalTheme.textHeight(smallFont);
        int chromaText = rainbow ? scaleAlpha(MinimalTheme.textPrimary(), anim) : scaleAlpha(MinimalTheme.textSecondary(), anim);
        MinimalTheme.drawText(smallFont, chromaLabel, pillX + (PILL_W - chromaW) * 0.5f, pillY + (PILL_H - chromaH) * 0.5f + 0.5f, chromaText);

        String liveHex = MinimalTheme.formatHex(lastSyncedRgb);
        float hexReadoutW = MinimalTheme.textWidth(smallFont, liveHex);
        float hexReadoutY = pillY + (PILL_H - MinimalTheme.textHeight(smallFont)) * 0.5f + 0.5f;
        MinimalTheme.drawText(smallFont, liveHex, pillX - 6f - hexReadoutW, hexReadoutY, scaleAlpha(MinimalTheme.textSecondary(), anim * 0.85f));

        // Preset swatch row (9 circles matching ClickGUIModule.COLORS).
        int count = ClickGUIModule.COLORS.length;
        float swatchCy = y + SWATCH_Y_OFFSET + SWATCH_R;
        for (int i = 0; i < count; i++) {
            float scx = swatchCenterX(i, count);
            int swatchColor = scaleAlpha(0xFF000000 | (ClickGUIModule.COLORS[i] & 0xFFFFFF), anim);
            boolean selected = i == activePreset;
            boolean hovered = open && distSq(mx, my, scx, swatchCy) <= (SWATCH_R + 2.5f) * (SWATCH_R + 2.5f);
            if (selected) {
                MinimalRenderer.drawRadialGlow(scx, swatchCy, SWATCH_R + 5f, swatchColor, 0.30f * anim);
                MinimalRenderer.drawCircleOutline(scx, swatchCy, SWATCH_R + 2.1f, 1.3f, MinimalTheme.withAlpha(0xFFFFFFFF, 0.92f * anim));
            } else if (hovered) {
                MinimalRenderer.drawCircleOutline(scx, swatchCy, SWATCH_R + 1.9f, 1.0f, MinimalTheme.withAlpha(0xFFFFFFFF, 0.45f * anim));
            }
            MinimalRenderer.drawCircle(scx, swatchCy, SWATCH_R, swatchColor);
            MinimalRenderer.drawCircleOutline(scx, swatchCy, SWATCH_R, 0.75f, MinimalTheme.withAlpha(0xFFFFFFFF, 0.16f * anim));
        }

        if (anim >= 0.12f) {
            // HSV Saturation/Brightness plane + reticle.
            float sx = x + PAD_X;
            float sy = y + SV_Y_OFFSET;
            MinimalRenderer.drawHsvSquare(sx, sy, SV_W, SV_H, hue);
            MinimalRenderer.drawRoundedRectBorder(sx, sy, SV_W, SV_H, 5f, 1f, 0, MinimalTheme.withAlpha(0xFFFFFFFF, 0.12f * anim));

            float rx = sx + clamp01(sat) * SV_W;
            float ry = sy + (1f - clamp01(val)) * SV_H;
            MinimalRenderer.drawCircleOutline(rx, ry, 5.2f, 1.4f, MinimalTheme.withAlpha(0x0A0A0F, 0.85f * anim));
            MinimalRenderer.drawCircleOutline(rx, ry, 4.1f, 1.3f, MinimalTheme.withAlpha(0xFFFFFFFF, anim));

            // Hue spectrum bar + thumb.
            float hx = x + PAD_X;
            float hy = y + HUE_Y_OFFSET;
            MinimalRenderer.drawHueBar(hx, hy, HUE_W, HUE_H);
            MinimalRenderer.drawRoundedRectBorder(hx, hy, HUE_W, HUE_H, HUE_H * 0.5f, 0.8f, 0, MinimalTheme.withAlpha(0xFFFFFFFF, 0.14f * anim));

            float tx = hx + clamp01(hue) * HUE_W;
            float ty = hy + HUE_H * 0.5f;
            MinimalRenderer.drawCircle(tx, ty, 5.6f, MinimalTheme.withAlpha(0x0A0A0F, 0.72f * anim));
            MinimalRenderer.drawCircle(tx, ty, 4.4f, scaleAlpha(MinimalTheme.hsvToRgb(hue, 1f, 1f), anim));
            MinimalRenderer.drawCircleOutline(tx, ty, 4.8f, 1.3f, MinimalTheme.withAlpha(0xFFFFFFFF, anim));
        }

        // Subtle divider above footer.
        MinimalRenderer.drawRoundedRect(x + PAD_X, y + 175f, WIDTH - PAD_X * 2f, 1f, 0.5f, scaleAlpha(MinimalTheme.DIVIDER, anim));

        // Footer: editable #RRGGBB hex box + Reset button.
        float hexX = x + PAD_X;
        float footerY = y + FOOTER_Y_OFFSET;
        boolean hexHover = open && isInside(mx, my, hexX, footerY, HEX_W, FOOTER_H);
        boolean hexInvalid = typing && MinimalTheme.parseHex(hexInput) == null;
        int hexBorder;
        if (typing) {
            hexBorder = hexInvalid
                    ? MinimalTheme.withAlpha(0xFFFF6B6B, 0.88f * anim)
                    : MinimalTheme.withAlpha(accent, 0.88f * anim);
        } else if (hexHover) {
            hexBorder = scaleAlpha(MinimalTheme.blend(MinimalTheme.windowBorder(), accent, 0.42f), anim);
        } else {
            hexBorder = scaleAlpha(MinimalTheme.windowBorder(), anim);
        }
        MinimalRenderer.drawRoundedRectBorder(hexX, footerY, HEX_W, FOOTER_H, 5f, 1f,
                scaleAlpha(MinimalTheme.controlBg(), anim), hexBorder);

        int previewColor = lastSyncedRgb;
        if (typing) {
            Integer parsed = MinimalTheme.parseHex(hexInput);
            if (parsed != null) {
                previewColor = 0xFF000000 | parsed;
            }
        }
        MinimalRenderer.drawRoundedRect(hexX + 7f, footerY + 7f, 10f, 10f, 3f, scaleAlpha(previewColor, anim));
        MinimalRenderer.drawRoundedRectBorder(hexX + 7f, footerY + 7f, 10f, 10f, 3f, 0.75f, 0,
                MinimalTheme.withAlpha(0xFFFFFFFF, 0.22f * anim));

        String shownHex = typing ? hexInput : MinimalTheme.formatHex(lastSyncedRgb);
        if (typing && ((System.currentTimeMillis() / 450L) & 1L) == 0L) {
            shownHex = shownHex + "|";
        }
        float hexTextY = footerY + (FOOTER_H - MinimalTheme.textHeight(bodyFont)) * 0.5f + 0.5f;
        int hexTextColor = typing ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary();
        MinimalTheme.drawText(bodyFont, MinimalTheme.fit(bodyFont, shownHex, HEX_W - 28f),
                hexX + 22f, hexTextY, scaleAlpha(hexTextColor, anim));

        float resetX = hexX + HEX_W + FOOTER_GAP;
        boolean resetHover = open && isInside(mx, my, resetX, footerY, RESET_W, FOOTER_H);
        int resetFill = resetHover
                ? MinimalTheme.blend(MinimalTheme.controlBg(), accent, 0.16f)
                : MinimalTheme.controlBg();
        int resetBorder = resetHover
                ? MinimalTheme.blend(MinimalTheme.windowBorder(), accent, 0.55f)
                : MinimalTheme.windowBorder();
        MinimalRenderer.drawRoundedRectBorder(resetX, footerY, RESET_W, FOOTER_H, 5f, 1f,
                scaleAlpha(resetFill, anim), scaleAlpha(resetBorder, anim));

        String resetLabel = "Reset";
        float resetW = MinimalTheme.textWidth(smallFont, resetLabel);
        float resetTextY = footerY + (FOOTER_H - MinimalTheme.textHeight(smallFont)) * 0.5f + 0.5f;
        int resetTextColor = resetHover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary();
        MinimalTheme.drawText(smallFont, resetLabel, resetX + (RESET_W - resetW) * 0.5f, resetTextY,
                scaleAlpha(resetTextColor, anim));

        GlStateManager.popMatrix();
    }

    public boolean mouseClicked(float mx, float my, int button) {
        if (!open) {
            return false;
        }
        if (!contains(mx, my)) {
            typing = false;
            return false;
        }
        if (button != 0) {
            return true;
        }

        ClickGUIModule gui = MinimalTheme.guiModule();

        // Chroma (Rainbow) pill.
        float pillX = x + WIDTH - PAD_X - PILL_W;
        float pillY = y + PILL_Y_OFFSET;
        if (isInside(mx, my, pillX, pillY, PILL_W, PILL_H)) {
            typing = false;
            if (gui != null) {
                gui.setRainbowAccent(!gui.isRainbowAccent());
            }
            return true;
        }

        // Preset swatch row.
        int count = ClickGUIModule.COLORS.length;
        float swatchCy = y + SWATCH_Y_OFFSET + SWATCH_R;
        float hitR = SWATCH_R + 2.5f;
        for (int i = 0; i < count; i++) {
            float scx = swatchCenterX(i, count);
            if (distSq(mx, my, scx, swatchCy) <= hitR * hitR) {
                typing = false;
                int presetRgb = 0xFF000000 | (ClickGUIModule.COLORS[i] & 0xFFFFFF);
                if (gui != null) {
                    gui.setPresetAccent(i);
                }
                syncFromRgb(presetRgb);
                lastExternalRgb = presetRgb;
                hasSynced = true;
                return true;
            }
        }

        // HSV Saturation/Brightness square.
        float sx = x + PAD_X;
        float sy = y + SV_Y_OFFSET;
        if (isInside(mx, my, sx, sy, SV_W, SV_H)) {
            typing = false;
            draggingSatVal = true;
            updateSatValFromMouse(mx, my);
            applyCustomColor();
            return true;
        }

        // Hue spectrum bar.
        float hx = x + PAD_X;
        float hy = y + HUE_Y_OFFSET;
        if (isInside(mx, my, hx, hy - 2f, HUE_W, HUE_H + 4f)) {
            typing = false;
            draggingHue = true;
            updateHueFromMouse(mx);
            applyCustomColor();
            return true;
        }

        // Hex input box.
        float hexX = x + PAD_X;
        float footerY = y + FOOTER_Y_OFFSET;
        if (isInside(mx, my, hexX, footerY, HEX_W, FOOTER_H)) {
            if (!typing) {
                typing = true;
                hexInput = MinimalTheme.formatHex(lastSyncedRgb);
            }
            return true;
        }

        // Reset button (restores preset index 0: Coral #E87454).
        float resetX = hexX + HEX_W + FOOTER_GAP;
        if (isInside(mx, my, resetX, footerY, RESET_W, FOOTER_H)) {
            typing = false;
            int defaultRgb = 0xFF000000 | (ClickGUIModule.COLORS[0] & 0xFFFFFF);
            if (gui != null) {
                gui.setPresetAccent(0);
            }
            syncFromRgb(defaultRgb);
            lastExternalRgb = defaultRgb;
            hasSynced = true;
            return true;
        }

        typing = false;
        return true;
    }

    public void mouseReleased() {
        draggingSatVal = false;
        draggingHue = false;
    }

    public boolean keyTyped(char typedChar, int keyCode) {
        if (!open) {
            return false;
        }

        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (typing) {
                typing = false;
                hexInput = MinimalTheme.formatHex(lastSyncedRgb);
            } else {
                setOpen(false);
            }
            return true;
        }

        if (!typing) {
            return false;
        }

        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            commitHexInput();
            typing = false;
            return true;
        }

        if (keyCode == Keyboard.KEY_BACK) {
            if (!hexInput.isEmpty()) {
                hexInput = hexInput.substring(0, hexInput.length() - 1);
            }
            return true;
        }

        if (typedChar == '#' && hexInput.isEmpty()) {
            hexInput = "#";
            return true;
        }

        boolean isHexDigit = (typedChar >= '0' && typedChar <= '9')
                || (typedChar >= 'a' && typedChar <= 'f')
                || (typedChar >= 'A' && typedChar <= 'F');
        if (isHexDigit) {
            int maxLen = hexInput.startsWith("#") ? 7 : 6;
            if (hexInput.length() < maxLen) {
                hexInput = hexInput + Character.toUpperCase(typedChar);
            }
        }
        return true;
    }

    private void commitHexInput() {
        Integer parsed = MinimalTheme.parseHex(hexInput);
        if (parsed == null) {
            hexInput = MinimalTheme.formatHex(lastSyncedRgb);
            return;
        }
        int rgb = 0xFF000000 | parsed;
        ClickGUIModule gui = MinimalTheme.guiModule();
        if (gui != null) {
            gui.setCustomAccentRgb(parsed);
        }
        syncFromRgb(rgb);
        lastExternalRgb = rgb;
        hasSynced = true;
    }

    private void updateSatValFromMouse(float mx, float my) {
        sat = clamp01((mx - (x + PAD_X)) / SV_W);
        val = 1f - clamp01((my - (y + SV_Y_OFFSET)) / SV_H);
    }

    private void updateHueFromMouse(float mx) {
        hue = clamp01((mx - (x + PAD_X)) / HUE_W);
    }

    private void applyCustomColor() {
        int rgb = MinimalTheme.hsvToRgb(hue, sat, val);
        lastSyncedRgb = rgb;
        lastExternalRgb = rgb;
        hasSynced = true;
        hexInput = MinimalTheme.formatHex(rgb);
        ClickGUIModule gui = MinimalTheme.guiModule();
        if (gui != null) {
            gui.setCustomAccentRgb(rgb & 0xFFFFFF);
        }
    }

    private void syncFromRgb(int rgb) {
        int full = 0xFF000000 | (rgb & 0xFFFFFF);
        float[] hsv = MinimalTheme.rgbToHsv(full);
        this.hue = hsv[0];
        this.sat = hsv[1];
        this.val = hsv[2];
        this.lastSyncedRgb = full;
        this.hexInput = MinimalTheme.formatHex(full);
    }

    private float swatchCenterX(int index, int count) {
        float first = x + PAD_X + SWATCH_R;
        if (count <= 1) {
            return x + WIDTH * 0.5f;
        }
        float last = x + WIDTH - PAD_X - SWATCH_R;
        float step = (last - first) / (count - 1);
        return first + index * step;
    }

    private static boolean isInside(float mx, float my, float bx, float by, float bw, float bh) {
        return mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
    }

    private static float distSq(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2;
        float dy = y1 - y2;
        return dx * dx + dy * dy;
    }

    private static int scaleAlpha(int argb, float factor) {
        int baseA = (argb >>> 24) & 0xFF;
        int scaled = Math.round(baseA * clamp01(factor));
        return (Math.max(0, Math.min(255, scaled)) << 24) | (argb & 0x00FFFFFF);
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
