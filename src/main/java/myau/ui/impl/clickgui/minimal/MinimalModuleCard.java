package myau.ui.impl.clickgui.minimal;

import myau.Myau;
import myau.module.Module;
import myau.property.Property;
import myau.util.AnimationUtil;
import myau.util.KeyBindUtil;
import myau.util.font.impl.FontRenderer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Expandable glowing module card for {@code MinimalClickGui}.
 *
 * <p>Never modifies GL scissor state so the outer scroll viewport scissor
 * remains intact. All layout, animation, and input methods are headless-safe.</p>
 */
public class MinimalModuleCard {

    public static final float HEADER_H = 36f;
    public static final float CARD_RADIUS = 8f;
    public static final float PAD_X = 12f;

    private static final float CONTROL_GAP = 5f;
    private static final float BODY_BOTTOM_PAD = 10f;
    private static final float SWITCH_W = 26f;
    private static final float SWITCH_H = 14f;
    private static final float SWITCH_R = 7f;
    private static final float BADGE_H = 16f;
    private static final float BADGE_MIN_W = 16f;
    private static final float BADGE_R = 4f;
    private static final float BADGE_SWITCH_GAP = 6f;

    private final Module module;
    private final List<MinimalSettingControl> controls = new ArrayList<MinimalSettingControl>();

    private boolean expanded;
    private float enabledAnim;
    private float hoverAnim;
    private float expandAnim;

    public MinimalModuleCard(Module module) {
        this.module = module;
        this.enabledAnim = module != null && module.isEnabled() ? 1f : 0f;
        if (module != null && Myau.propertyManager != null && Myau.propertyManager.properties != null) {
            List<Property<?>> props = Myau.propertyManager.properties.get(module);
            if (props != null) {
                for (Property<?> property : props) {
                    MinimalSettingControl control = MinimalSettingControl.create(property);
                    if (control != null) {
                        controls.add(control);
                    }
                }
            }
        }
    }

