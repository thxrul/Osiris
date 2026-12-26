package myau.ui.impl.clickgui.minimal;

import myau.property.Property;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ItemSelectorProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.property.properties.TextProperty;
import myau.util.AnimationUtil;
import myau.util.font.impl.FontRenderer;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Inline setting controls rendered inside {@link MinimalModuleCard}.
 *
 * <p>All layout, animation, mouse, and keyboard handlers are headless-safe:
 * they never invoke OpenGL or {@code FontManager} directly, delegating text
 * metrics and rendering to {@link MinimalTheme} and {@link MinimalRenderer}.</p>
 */
public abstract class MinimalSettingControl {

    private final Property<?> property;

    protected MinimalSettingControl(Property<?> property) {
        this.property = property;
    }

    public static MinimalSettingControl create(Property<?> property) {
        if (property == null) {
            return null;
        }
        if (property instanceof BooleanProperty) {
            return new BooleanControl((BooleanProperty) property);
        }
        if (property instanceof IntProperty || property instanceof FloatProperty || property instanceof PercentProperty) {
            return new SliderControl(property);
        }
        if (property instanceof ModeProperty) {
            return new DropdownControl((ModeProperty) property);
        }
        if (property instanceof ColorProperty) {
            return new ColorControl((ColorProperty) property);
        }
        if (property instanceof ItemSelectorProperty) {
            return new ItemSelectorControl((ItemSelectorProperty) property);
        }
        if (property instanceof TextProperty) {
            // Covers ItemListProperty as well since ItemListProperty extends TextProperty.
            return new TextControl((TextProperty) property);
        }
        return null;
    }

    public Property<?> getProperty() {
        return property;
    }

    public boolean isVisible() {
        return property.isVisible();
    }

    public boolean isTyping() {
        return false;
    }

    public boolean isDragging() {
        return false;
    }

    public abstract float getHeight();

    public void updateAnimation(float delta) {
    }