    public Module getModule() {
        return module;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public void setExpandedImmediate(boolean expanded) {
        this.expanded = expanded;
        this.expandAnim = expanded ? 1f : 0f;
    }

    public boolean hasVisibleSettings() {
        for (MinimalSettingControl control : controls) {
            if (control.isVisible()) {
                return true;
            }
        }
        return false;
    }

    public boolean isTyping() {
        for (MinimalSettingControl control : controls) {
            if (control.isVisible() && control.isTyping()) {
                return true;
            }
        }
        return false;
    }

    public boolean isDragging() {
        for (MinimalSettingControl control : controls) {
            if (control.isDragging()) {
                return true;
            }
        }
        return false;
    }

    public float getHeight() {
        float contentH = settingsContentHeight();
        if (contentH <= 0f) {
            return HEADER_H;
        }
        return HEADER_H + expandAnim * contentH;
    }

    private float settingsContentHeight() {
        float sum = 0f;
        int visibleCount = 0;
        for (MinimalSettingControl control : controls) {
            if (control.isVisible()) {
                if (visibleCount > 0) {
                    sum += CONTROL_GAP;
                }
                sum += control.getHeight();
                visibleCount++;
            }
        }
        return visibleCount == 0 ? 0f : sum + BODY_BOTTOM_PAD;
    }

    public void updateAnimations(float delta, boolean hovered) {
        float dt = Float.isNaN(delta) || Float.isInfinite(delta) || delta < 0f ? 0f : delta;
        float enabledTarget = module != null && module.isEnabled() ? 1f : 0f;
        enabledAnim = AnimationUtil.animateSmooth(enabledTarget, enabledAnim, 14f, dt);
        hoverAnim = AnimationUtil.animateSmooth(hovered ? 1f : 0f, hoverAnim, 16f, dt);
        expandAnim = AnimationUtil.animateSmooth((expanded && hasVisibleSettings()) ? 1f : 0f, expandAnim, 15f, dt);
        for (MinimalSettingControl control : controls) {
            control.updateAnimation(dt);
        }
    }

    public void draw(float x, float y, float w, float mx, float my, float delta, int accentRgb, boolean isBinding) {
        float h = getHeight();
        float mix = clamp01(enabledAnim);

        int baseColor = MinimalTheme.blend(MinimalTheme.cardBg(false), MinimalTheme.cardBg(true), mix);
        if (hoverAnim > 0.01f) {
            baseColor = MinimalTheme.blend(baseColor, MinimalTheme.lighten(baseColor, 0.08f), hoverAnim * 0.4f);
        }
        float cardR = MinimalTheme.cardRadius();
        if (MinimalTheme.isVape()) {
            int borderCol = MinimalTheme.blend(MinimalTheme.VAPE_WINDOW_BORDER, MinimalTheme.withAlpha(accentRgb, 0.75f), mix);
            MinimalRenderer.drawRoundedRectBorder(x, y, w, h, cardR, 0.8f, baseColor, borderCol);
            if (mix > 0.02f) {
                MinimalRenderer.drawRoundedRect(x + 6f, y + 1f, Math.max(0f, w - 12f), 1.5f, 0.75f,
                        MinimalTheme.withAlpha(accentRgb, mix * 0.88f));
            }
        } else if (MinimalTheme.isRise()) {
            int riseTint = MinimalTheme.blend(baseColor, MinimalTheme.withAlpha(accentRgb, 0.14f), mix * 0.65f);
            int borderCol = MinimalTheme.blend(0x16FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.48f), mix);
            MinimalRenderer.drawRoundedRectBorder(x, y, w, h, cardR, 0.85f, riseTint, borderCol);
        } else if (MinimalTheme.isAstolfo()) {
            int borderCol = MinimalTheme.blend(0x1CFFFFFF, MinimalTheme.withAlpha(accentRgb, 0.55f), mix);
            MinimalRenderer.drawRoundedRectBorder(x, y, w, h, cardR, 0.85f, baseColor, borderCol);
            if (mix > 0.02f) {
                MinimalRenderer.drawRoundedRect(x + 1f, y + 6f, 2f, Math.min(HEADER_H - 12f, h - 12f), 1f, MinimalTheme.withAlpha(accentRgb, mix * 0.9f));
            }
        } else {
            MinimalRenderer.drawGlowCard(x, y, w, h, cardR, baseColor, accentRgb, mix, w - 25f, HEADER_H * 0.5f);
        }

        // Header geometry
        float switchX = x + w - PAD_X - SWITCH_W;
        float switchY = y + (HEADER_H - SWITCH_H) * 0.5f;

        String keyText = formatKeyBadge(isBinding);
        FontRenderer smallFont = MinimalTheme.smallFont();
        float badgeW = computeBadgeWidth(smallFont, keyText);
        float badgeX = switchX - BADGE_SWITCH_GAP - badgeW;
        float badgeY = y + (HEADER_H - BADGE_H) * 0.5f;

        boolean holdMode = module != null && module.isHoldBind();
        float modeW = 14f;
        float modeX = badgeX - 4f - modeW;
        float modeY = badgeY;

        // Module title
        FontRenderer titleFont = MinimalTheme.titleFont();
        String moduleName = module != null && module.getName() != null ? module.getName() : "";
        float titleMaxW = Math.max(0f, modeX - 8f - (x + PAD_X));
        int titleColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textPrimary(), mix);
        float titleH = MinimalTheme.textHeight(titleFont);
        MinimalTheme.drawText(titleFont, MinimalTheme.fit(titleFont, moduleName, titleMaxW), x + PAD_X, y + (HEADER_H - titleH) * 0.5f, titleColor);