    public abstract void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix);

    public abstract boolean mouseClicked(float mx, float my, int button, float x, float y, float w);

    public void mouseReleased() {
    }

    public boolean keyTyped(char typedChar, int keyCode) {
        return false;
    }

    void clearFocus() {
    }

    protected static float clamp01(float value) {
        if (Float.isNaN(value) || value < 0f) {
            return 0f;
        }
        return Math.min(1f, value);
    }

    protected static double clamp(double value, double min, double max) {
        if (Double.isNaN(value) || value < min) {
            return min;
        }
        return Math.min(max, value);
    }

    protected static float safeDelta(float delta) {
        if (Float.isNaN(delta) || Float.isInfinite(delta) || delta < 0f) {
            return 0f;
        }
        return delta;
    }

    protected static boolean inside(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    protected static boolean isCursorVisible() {
        return (System.currentTimeMillis() / 500L) % 2L == 0L;
    }

    protected static String safeName(Property<?> property) {
        String name = property.getName();
        return name != null ? name : "";
    }

    // -------------------------------------------------------------------------
    // BooleanControl (rounded square checkbox with centered dot)
    // -------------------------------------------------------------------------

    static final class BooleanControl extends MinimalSettingControl {
        private static final float HEIGHT = 22f;
        private static final float BOX_SIZE = 13f;
        private static final float BOX_RADIUS = 3.5f;

        private final BooleanProperty booleanProperty;
        private float valueAnim;
        private float hoverAnim;

        BooleanControl(BooleanProperty property) {
            super(property);
            this.booleanProperty = property;
            this.valueAnim = currentValue() ? 1f : 0f;
        }

        private boolean currentValue() {
            Boolean val = booleanProperty.getValue();
            return val != null && val;
        }

        @Override
        public float getHeight() {
            return HEIGHT;
        }

        @Override
        public void updateAnimation(float delta) {
            float dt = safeDelta(delta);
            valueAnim = AnimationUtil.animateSmooth(currentValue() ? 1f : 0f, valueAnim, 16f, dt);
        }

        @Override
        public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix) {
            float mix = clamp01(enabledMix);
            float dim = 0.25f + 0.75f * mix;
            boolean hovered = inside(mx, my, x, y, w, HEIGHT);
            hoverAnim = AnimationUtil.animateSmooth(hovered ? 1f : 0f, hoverAnim, 16f, safeDelta(delta));

            FontRenderer font = MinimalTheme.bodyFont();
            float textH = MinimalTheme.textHeight(font);
            float textY = y + (HEIGHT - textH) * 0.5f;
            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            String label = MinimalTheme.fit(font, safeName(booleanProperty), Math.max(0f, w - BOX_SIZE - 8f));
            MinimalTheme.drawText(font, label, x, textY, labelColor);

            float boxX = x + w - BOX_SIZE;
            float boxY = y + (HEIGHT - BOX_SIZE) * 0.5f;

            int uncheckedFill = MinimalTheme.withAlpha(0xFF1A1A26, (0.33f + 0.08f * hoverAnim) * (0.55f + 0.45f * mix));
            int uncheckedBorder = MinimalTheme.withAlpha(0xFFFFFFFF, (0.133f + 0.07f * hoverAnim) * (0.45f + 0.55f * mix));

            int checkedFill = MinimalTheme.withAlpha(accentRgb, (0.14f + 0.08f * valueAnim) * dim);
            int checkedBorderBase = MinimalTheme.blend(0xFF3A3A48, accentRgb, 0.85f * valueAnim);
            int checkedBorder = MinimalTheme.blend(0xFF282834, checkedBorderBase, dim);

            int fill = MinimalTheme.blend(uncheckedFill, checkedFill, valueAnim);
            int border = MinimalTheme.blend(uncheckedBorder, checkedBorder, valueAnim);
            MinimalRenderer.drawRoundedRectBorder(boxX, boxY, BOX_SIZE, BOX_SIZE, BOX_RADIUS, 1f, fill, border);

            if (valueAnim > 0.02f) {
                float cx = boxX + BOX_SIZE * 0.5f;
                float cy = boxY + BOX_SIZE * 0.5f;
                float glowAlpha = 0.28f * valueAnim * mix;
                if (glowAlpha > 0.01f) {
                    MinimalRenderer.drawRadialGlow(cx, cy, 7.5f, accentRgb, glowAlpha);
                }
                int dotRgb = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.lighten(accentRgb, 0.25f), mix);
                int dotColor = MinimalTheme.withAlpha(dotRgb, valueAnim);
                MinimalRenderer.drawCircle(cx, cy, 2.25f * valueAnim, dotColor);
            }
        }

        @Override
        public boolean mouseClicked(float mx, float my, int button, float x, float y, float w) {
            if (button == 0 && inside(mx, my, x, y, w, HEIGHT)) {
                booleanProperty.setValue(!currentValue());
                return true;
            }
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // SliderControl (IntProperty, FloatProperty, PercentProperty)
    // -------------------------------------------------------------------------

    static final class SliderControl extends MinimalSettingControl {
        private static final float HEIGHT = 30f;
        private static final float TRACK_OFFSET_Y = 20f;
        private static final float TRACK_H = 2.5f;
        private static final float TRACK_RADIUS = 1.25f;
        private static final float THUMB_R = 2.75f;

        private final Property<?> numericProperty;
        private float ratioAnim;
        private float hoverAnim;
        private boolean dragging;
        private boolean editing;
        private String editText = "";

        SliderControl(Property<?> property) {
            super(property);
            this.numericProperty = property;
            this.ratioAnim = targetRatio();
        }

        private double getMin() {
            if (numericProperty instanceof IntProperty) {
                Integer v = ((IntProperty) numericProperty).getMinimum();
                return v != null ? v : 0.0;
            }
            if (numericProperty instanceof FloatProperty) {
                Float v = ((FloatProperty) numericProperty).getMinimum();
                return v != null && Float.isFinite(v) ? v : 0.0;
            }
            if (numericProperty instanceof PercentProperty) {
                Integer v = ((PercentProperty) numericProperty).getMinimum();
                return v != null ? v : 0.0;
            }
            return 0.0;
        }

        private double getMax() {
            if (numericProperty instanceof IntProperty) {
                Integer v = ((IntProperty) numericProperty).getMaximum();
                return v != null ? v : 100.0;
            }
            if (numericProperty instanceof FloatProperty) {
                Float v = ((FloatProperty) numericProperty).getMaximum();
                return v != null && Float.isFinite(v) ? v : 1.0;
            }
            if (numericProperty instanceof PercentProperty) {
                Integer v = ((PercentProperty) numericProperty).getMaximum();
                return v != null ? v : 100.0;
            }
            return 1.0;
        }

        private double getDoubleValue() {
            Object raw = numericProperty.getValue();
            double min = getMin();
            if (raw instanceof Number) {
                double val = ((Number) raw).doubleValue();
                if (Double.isFinite(val)) {
                    return val;
                }
            }
            return min;
        }

        private float targetRatio() {
            double min = getMin();
            double max = getMax();
            if (max <= min) {
                return 0f;
            }
            return clamp01((float) ((getDoubleValue() - min) / (max - min)));
        }

        private void setFromRatio(float ratio) {
            double min = getMin();
            double max = getMax();
            if (max <= min) {
                setClampedValue(min);
                return;
            }
            double value = min + clamp01(ratio) * (max - min);
            setClampedValue(value);
        }

        private void setClampedValue(double rawValue) {
            double min = getMin();
            double max = getMax();
            double clamped = max <= min ? min : clamp(rawValue, min, max);
            if (numericProperty instanceof IntProperty) {
                int minI = (int) Math.round(min);
                int maxI = (int) Math.round(max);
                int val = (int) Math.round(clamped);
                val = maxI <= minI ? minI : Math.max(minI, Math.min(maxI, val));
                numericProperty.setValue(val);
            } else if (numericProperty instanceof PercentProperty) {
                int minI = (int) Math.round(min);
                int maxI = (int) Math.round(max);
                int val = (int) Math.round(clamped);
                val = maxI <= minI ? minI : Math.max(minI, Math.min(maxI, val));
                numericProperty.setValue(val);
            } else if (numericProperty instanceof FloatProperty) {
                double span = max - min;
                float rounded;
                if (span > 0.0 && span < 0.2) {
                    rounded = (float) (Math.round(clamped * 1000.0) / 1000.0);
                } else {
                    rounded = (float) (Math.round(clamped * 100.0) / 100.0);
                }
                float minF = (float) min;
                float maxF = (float) max;
                rounded = maxF <= minF ? minF : Math.max(minF, Math.min(maxF, rounded));
                numericProperty.setValue(rounded);
            }
        }

        private String formatDisplayValue() {
            if (numericProperty instanceof IntProperty) {
                return String.valueOf((int) Math.round(getDoubleValue()));
            }
            if (numericProperty instanceof PercentProperty) {
                return ((int) Math.round(getDoubleValue())) + "%";
            }
            if (numericProperty instanceof FloatProperty) {
                double val = getDoubleValue();
                double span = getMax() - getMin();
                boolean needThree = span > 0.0 && span < 0.2
                        || Math.abs(val * 100.0 - Math.round(val * 100.0)) > 0.05;
                String formatted = String.format(Locale.ROOT, needThree ? "%.3f" : "%.2f", val);
                return stripTrailingZeros(formatted);
            }
            return String.valueOf(getDoubleValue());
        }

        private String rawEditValue() {
            if (numericProperty instanceof PercentProperty) {
                return String.valueOf((int) Math.round(getDoubleValue()));
            }
            return formatDisplayValue();
        }

        private static String stripTrailingZeros(String s) {
            if (s.indexOf('.') < 0) {
                return s;
            }
            int end = s.length();
            while (end > 0 && s.charAt(end - 1) == '0') {
                end--;
            }
            if (end > 0 && s.charAt(end - 1) == '.') {
                end--;
            }
            return s.substring(0, end);
        }

        @Override
        public boolean isTyping() {
            return editing;
        }

        @Override
        public boolean isDragging() {
            return dragging;
        }

        @Override
        public float getHeight() {
            return HEIGHT;
        }

        @Override
        public void updateAnimation(float delta) {
            float dt = safeDelta(delta);
            float target = targetRatio();
            if (dragging) {
                ratioAnim = target;
            } else {
                ratioAnim = AnimationUtil.animateSmooth(target, ratioAnim, 18f, dt);
            }
            if (Float.isNaN(ratioAnim)) {
                ratioAnim = target;
            }
        }

        @Override
        public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix) {
            float mix = clamp01(enabledMix);
            if (dragging && w > 0f) {
                setFromRatio((mx - x) / w);
                ratioAnim = targetRatio();
            }

            boolean hovered = inside(mx, my, x, y, w, HEIGHT);
            hoverAnim = AnimationUtil.animateSmooth((hovered || dragging) ? 1f : 0f, hoverAnim, 18f, safeDelta(delta));

            FontRenderer font = MinimalTheme.bodyFont();
            String valueText = editing ? (editText + (isCursorVisible() ? "|" : "")) : formatDisplayValue();
            float valueW = MinimalTheme.textWidth(font, valueText);
            float labelMaxW = Math.max(0f, w - valueW - 10f);
            String label = MinimalTheme.fit(font, safeName(numericProperty), labelMaxW);

            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            int valueColor = MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, editing ? Math.max(mix, 0.85f) : mix);

            MinimalTheme.drawText(font, label, x, y + 2f, labelColor);
            if (editing) {
                float pillW = Math.max(24f, valueW + 8f);
                float pillX = x + w - pillW;
                MinimalRenderer.drawRoundedRectBorder(
                        pillX, y, pillW, 13f, 3.5f, 1f,
                        MinimalTheme.controlBg(),
                        MinimalTheme.withAlpha(accentRgb, 0.55f)
                );
                MinimalTheme.drawText(font, valueText, pillX + 4f, y + 2f, valueColor);
            } else {
                MinimalTheme.drawText(font, valueText, x + w - valueW, y + 2f, valueColor);
            }

            float trackY = y + TRACK_OFFSET_Y;
            float clampedRatio = clamp01(ratioAnim);
            float fillW = w * clampedRatio;

            int trackBg = MinimalTheme.withAlpha(0xFFFFFFFF, 0.085f + 0.056f * mix);
            MinimalRenderer.drawRoundedRect(x, trackY, w, TRACK_H, TRACK_RADIUS, trackBg);

            if (fillW > 0.5f) {
                int fillColor = MinimalTheme.blend(0xFF42424F, accentRgb, mix);
                MinimalRenderer.drawRoundedRect(x, trackY, fillW, TRACK_H, TRACK_RADIUS, fillColor);
            }

            float thumbCx = x + fillW;
            float thumbCy = trackY + TRACK_H * 0.5f;
            float thumbR = THUMB_R + hoverAnim * 0.75f;
            if (mix > 0.02f && hoverAnim > 0.05f) {
                MinimalRenderer.drawRadialGlow(thumbCx, thumbCy, 7f, accentRgb, 0.25f * hoverAnim * mix);
            }
            int thumbColor = MinimalTheme.blend(0xFF626270, 0xFFF2F2F7, mix);
            MinimalRenderer.drawCircle(thumbCx, thumbCy, thumbR, thumbColor);
        }

        @Override
        public boolean mouseClicked(float mx, float my, int button, float x, float y, float w) {
            if (button == 0 && inside(mx, my, x, y, w, HEIGHT)) {
                FontRenderer font = MinimalTheme.bodyFont();
                float valueW = MinimalTheme.textWidth(font, formatDisplayValue());
                float hitLeft = Math.min(x + w - valueW - 8f, x + w - 28f);
                if (my <= y + 14f && mx >= hitLeft) {
                    editing = true;
                    dragging = false;
                    editText = rawEditValue();
                    return true;
                }
                editing = false;
                dragging = true;
                if (w > 0f) {
                    setFromRatio((mx - x) / w);
                    ratioAnim = targetRatio();
                    myau.util.AstolfoSoundPlayer.playSliderMove();
                }
                return true;
            }
            editing = false;
            return false;
        }

        @Override
        public void mouseReleased() {
            dragging = false;
        }

        @Override
        public boolean keyTyped(char typedChar, int keyCode) {
            if (!editing) {
                return false;
            }
            if (keyCode == Keyboard.KEY_ESCAPE) {
                editing = false;
                return true;
            }
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                commitEdit();
                editing = false;
                return true;
            }
            if (keyCode == Keyboard.KEY_BACK) {
                if (!editText.isEmpty()) {
                    editText = editText.substring(0, editText.length() - 1);
                }
                return true;
            }
            if (editText.length() < 16) {
                if (typedChar >= '0' && typedChar <= '9') {
                    editText += typedChar;
                    return true;
                }
                if (typedChar == '.' && numericProperty instanceof FloatProperty && editText.indexOf('.') < 0) {
                    editText += typedChar;
                    return true;
                }
                if (typedChar == '-' && editText.isEmpty() && getMin() < 0.0) {
                    editText += typedChar;
                    return true;
                }
            }
            return true;
        }

        private void commitEdit() {
            String trimmed = editText.replace("%", "").trim();
            if (trimmed.isEmpty() || "-".equals(trimmed) || ".".equals(trimmed) || "-.".equals(trimmed)) {
                return;
            }
            try {
                double parsed = Double.parseDouble(trimmed);
                if (Double.isFinite(parsed)) {
                    setClampedValue(parsed);
                    ratioAnim = targetRatio();
                }
            } catch (NumberFormatException ignored) {
            }
        }

        @Override
        void clearFocus() {
            editing = false;
        }
    }

    // -------------------------------------------------------------------------
    // DropdownControl (ModeProperty)
    // -------------------------------------------------------------------------

    static final class DropdownControl extends MinimalSettingControl {
        private static final float HEADER_H = 16f;
        private static final float SUMMARY_H = 24f;
        private static final float COLLAPSED_H = 44f;
        private static final float OPTION_H = 20f;
        private static final float LIST_PAD = 5f;
        private static final float BOX_RADIUS = 5f;

        private final ModeProperty modeProperty;
        private boolean expanded;
        private float expandAnim;

        DropdownControl(ModeProperty property) {
            super(property);
            this.modeProperty = property;
        }

        private String[] safeModes() {
            String[] modes = modeProperty.getModes();
            return modes != null ? modes : new String[0];
        }

        private int safeSelectedIndex(String[] modes) {
            if (modes.length == 0) {
                return 0;
            }
            Integer val = modeProperty.getValue();
            int idx = val != null ? val : 0;
            if (idx < 0) {
                return 0;
            }
            if (idx >= modes.length) {
                return modes.length - 1;
            }
            return idx;
        }

        private static String safeModeLabel(String[] modes, int index) {
            if (index < 0 || index >= modes.length || modes[index] == null) {
                return "";
            }
            return modes[index];
        }

        @Override
        public float getHeight() {
            String[] modes = safeModes();
            if (modes.length == 0) {
                return COLLAPSED_H;
            }
            return COLLAPSED_H + expandAnim * (modes.length * OPTION_H + LIST_PAD);
        }

        @Override
        public void updateAnimation(float delta) {
            expandAnim = AnimationUtil.animateSmooth(expanded ? 1f : 0f, expandAnim, 16f, safeDelta(delta));
        }

        @Override
        public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix) {
            float mix = clamp01(enabledMix);
            String[] modes = safeModes();
            int selectedIdx = safeSelectedIndex(modes);

            FontRenderer font = MinimalTheme.bodyFont();
            String countText = modes.length == 0 ? "0/0" : (selectedIdx + 1) + "/" + modes.length;
            float countW = MinimalTheme.textWidth(font, countText);
            String label = MinimalTheme.fit(font, safeName(modeProperty), Math.max(0f, w - countW - 6f));

            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            int countColor = MinimalTheme.blend(0xFF3D3D4A, 0xFF8C8C9E, mix);
            MinimalTheme.drawText(font, label, x, y + 1f, labelColor);
            MinimalTheme.drawText(font, countText, x + w - countW, y + 1f, countColor);

            float boxY = y + HEADER_H;
            float extraH = modes.length == 0 ? 0f : expandAnim * (modes.length * OPTION_H + 7f);
            float containerH = SUMMARY_H + extraH;
            float containerBottom = boxY + containerH;

            boolean boxHovered = inside(mx, my, x, boxY, w, SUMMARY_H);
            int bgDisabled = MinimalTheme.withAlpha(MinimalTheme.controlBg(), 0.52f);
            int bg = MinimalTheme.blend(bgDisabled, MinimalTheme.controlBg(), mix);
            int borderEnabled = expanded
                    ? MinimalTheme.withAlpha(accentRgb, 0.28f)
                    : (boxHovered ? 0x26FFFFFF : 0x16FFFFFF);
            int border = MinimalTheme.blend(0x0CFFFFFF, borderEnabled, mix);
            MinimalRenderer.drawRoundedRectBorder(x, boxY, w, containerH, BOX_RADIUS, 1f, bg, border);

            String currentText = MinimalTheme.fit(font, safeModeLabel(modes, selectedIdx), Math.max(0f, w - 26f));
            float textH = MinimalTheme.textHeight(font);
            int summaryColor = MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, mix);
            MinimalTheme.drawText(font, currentText, x + 8f, boxY + (SUMMARY_H - textH) * 0.5f, summaryColor);

            int caretColor = MinimalTheme.blend(0xFF3E3E4C, expanded ? MinimalTheme.textSecondary() : 0xFF8E8E9E, mix);
            MinimalRenderer.drawCaret(x + w - 11f, boxY + 12f, 3.2f, expanded, caretColor);

            if (expandAnim > 0.02f && modes.length > 0) {
                int dividerColor = MinimalTheme.withAlpha(
                        MinimalTheme.blend(0x08FFFFFF, MinimalTheme.DIVIDER, mix),
                        expandAnim
                );
                MinimalRenderer.drawRoundedRect(x + 8f, y + 41.5f, Math.max(0f, w - 16f), 1f, 0.5f, dividerColor);

                float rowAlpha = clamp01(expandAnim * 1.35f);
                for (int i = 0; i < modes.length; i++) {
                    float rowY = y + COLLAPSED_H + i * OPTION_H;
                    if (rowY + 14f > containerBottom) {
                        break;
                    }
                    boolean selected = i == selectedIdx;
                    boolean rowHovered = expanded && inside(mx, my, x, rowY, w, OPTION_H);
                    if (rowHovered) {
                        int hoverBg = MinimalTheme.withAlpha(0xFFFFFFFF, (0.025f + 0.03f * mix) * rowAlpha);
                        MinimalRenderer.drawRoundedRect(x + 3f, rowY + 1f, Math.max(0f, w - 6f), OPTION_H - 2f, 4f, hoverBg);
                    }
                    String optText = MinimalTheme.fit(font, safeModeLabel(modes, i), Math.max(0f, w - (selected ? 26f : 16f)));
                    int optBaseColor = selected
                            ? MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, mix)
                            : MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
                    MinimalTheme.drawText(
                            font,
                            optText,
                            x + 8f,
                            rowY + (OPTION_H - textH) * 0.5f,
                            MinimalTheme.withAlpha(optBaseColor, rowAlpha)
                    );
                    if (selected) {
                        float dotX = x + w - 11f;
                        float dotY = rowY + OPTION_H * 0.5f;
                        if (mix > 0.02f) {
                            MinimalRenderer.drawRadialGlow(dotX, dotY, 5.5f, accentRgb, 0.22f * mix * rowAlpha);
                        }
                        int dotColor = MinimalTheme.blend(0xFF454554, accentRgb, mix);
                        MinimalRenderer.drawCircle(dotX, dotY, 2f, MinimalTheme.withAlpha(dotColor, rowAlpha));
                    }
                }
            }
        }

        @Override
        public boolean mouseClicked(float mx, float my, int button, float x, float y, float w) {
            float boxY = y + HEADER_H;
            String[] modes = safeModes();
            if (inside(mx, my, x, boxY, w, SUMMARY_H)) {
                if (button == 0) {
                    if (modes.length > 0) {
                        expanded = !expanded;
                    }
                    return true;
                }
                if (button == 1) {
                    if (modes.length > 0) {
                        modeProperty.nextMode();
                    }
                    return true;
                }
            }
            if (expanded && button == 0 && modes.length > 0) {
                for (int i = 0; i < modes.length; i++) {
                    float rowY = y + COLLAPSED_H + i * OPTION_H;
                    if (inside(mx, my, x, rowY, w, OPTION_H)) {
                        modeProperty.setValue(i);
                        return true;
                    }
                }
            }
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // ColorControl (ColorProperty with collapsible HSV square & hue bar)
    // -------------------------------------------------------------------------

    static final class ColorControl extends MinimalSettingControl {
        private static final float COLLAPSED_H = 22f;
        private static final float EXPANDED_EXTRA_H = 96f;
        private static final float SWATCH_SIZE = 14f;
        private static final float SWATCH_RADIUS = 4f;
        private static final float SV_OFFSET_Y = 26f;
        private static final float SV_H = 68f;
        private static final float HUE_OFFSET_Y = 100f;
        private static final float HUE_H = 9f;

        private final ColorProperty colorProperty;
        private boolean expanded;
        private float expandAnim;
        private boolean draggingSv;
        private boolean draggingHue;
        private float hue;
        private float sat;
        private float val;
        private int lastSyncedRgb = -1;

        ColorControl(ColorProperty property) {
            super(property);
            this.colorProperty = property;
            syncFromProperty();
        }

        private int currentRgb() {
            Integer v = colorProperty.getValue();
            return (v != null ? v : 0xFFFFFF) & 0xFFFFFF;
        }

        private void syncFromProperty() {
            int rgb = currentRgb();
            this.lastSyncedRgb = rgb;
            float[] hsv = MinimalTheme.rgbToHsv(rgb);
            if (hsv != null && hsv.length >= 3) {
                this.hue = clamp01(hsv[0]);
                this.sat = clamp01(hsv[1]);
                this.val = clamp01(hsv[2]);
            }
        }

        private void applyHsv() {
            int rgb = MinimalTheme.hsvToRgb(hue, sat, val) & 0xFFFFFF;
            colorProperty.setValue(rgb);
            this.lastSyncedRgb = currentRgb();
        }

        @Override
        public boolean isDragging() {
            return draggingSv || draggingHue;
        }

        @Override
        public float getHeight() {
            return COLLAPSED_H + expandAnim * EXPANDED_EXTRA_H;
        }

        @Override
        public void updateAnimation(float delta) {
            expandAnim = AnimationUtil.animateSmooth(expanded ? 1f : 0f, expandAnim, 16f, safeDelta(delta));
            if (!draggingSv && !draggingHue && currentRgb() != lastSyncedRgb) {
                syncFromProperty();
            }
        }

        @Override
        public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix) {
            float mix = clamp01(enabledMix);
            float svY = y + SV_OFFSET_Y;
            float hueY = y + HUE_OFFSET_Y;

            if (draggingSv && w > 0f) {
                sat = clamp01((mx - x) / w);
                val = 1f - clamp01((my - svY) / SV_H);
                applyHsv();
            } else if (draggingHue && w > 0f) {
                hue = clamp01((mx - x) / w);
                applyHsv();
            } else if (currentRgb() != lastSyncedRgb) {
                syncFromProperty();
            }

            FontRenderer font = MinimalTheme.bodyFont();
            float textH = MinimalTheme.textHeight(font);
            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            String label = MinimalTheme.fit(font, safeName(colorProperty), Math.max(0f, w - SWATCH_SIZE - 8f));
            MinimalTheme.drawText(font, label, x, y + (COLLAPSED_H - textH) * 0.5f, labelColor);

            float swatchX = x + w - SWATCH_SIZE;
            float swatchY = y + (COLLAPSED_H - SWATCH_SIZE) * 0.5f;
            int rawColor = 0xFF000000 | currentRgb();
            int swatchColor = MinimalTheme.blend(MinimalTheme.textDisabled(), rawColor, 0.28f + 0.72f * mix);
            boolean rowHovered = inside(mx, my, x, y, w, COLLAPSED_H);
            int swatchBorder = expanded
                    ? MinimalTheme.blend(0x30FFFFFF, accentRgb, 0.55f * mix)
                    : MinimalTheme.withAlpha(0xFFFFFFFF, (rowHovered ? 0.30f : 0.18f) * (0.5f + 0.5f * mix));
            MinimalRenderer.drawRoundedRectBorder(swatchX, swatchY, SWATCH_SIZE, SWATCH_SIZE, SWATCH_RADIUS, 1f, swatchColor, swatchBorder);

            float curBottom = y + getHeight();
            if (expanded || expandAnim > 0.05f) {
                if (curBottom >= svY + SV_H - 2f && w > 0f) {
                    MinimalRenderer.drawHsvSquare(x, svY, w, SV_H, hue);
                    float rx = x + sat * w;
                    float ry = svY + (1f - val) * SV_H;
                    MinimalRenderer.drawCircleOutline(rx, ry, 4.2f, 1.2f, 0xCC000000);
                    MinimalRenderer.drawCircleOutline(rx, ry, 3.2f, 1.2f, 0xFFFFFFFF);
                    if (mix < 0.98f) {
                        MinimalRenderer.drawRoundedRect(x, svY, w, SV_H, 5f, MinimalTheme.withAlpha(0xFF101017, (1f - mix) * 0.55f));
                    }
                }
                if (curBottom >= hueY + HUE_H - 1f && w > 0f) {
                    MinimalRenderer.drawHueBar(x, hueY, w, HUE_H);
                    float hx = x + hue * w;
                    float hy = hueY + HUE_H * 0.5f;
                    MinimalRenderer.drawCircle(hx, hy, 4.3f, 0xFFF2F2F7);
                    MinimalRenderer.drawCircleOutline(hx, hy, 4.3f, 1f, 0xAA000000);
                    if (mix < 0.98f) {
                        MinimalRenderer.drawRoundedRect(x, hueY, w, HUE_H, HUE_H * 0.5f, MinimalTheme.withAlpha(0xFF101017, (1f - mix) * 0.55f));
                    }
                }
            }
        }

        @Override
        public boolean mouseClicked(float mx, float my, int button, float x, float y, float w) {
            if (button != 0) {
                return false;
            }
            if (inside(mx, my, x, y, w, COLLAPSED_H)) {
                expanded = !expanded;
                return true;
            }
            if (expanded && w > 0f) {
                float svY = y + SV_OFFSET_Y;
                if (inside(mx, my, x, svY, w, SV_H)) {
                    draggingSv = true;
                    sat = clamp01((mx - x) / w);
                    val = 1f - clamp01((my - svY) / SV_H);
                    applyHsv();
                    return true;
                }
                float hueY = y + HUE_OFFSET_Y;
                if (inside(mx, my, x, hueY, w, HUE_H)) {
                    draggingHue = true;
                    hue = clamp01((mx - x) / w);
                    applyHsv();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void mouseReleased() {
            draggingSv = false;
            draggingHue = false;
        }
    }

    // -------------------------------------------------------------------------
    // TextControl (TextProperty & ItemListProperty)
    // -------------------------------------------------------------------------

    static final class TextControl extends MinimalSettingControl {
        private static final float HEIGHT = 40f;
        private static final float BOX_Y_OFFSET = 15f;
        private static final float BOX_H = 22f;
        private static final float BOX_RADIUS = 5f;
        private static final int MAX_LENGTH = 256;

        private final TextProperty textProperty;
        private boolean editing;

        TextControl(TextProperty property) {
            super(property);
            this.textProperty = property;
        }

        private String safeValue() {
            String value = textProperty.getValue();
            return value != null ? value : "";
        }

        @Override
        public boolean isTyping() {
            return editing;
        }

        @Override
        public float getHeight() {
            return HEIGHT;
        }

        @Override
        public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix) {
            float mix = clamp01(enabledMix);
            FontRenderer font = MinimalTheme.bodyFont();
            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            MinimalTheme.drawText(font, MinimalTheme.fit(font, safeName(textProperty), w), x, y + 2f, labelColor);

            float boxY = y + BOX_Y_OFFSET;
            boolean hovered = inside(mx, my, x, boxY, w, BOX_H);
            int bg = MinimalTheme.blend(MinimalTheme.withAlpha(MinimalTheme.controlBg(), 0.52f), MinimalTheme.controlBg(), mix);
            int border = editing
                    ? MinimalTheme.blend(MinimalTheme.withAlpha(accentRgb, 0.55f), accentRgb, mix)
                    : MinimalTheme.blend(0x0CFFFFFF, hovered ? 0x26FFFFFF : 0x16FFFFFF, mix);
            MinimalRenderer.drawRoundedRectBorder(x, boxY, w, BOX_H, BOX_RADIUS, 1f, bg, border);

            String raw = safeValue();
            float maxTextW = Math.max(0f, w - 12f);
            String display;
            if (editing) {
                String suffix = isCursorVisible() ? "|" : "";
                display = fitTail(font, raw, Math.max(0f, maxTextW - MinimalTheme.textWidth(font, "|"))) + suffix;
            } else {
                display = MinimalTheme.fit(font, raw, maxTextW);
            }

            float textH = MinimalTheme.textHeight(font);
            int textColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textPrimary(), editing ? Math.max(mix, 0.85f) : mix);
            MinimalTheme.drawText(font, display, x + 6f, boxY + (BOX_H - textH) * 0.5f, textColor);
        }

        private static String fitTail(FontRenderer font, String text, float maxW) {
            if (text.isEmpty() || MinimalTheme.textWidth(font, text) <= maxW) {
                return text;
            }
            int start = 0;
            while (start < text.length() && MinimalTheme.textWidth(font, text.substring(start)) > maxW) {
                start++;
            }
            return text.substring(start);
        }

        @Override
        public boolean mouseClicked(float mx, float my, int button, float x, float y, float w) {
            if (button == 0 && inside(mx, my, x, y + BOX_Y_OFFSET, w, BOX_H)) {
                editing = true;
                return true;
            }
            editing = false;
            return false;
        }

        @Override
        public boolean keyTyped(char typedChar, int keyCode) {
            if (!editing) {
                return false;
            }
            if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                editing = false;
                return true;
            }
            String value = safeValue();
            if (keyCode == Keyboard.KEY_BACK) {
                if (!value.isEmpty()) {
                    textProperty.setValue(value.substring(0, value.length() - 1));
                }
                return true;
            }
            if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && value.length() < MAX_LENGTH) {
                textProperty.setValue(value + typedChar);
                return true;
            }
            return true;
        }

        @Override
        void clearFocus() {
            editing = false;
        }
    }

    // -------------------------------------------------------------------------
    // ItemSelectorControl (ItemSelectorProperty with nested dropdown & HSV)
    // -------------------------------------------------------------------------

    static final class ItemSelectorControl extends MinimalSettingControl {
        private static final float HEADER_H = 16f;
        private static final float SUMMARY_H = 24f;
        private static final float COLLAPSED_H = 44f;
        private static final float INNER_PAD = 6f;
        private static final float SUB_HEADER_H = 14f;
        private static final float SUB_BOX_H = 22f;
        private static final float ITEM_ROW_H = 19f;
        private static final float PAGE_BAR_H = 18f;
        private static final float TOGGLE_H = 20f;
        private static final float CHECK_SIZE = 10f;
        private static final float COLOR_HDR_H = 16f;
        private static final float SV_H = 56f;
        private static final float HUE_H = 8f;
        private static final float SECTION_GAP = 5f;
        private static final int VISIBLE_ROWS = 6;

        private final ItemSelectorProperty itemProperty;
        private boolean mainExpanded;
        private boolean subExpanded;
        private float mainExpandAnim;
        private int page;
        private boolean draggingSv;
        private boolean draggingHue;
        private float hue;
        private float sat;
        private float val;
        private String lastEntryId;
        private int lastSyncedRgb = -1;

        ItemSelectorControl(ItemSelectorProperty property) {
            super(property);
            this.itemProperty = property;
            syncFromSelected();
        }

        private List<ItemSelectorProperty.ItemEntry> safeEntries() {
            List<ItemSelectorProperty.ItemEntry> entries = itemProperty.getEntries();
            return entries != null ? entries : Collections.<ItemSelectorProperty.ItemEntry>emptyList();
        }

        private int pageCount(int total) {
            if (total <= VISIBLE_ROWS) {
                return 1;
            }
            return (total + VISIBLE_ROWS - 1) / VISIBLE_ROWS;
        }

        private void clampPage(int total) {
            int maxPage = Math.max(0, pageCount(total) - 1);
            if (page < 0) {
                page = 0;
            } else if (page > maxPage) {
                page = maxPage;
            }
        }

        private void syncFromSelected() {
            ItemSelectorProperty.ItemEntry entry = itemProperty.getSelectedEntry();
            if (entry == null) {
                lastEntryId = null;
                lastSyncedRgb = -1;
                return;
            }
            int rgb = entry.customColor & 0xFFFFFF;
            lastEntryId = entry.id;
            lastSyncedRgb = rgb;
            float[] hsv = MinimalTheme.rgbToHsv(rgb);
            if (hsv != null && hsv.length >= 3) {
                hue = clamp01(hsv[0]);
                sat = clamp01(hsv[1]);
                val = clamp01(hsv[2]);
            }
        }

        private void ensureSynced() {
            if (draggingSv || draggingHue) {
                return;
            }
            ItemSelectorProperty.ItemEntry entry = itemProperty.getSelectedEntry();
            if (entry == null) {
                lastEntryId = null;
                lastSyncedRgb = -1;
                return;
            }
            int rgb = entry.customColor & 0xFFFFFF;
            if (lastEntryId == null || !lastEntryId.equals(entry.id) || lastSyncedRgb != rgb) {
                syncFromSelected();
            }
        }

        private void applyCustomColor(ItemSelectorProperty.ItemEntry entry) {
            if (entry == null) {
                return;
            }
            int rgb = MinimalTheme.hsvToRgb(hue, sat, val) & 0xFFFFFF;
            itemProperty.setItemCustomColor(entry.id, rgb);
            lastEntryId = entry.id;
            lastSyncedRgb = entry.customColor & 0xFFFFFF;
        }

        private float subListHeight(int total) {
            if (!subExpanded || total <= 0) {
                return 0f;
            }
            int rows = Math.min(VISIBLE_ROWS, total);
            float h = 4f + rows * ITEM_ROW_H;
            if (total > VISIBLE_ROWS) {
                h += PAGE_BAR_H;
            }
            return h + 2f;
        }

        private float expandedBodyHeight() {
            List<ItemSelectorProperty.ItemEntry> entries = safeEntries();
            int total = entries.size();
            float h = INNER_PAD; // top padding below divider
            h += SUB_HEADER_H + SUB_BOX_H;
            h += subListHeight(total);
            ItemSelectorProperty.ItemEntry selected = itemProperty.getSelectedEntry();
            if (selected != null) {
                h += SECTION_GAP + TOGGLE_H; // Highlight
                h += TOGGLE_H; // Auto Color
                if (!selected.autoColor) {
                    h += 3f + COLOR_HDR_H + 3f + SV_H + 6f + HUE_H + 4f;
                }
            }
            h += INNER_PAD;
            return h;
        }

        @Override
        public boolean isDragging() {
            return draggingSv || draggingHue;
        }

        @Override
        public float getHeight() {
            if (mainExpandAnim <= 0.001f && !mainExpanded) {
                return COLLAPSED_H;
            }
            return COLLAPSED_H + mainExpandAnim * expandedBodyHeight();
        }

        @Override
        public void updateAnimation(float delta) {
            mainExpandAnim = AnimationUtil.animateSmooth(mainExpanded ? 1f : 0f, mainExpandAnim, 18f, safeDelta(delta));
            ensureSynced();
        }

        @Override
        public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, float enabledMix) {
            float mix = clamp01(enabledMix);
            List<ItemSelectorProperty.ItemEntry> entries = safeEntries();
            int total = entries.size();
            clampPage(total);
            ItemSelectorProperty.ItemEntry selected = itemProperty.getSelectedEntry();
            ensureSynced();

            FontRenderer font = MinimalTheme.bodyFont();
            FontRenderer small = MinimalTheme.smallFont();
            float textH = MinimalTheme.textHeight(font);
            float smallH = MinimalTheme.textHeight(small);

            // Header label + selected count
            String countText = itemProperty.getEnabledCount() + " selected";
            float countW = MinimalTheme.textWidth(font, countText);
            String label = MinimalTheme.fit(font, safeName(itemProperty), Math.max(0f, w - countW - 6f));
            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            int countColor = MinimalTheme.blend(0xFF3D3D4A, 0xFF8C8C9E, mix);
            MinimalTheme.drawText(font, label, x, y + 1f, labelColor);
            MinimalTheme.drawText(font, countText, x + w - countW, y + 1f, countColor);

            float boxY = y + HEADER_H;
            float bodyH = expandedBodyHeight();
            float containerH = SUMMARY_H + mainExpandAnim * bodyH;
            float containerBottom = boxY + containerH;

            boolean boxHovered = inside(mx, my, x, boxY, w, SUMMARY_H);
            int bgDisabled = MinimalTheme.withAlpha(MinimalTheme.controlBg(), 0.52f);
            int bg = MinimalTheme.blend(bgDisabled, MinimalTheme.controlBg(), mix);
            int borderEnabled = mainExpanded
                    ? MinimalTheme.withAlpha(accentRgb, 0.30f)
                    : (boxHovered ? 0x26FFFFFF : 0x16FFFFFF);
            int border = MinimalTheme.blend(0x0CFFFFFF, borderEnabled, mix);
            MinimalRenderer.drawRoundedRectBorder(x, boxY, w, containerH, 5f, 1f, bg, border);

            // Main summary row
            String summaryText = MinimalTheme.fit(font, itemProperty.getEnabledCount() + " selected", Math.max(0f, w - 26f));
            int summaryColor = MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, mix);
            MinimalTheme.drawText(font, summaryText, x + 8f, boxY + (SUMMARY_H - textH) * 0.5f, summaryColor);
            int caretColor = MinimalTheme.blend(0xFF3E3E4C, mainExpanded ? MinimalTheme.textSecondary() : 0xFF8E8E9E, mix);
            MinimalRenderer.drawCaret(x + w - 11f, boxY + 12f, 3.2f, mainExpanded, caretColor);

            if (mainExpandAnim <= 0.04f) {
                return;
            }

            float innerX = x + INNER_PAD;
            float innerW = Math.max(0f, w - INNER_PAD * 2f);
            int dividerColor = MinimalTheme.withAlpha(
                    MinimalTheme.blend(0x08FFFFFF, MinimalTheme.DIVIDER, mix),
                    mainExpandAnim
            );
            MinimalRenderer.drawRoundedRect(x + 8f, boxY + SUMMARY_H + 0.5f, Math.max(0f, w - 16f), 1f, 0.5f, dividerColor);

            float cy = y + COLLAPSED_H + INNER_PAD;
            if (cy + SUB_HEADER_H + SUB_BOX_H > containerBottom + 1f) {
                return;
            }

            // Nested Sub-Dropdown header
            MinimalTheme.drawText(small, "Select Item", innerX, cy + (SUB_HEADER_H - smallH) * 0.5f,
                    MinimalTheme.blend(MinimalTheme.textDisabled(), 0xFF8C8C9E, mix));
            cy += SUB_HEADER_H;

            boolean subHovered = mainExpanded && inside(mx, my, innerX, cy, innerW, SUB_BOX_H);
            int subBorder = subExpanded
                    ? MinimalTheme.blend(0x28FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.45f), mix)
                    : MinimalTheme.blend(0x0EFFFFFF, subHovered ? 0x2AFFFFFF : 0x18FFFFFF, mix);
            int subBg = MinimalTheme.blend(0x6609090F, 0xB809090F, mix);
            float listH = subListHeight(total);
            MinimalRenderer.drawRoundedRectBorder(innerX, cy, innerW, SUB_BOX_H + listH, 4.5f, 1f, subBg, subBorder);

            float swatchR = 3.8f;
            float activeDotX = innerX + 9f;
            float activeDotY = cy + SUB_BOX_H * 0.5f;
            if (selected != null) {
                int dotCol = MinimalTheme.blend(MinimalTheme.textDisabled(), 0xFF000000 | (selected.customColor & 0xFFFFFF), 0.35f + 0.65f * mix);
                MinimalRenderer.drawCircle(activeDotX, activeDotY, swatchR, dotCol);
                MinimalRenderer.drawCircleOutline(activeDotX, activeDotY, swatchR, 0.8f, 0x33FFFFFF);
                String nameStr = selected.displayName != null ? selected.displayName : selected.id;
                float nameMaxW = Math.max(0f, innerW - (selected.autoColor ? 42f : 32f));
                MinimalTheme.drawText(font, MinimalTheme.fit(font, nameStr, nameMaxW),
                        innerX + 18f, cy + (SUB_BOX_H - textH) * 0.5f,
                        MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textPrimary(), mix));
                if (selected.autoColor) {
                    MinimalTheme.drawText(small, "A", innerX + innerW - 22f, cy + (SUB_BOX_H - smallH) * 0.5f,
                            MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, mix));
                }
            } else {
                MinimalTheme.drawText(font, "No items", innerX + 8f, cy + (SUB_BOX_H - textH) * 0.5f, MinimalTheme.textDisabled());
            }
            MinimalRenderer.drawCaret(innerX + innerW - 9f, cy + SUB_BOX_H * 0.5f, 2.8f, subExpanded, caretColor);
            cy += SUB_BOX_H;

            // Paged nested item list
            if (subExpanded && total > 0 && cy + 4f < containerBottom) {
                MinimalRenderer.drawRoundedRect(innerX + 5f, cy, Math.max(0f, innerW - 10f), 1f, 0.5f, dividerColor);
                float rowY = cy + 3f;
                int start = page * VISIBLE_ROWS;
                int end = Math.min(total, start + VISIBLE_ROWS);
                int selIdx = itemProperty.getSelectedEntryIndex();

                for (int i = start; i < end; i++) {
                    if (rowY + ITEM_ROW_H > containerBottom + 1f) {
                        break;
                    }
                    ItemSelectorProperty.ItemEntry entry = entries.get(i);
                    boolean isSel = i == selIdx;
                    boolean rHover = mainExpanded && inside(mx, my, innerX + 2f, rowY, Math.max(0f, innerW - 4f), ITEM_ROW_H);
                    if (isSel || rHover) {
                        int rowFill = isSel
                                ? MinimalTheme.withAlpha(accentRgb, 0.14f * mix + 0.04f)
                                : MinimalTheme.withAlpha(0xFFFFFFFF, 0.045f);
                        MinimalRenderer.drawRoundedRect(innerX + 2f, rowY + 1f, Math.max(0f, innerW - 4f), ITEM_ROW_H - 2f, 3.5f, rowFill);
                    }

                    // Checkbox on left
                    float cbX = innerX + 6f;
                    float cbY = rowY + (ITEM_ROW_H - CHECK_SIZE) * 0.5f;
                    drawMiniCheckbox(cbX, cbY, CHECK_SIZE, entry.enabled, accentRgb, mix);

                    // Color swatch dot (+ "A" if autoColor) on right
                    float dotX = innerX + innerW - 10f;
                    float dotY = rowY + ITEM_ROW_H * 0.5f;
                    int dotRgb = 0xFF000000 | (entry.customColor & 0xFFFFFF);
                    MinimalRenderer.drawCircle(dotX, dotY, 3.2f, MinimalTheme.blend(MinimalTheme.textDisabled(), dotRgb, 0.35f + 0.65f * mix));
                    MinimalRenderer.drawCircleOutline(dotX, dotY, 3.2f, 0.7f, 0x30FFFFFF);
                    float rightReserve = entry.autoColor ? 26f : 18f;
                    if (entry.autoColor) {
                        MinimalTheme.drawText(small, "A", innerX + innerW - 22f, rowY + (ITEM_ROW_H - smallH) * 0.5f,
                                MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, mix));
                    }

                    String rowLabel = entry.displayName != null ? entry.displayName : entry.id;
                    int rowColor = isSel
                            ? MinimalTheme.blend(MinimalTheme.textDisabled(), accentRgb, mix)
                            : MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
                    MinimalTheme.drawText(small, MinimalTheme.fit(small, rowLabel, Math.max(0f, innerW - 20f - rightReserve)),
                            cbX + CHECK_SIZE + 5f, rowY + (ITEM_ROW_H - smallH) * 0.5f, rowColor);
                    rowY += ITEM_ROW_H;
                }

                if (total > VISIBLE_ROWS && rowY + PAGE_BAR_H <= containerBottom + 1f) {
                    int pages = pageCount(total);
                    String pageLabel = (page + 1) + "/" + pages;
                    float pw = MinimalTheme.textWidth(small, pageLabel);
                    float btnW = 22f;
                    boolean prevHover = page > 0 && inside(mx, my, innerX + 2f, rowY, btnW, PAGE_BAR_H);
                    boolean nextHover = page + 1 < pages && inside(mx, my, innerX + innerW - btnW - 2f, rowY, btnW, PAGE_BAR_H);
                    int prevCol = page > 0 ? (prevHover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary()) : MinimalTheme.textDisabled();
                    int nextCol = page + 1 < pages ? (nextHover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary()) : MinimalTheme.textDisabled();
                    MinimalTheme.drawText(small, "<", innerX + 9f, rowY + (PAGE_BAR_H - smallH) * 0.5f, prevCol);
                    MinimalTheme.drawText(small, pageLabel, innerX + (innerW - pw) * 0.5f, rowY + (PAGE_BAR_H - smallH) * 0.5f,
                            MinimalTheme.blend(MinimalTheme.textDisabled(), 0xFF8C8C9E, mix));
                    MinimalTheme.drawText(small, ">", innerX + innerW - 14f, rowY + (PAGE_BAR_H - smallH) * 0.5f, nextCol);
                }

                cy += listH;
            }

            // Selected item settings
            if (selected == null) {
                return;
            }
            cy += SECTION_GAP;

            if (cy + TOGGLE_H <= containerBottom + 1f) {
                drawMiniToggleRow(innerX, cy, innerW, "Highlight", selected.enabled, accentRgb, mix, font, textH);
                cy += TOGGLE_H;
            }
            if (cy + TOGGLE_H <= containerBottom + 1f) {
                drawMiniToggleRow(innerX, cy, innerW, "Auto Color", selected.autoColor, accentRgb, mix, font, textH);
                cy += TOGGLE_H;
            }

            if (!selected.autoColor) {
                cy += 3f;
                float svY = cy + COLOR_HDR_H + 3f;
                float hueY = svY + SV_H + 6f;

                if (draggingSv && innerW > 0f) {
                    sat = clamp01((mx - innerX) / innerW);
                    val = 1f - clamp01((my - svY) / SV_H);
                    applyCustomColor(selected);
                } else if (draggingHue && innerW > 0f) {
                    hue = clamp01((mx - innerX) / innerW);
                    applyCustomColor(selected);
                }

                if (cy + COLOR_HDR_H <= containerBottom + 1f) {
                    String hex = MinimalTheme.formatHex(selected.customColor & 0xFFFFFF);
                    MinimalTheme.drawText(small, "Color", innerX, cy + (COLOR_HDR_H - smallH) * 0.5f,
                            MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix));
                    float hexW = MinimalTheme.textWidth(small, hex);
                    MinimalTheme.drawText(small, hex, innerX + innerW - 16f - hexW, cy + (COLOR_HDR_H - smallH) * 0.5f,
                            MinimalTheme.blend(MinimalTheme.textDisabled(), 0xFF9C9CB0, mix));
                    MinimalRenderer.drawRoundedRectBorder(innerX + innerW - 12f, cy + (COLOR_HDR_H - 12f) * 0.5f,
                            12f, 12f, 3f, 1f, 0xFF000000 | (selected.customColor & 0xFFFFFF), 0x30FFFFFF);
                }

                if (svY + SV_H <= containerBottom + 1f && innerW > 0f) {
                    MinimalRenderer.drawHsvSquare(innerX, svY, innerW, SV_H, hue);
                    float rx = innerX + sat * innerW;
                    float ry = svY + (1f - val) * SV_H;
                    MinimalRenderer.drawCircleOutline(rx, ry, 3.8f, 1.1f, 0xCC000000);
                    MinimalRenderer.drawCircleOutline(rx, ry, 2.8f, 1.1f, 0xFFFFFFFF);
                    if (mix < 0.98f) {
                        MinimalRenderer.drawRoundedRect(innerX, svY, innerW, SV_H, 5f,
                                MinimalTheme.withAlpha(0xFF101017, (1f - mix) * 0.55f));
                    }
                }

                if (hueY + HUE_H <= containerBottom + 1f && innerW > 0f) {
                    MinimalRenderer.drawHueBar(innerX, hueY, innerW, HUE_H);
                    float hx = innerX + hue * innerW;
                    float hy = hueY + HUE_H * 0.5f;
                    MinimalRenderer.drawCircle(hx, hy, 4.0f, 0xFFF2F2F7);
                    MinimalRenderer.drawCircleOutline(hx, hy, 4.0f, 1f, 0xAA000000);
                    if (mix < 0.98f) {
                        MinimalRenderer.drawRoundedRect(innerX, hueY, innerW, HUE_H, HUE_H * 0.5f,
                                MinimalTheme.withAlpha(0xFF101017, (1f - mix) * 0.55f));
                    }
                }
            }
        }

        private void drawMiniToggleRow(float x, float y, float w, String label, boolean checked, int accentRgb, float mix, FontRenderer font, float textH) {
            int labelColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
            MinimalTheme.drawText(font, MinimalTheme.fit(font, label, Math.max(0f, w - 18f)),
                    x, y + (TOGGLE_H - textH) * 0.5f, labelColor);
            drawMiniCheckbox(x + w - CHECK_SIZE, y + (TOGGLE_H - CHECK_SIZE) * 0.5f, CHECK_SIZE, checked, accentRgb, mix);
        }

        private void drawMiniCheckbox(float x, float y, float size, boolean checked, int accentRgb, float mix) {
            int fill = checked
                    ? MinimalTheme.withAlpha(accentRgb, 0.22f * (0.3f + 0.7f * mix))
                    : MinimalTheme.withAlpha(0xFF1A1A26, 0.55f);
            int border = checked
                    ? MinimalTheme.blend(0xFF3A3A48, accentRgb, 0.85f * mix + 0.15f)
                    : MinimalTheme.withAlpha(0xFFFFFFFF, 0.16f);
            MinimalRenderer.drawRoundedRectBorder(x, y, size, size, 3f, 1f, fill, border);
            if (checked) {
                MinimalRenderer.drawCircle(x + size * 0.5f, y + size * 0.5f, 2.0f,
                        MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.lighten(accentRgb, 0.25f), mix));
            }
        }

        @Override
        public boolean mouseClicked(float mx, float my, int button, float x, float y, float w) {
            if (button != 0) {
                return false;
            }
            float boxY = y + HEADER_H;
            if (inside(mx, my, x, boxY, w, SUMMARY_H)) {
                mainExpanded = !mainExpanded;
                if (!mainExpanded) {
                    subExpanded = false;
                }
                return true;
            }
            if (!mainExpanded) {
                return false;
            }

            List<ItemSelectorProperty.ItemEntry> entries = safeEntries();
            int total = entries.size();
            clampPage(total);
            float innerX = x + INNER_PAD;
            float innerW = Math.max(0f, w - INNER_PAD * 2f);
            float cy = y + COLLAPSED_H + INNER_PAD + SUB_HEADER_H;

            // Nested Sub-Dropdown toggle
            if (inside(mx, my, innerX, cy, innerW, SUB_BOX_H)) {
                if (total > 0) {
                    subExpanded = !subExpanded;
                }
                return true;
            }
            cy += SUB_BOX_H;

            // Paged nested list hits
            if (subExpanded && total > 0) {
                float rowY = cy + 3f;
                int start = page * VISIBLE_ROWS;
                int end = Math.min(total, start + VISIBLE_ROWS);
                for (int i = start; i < end; i++) {
                    if (inside(mx, my, innerX, rowY, innerW, ITEM_ROW_H)) {
                        ItemSelectorProperty.ItemEntry entry = entries.get(i);
                        float cbHitRight = innerX + 6f + CHECK_SIZE + 5f;
                        if (mx <= cbHitRight) {
                            itemProperty.setItemEnabled(entry.id, !entry.enabled);
                        } else {
                            itemProperty.setSelectedEntryIndex(i);
                            subExpanded = false;
                            syncFromSelected();
                        }
                        return true;
                    }
                    rowY += ITEM_ROW_H;
                }
                if (total > VISIBLE_ROWS && inside(mx, my, innerX, rowY, innerW, PAGE_BAR_H)) {
                    int pages = pageCount(total);
                    float btnW = 24f;
                    if (mx <= innerX + btnW && page > 0) {
                        page--;
                    } else if (mx >= innerX + innerW - btnW && page + 1 < pages) {
                        page++;
                    }
                    return true;
                }
                cy += subListHeight(total);
            }

            ItemSelectorProperty.ItemEntry selected = itemProperty.getSelectedEntry();
            if (selected == null) {
                return false;
            }

            cy += SECTION_GAP;
            if (inside(mx, my, innerX, cy, innerW, TOGGLE_H)) {
                itemProperty.setItemEnabled(selected.id, !selected.enabled);
                return true;
            }
            cy += TOGGLE_H;

            if (inside(mx, my, innerX, cy, innerW, TOGGLE_H)) {
                itemProperty.setItemAutoColor(selected.id, !selected.autoColor);
                syncFromSelected();
                return true;
            }
            cy += TOGGLE_H;

            if (!selected.autoColor && innerW > 0f) {
                float svY = cy + 3f + COLOR_HDR_H + 3f;
                if (inside(mx, my, innerX, svY, innerW, SV_H)) {
                    draggingSv = true;
                    sat = clamp01((mx - innerX) / innerW);
                    val = 1f - clamp01((my - svY) / SV_H);
                    applyCustomColor(selected);
                    return true;
                }
                float hueY = svY + SV_H + 6f;
                if (inside(mx, my, innerX, hueY, innerW, HUE_H)) {
                    draggingHue = true;
                    hue = clamp01((mx - innerX) / innerW);
                    applyCustomColor(selected);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void mouseReleased() {
            draggingSv = false;
            draggingHue = false;
        }
    }
}