        // Per-module bind mode pill: T = Toggle, H = Hold
        int modeFill = holdMode
                ? MinimalTheme.withAlpha(accentRgb, 0.24f)
                : MinimalTheme.blend(0x10FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.10f), mix);
        int modeBorder = holdMode
                ? MinimalTheme.withAlpha(accentRgb, 0.72f)
                : MinimalTheme.blend(0x0EFFFFFF, MinimalTheme.withAlpha(accentRgb, 0.20f), mix);
        int modeTextColor = holdMode
                ? MinimalTheme.lighten(accentRgb, 0.25f)
                : MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.textSecondary(), mix);
        MinimalRenderer.drawRoundedRectBorder(modeX, modeY, modeW, BADGE_H, BADGE_R, 1f, modeFill, modeBorder);
        String modeLabel = holdMode ? "H" : "T";
        float modeTextW = MinimalTheme.textWidth(smallFont, modeLabel);
        float modeTextH = MinimalTheme.textHeight(smallFont);
        MinimalTheme.drawText(
                smallFont,
                modeLabel,
                modeX + (modeW - modeTextW) * 0.5f,
                modeY + (BADGE_H - modeTextH) * 0.5f,
                modeTextColor
        );

        // Keybind badge
        boolean bound = module != null && module.getKey() != 0;
        int badgeFill;
        int badgeBorder;
        int badgeTextColor;
        if (isBinding) {
            badgeFill = MinimalTheme.withAlpha(accentRgb, 0.24f);
            badgeBorder = MinimalTheme.withAlpha(accentRgb, 0.85f);
            badgeTextColor = MinimalTheme.textPrimary();
        } else if (bound) {
            badgeFill = MinimalTheme.blend(0x18FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.22f), mix);
            badgeBorder = MinimalTheme.blend(0x14FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.42f), mix);
            badgeTextColor = MinimalTheme.blend(0xFF5A5A6A, MinimalTheme.lighten(accentRgb, 0.22f), mix);
        } else {
            badgeFill = MinimalTheme.blend(0x14FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.14f), mix);
            badgeBorder = MinimalTheme.blend(0x0EFFFFFF, MinimalTheme.withAlpha(accentRgb, 0.20f), mix);
            badgeTextColor = MinimalTheme.blend(MinimalTheme.textDisabled(), MinimalTheme.blend(MinimalTheme.textSecondary(), accentRgb, 0.55f), mix);
        }
        MinimalRenderer.drawRoundedRectBorder(badgeX, badgeY, badgeW, BADGE_H, BADGE_R, 1f, badgeFill, badgeBorder);
        float keyTextW = MinimalTheme.textWidth(smallFont, keyText);
        float keyTextH = MinimalTheme.textHeight(smallFont);
        MinimalTheme.drawText(
                smallFont,
                keyText,
                badgeX + (badgeW - keyTextW) * 0.5f,
                badgeY + (BADGE_H - keyTextH) * 0.5f,
                badgeTextColor
        );

        // Toggle switch
        int trackFill = MinimalTheme.blend(0xFF23232E, MinimalTheme.withAlpha(accentRgb, 0.40f), mix);
        int trackBorder = MinimalTheme.blend(0x14FFFFFF, MinimalTheme.withAlpha(accentRgb, 0.32f), mix);
        MinimalRenderer.drawRoundedRectBorder(switchX, switchY, SWITCH_W, SWITCH_H, SWITCH_R, 1f, trackFill, trackBorder);

        float knobCx = switchX + 7f + mix * (SWITCH_W - 14f);
        float knobCy = switchY + SWITCH_H * 0.5f;
        if (mix > 0.02f) {
            MinimalRenderer.drawRadialGlow(knobCx, knobCy, 10f, accentRgb, 0.46f * mix);
        }
        int knobColor = MinimalTheme.blend(0xFF474754, MinimalTheme.lighten(accentRgb, 0.35f), mix);
        MinimalRenderer.drawCircle(knobCx, knobCy, 4.3f, knobColor);

        // Inline setting controls
        if (expandAnim > 0.01f && hasVisibleSettings()) {
            float cy = y + HEADER_H;
            float cx = x + PAD_X;
            float cw = Math.max(0f, w - PAD_X * 2f);
            float cardBottom = y + h + 2f;
            for (MinimalSettingControl control : controls) {
                if (!control.isVisible()) {
                    continue;
                }
                float ch = control.getHeight();
                if (cy + ch > cardBottom) {
                    break;
                }
                control.draw(cx, cy, cw, mx, my, delta, accentRgb, mix);
                cy += ch + CONTROL_GAP;
            }
        }
    }

    public boolean isHeaderHovered(float mx, float my, float x, float y, float w) {
        return mx >= x && mx <= x + w && my >= y && my <= y + HEADER_H;
    }

    public boolean isBindModeHovered(float mx, float my, float x, float y, float w) {
        float switchX = x + w - PAD_X - SWITCH_W;
        String keyText = formatKeyBadge(false);
        float badgeW = computeBadgeWidth(MinimalTheme.smallFont(), keyText);
        float badgeX = switchX - BADGE_SWITCH_GAP - badgeW;
        float badgeY = y + (HEADER_H - BADGE_H) * 0.5f;
        float modeW = 14f;
        float modeX = badgeX - 4f - modeW;
        return mx >= modeX && mx <= modeX + modeW && my >= badgeY && my <= badgeY + BADGE_H;
    }

    public Property<?> getHoveredProperty(float mx, float my, float x, float y, float w) {
        if (!expanded || expandAnim <= 0.5f || !hasVisibleSettings() || mx < x || mx > x + w) {
            return null;
        }
        float cy = y + HEADER_H;
        float cardBottom = y + getHeight() + 2f;
        for (MinimalSettingControl control : controls) {
            if (!control.isVisible()) {
                continue;
            }
            float ch = control.getHeight();
            if (cy + ch <= cardBottom && my >= cy && my <= cy + ch) {
                return control.getProperty();
            }
            if (cy + ch > cardBottom) {
                break;
            }
            cy += ch + CONTROL_GAP;
        }
        return null;
    }

    public int mouseClicked(float mx, float my, int button, float x, float y, float w) {
        if (mx >= x && mx <= x + w && my >= y && my <= y + HEADER_H) {
            clearControlFocus();
            if (button == 2) {
                return 2;
            }
            float switchX = x + w - PAD_X - SWITCH_W;
            String keyText = formatKeyBadge(false);
            float badgeW = computeBadgeWidth(MinimalTheme.smallFont(), keyText);
            float badgeX = switchX - BADGE_SWITCH_GAP - badgeW;
            float badgeY = y + (HEADER_H - BADGE_H) * 0.5f;
            float modeW = 14f;
            float modeX = badgeX - 4f - modeW;
            if (button == 1) {
                if (mx >= modeX && mx <= badgeX + badgeW && my >= badgeY && my <= badgeY + BADGE_H) {
                    if (module != null) {
                        module.toggleBindMode();
                        myau.util.AstolfoSoundPlayer.playModuleClick();
                    }
                    return 1;
                }
                if (hasVisibleSettings()) {
                    expanded = !expanded;
                    myau.util.AstolfoSoundPlayer.playSectionExpand();
                }
                return 1;
            }
            if (button == 0) {
                if (mx >= modeX && mx <= modeX + modeW && my >= badgeY && my <= badgeY + BADGE_H) {
                    if (module != null) {
                        module.toggleBindMode();
                        myau.util.AstolfoSoundPlayer.playModuleClick();
                    }
                    return 1;
                }
                if (mx >= badgeX && mx <= badgeX + badgeW && my >= badgeY && my <= badgeY + BADGE_H) {
                    return 2;
                }
                if (module != null) {
                    module.toggle();
                    myau.util.AstolfoSoundPlayer.playModuleClick();
                }
                return 1;
            }
            return 0;
        }

        if (expanded && hasVisibleSettings() && mx >= x && mx <= x + w) {
            float cy = y + HEADER_H;
            float cx = x + PAD_X;
            float cw = Math.max(0f, w - PAD_X * 2f);
            boolean handled = false;
            for (MinimalSettingControl control : controls) {
                if (!control.isVisible()) {
                    continue;
                }
                float ch = control.getHeight();
                if (!handled && control.mouseClicked(mx, my, button, cx, cy, cw)) {
                    handled = true;
                } else if (button == 0 && control.isTyping()) {
                    control.clearFocus();
                }
                cy += ch + CONTROL_GAP;
            }
            if (handled) {
                return 1;
            }
            return 0;
        }

        if (button == 0) {
            clearControlFocus();
        }
        return 0;
    }

    public void mouseReleased() {
        for (MinimalSettingControl control : controls) {
            control.mouseReleased();
        }
    }

    public boolean keyTyped(char typedChar, int keyCode) {
        for (MinimalSettingControl control : controls) {
            if (control.isVisible() && control.isTyping() && control.keyTyped(typedChar, keyCode)) {
                return true;
            }
        }
        return false;
    }

    public List<MinimalSettingControl> getControls() {
        return Collections.unmodifiableList(controls);
    }

    private void clearControlFocus() {
        for (MinimalSettingControl control : controls) {
            control.clearFocus();
        }
    }

    private String formatKeyBadge(boolean isBinding) {
        if (isBinding) {
            return "...";
        }
        if (module == null || module.getKey() == 0) {
            return "-";
        }
        String name = KeyBindUtil.getKeyName(module.getKey());
        return name == null || name.isEmpty() ? "-" : name;
    }

    private static float computeBadgeWidth(FontRenderer font, String keyText) {
        return Math.max(BADGE_MIN_W, MinimalTheme.textWidth(font, keyText) + 8f);
    }

    private static float clamp01(float value) {
        if (Float.isNaN(value) || value < 0f) {
            return 0f;
        }
        return Math.min(1f, value);
    }
}
