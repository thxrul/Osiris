package myau.module.modules;

import myau.event.EventTarget;
import myau.events.LeftClickMouseEvent;
import myau.events.Render2DEvent;
import myau.events.RightClickMouseEvent;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.ui.hud.HudLayoutManager;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import myau.util.AnimationUtil;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Osiris-styled Keystrokes HUD module with configurable key toggles and registered in-game CPS counters.
 */
public class Keystrokes extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final BooleanProperty showW = new BooleanProperty("W", true);
    public final BooleanProperty showA = new BooleanProperty("A", true);
    public final BooleanProperty showS = new BooleanProperty("S", true);
    public final BooleanProperty showD = new BooleanProperty("D", true);
    public final BooleanProperty showSpace = new BooleanProperty("Space", true);
    public final BooleanProperty showLmb = new BooleanProperty("LMB", true);
    public final BooleanProperty showRmb = new BooleanProperty("RMB", true);
    public final BooleanProperty showCps = new BooleanProperty("Show CPS", true);

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private long lastLeftClickMs;
    private long lastRightClickMs;

    private float animW, animA, animS, animD, animSpace, animLmb, animRmb;
    private long lastRenderNs = System.nanoTime();

    public Keystrokes() {
        super("Keystrokes", false, false, "Displays configurable movement and mouse keys with live CPS counters.");
    }

    @EventTarget
    public void onLeftClick(LeftClickMouseEvent event) {
        if (!this.isEnabled() || event.isCancelled()) {
            return;
        }
        long now = System.currentTimeMillis();
        this.leftClicks.addLast(now);
        this.lastLeftClickMs = now;
        pruneClicks(this.leftClicks, now);
    }

    @EventTarget
    public void onRightClick(RightClickMouseEvent event) {
        if (!this.isEnabled() || event.isCancelled()) {
            return;
        }
        long now = System.currentTimeMillis();
        this.rightClicks.addLast(now);
        this.lastRightClickMs = now;
        pruneClicks(this.rightClicks, now);
    }

    private void pruneAll() {
        long now = System.currentTimeMillis();
        pruneClicks(this.leftClicks, now);
        pruneClicks(this.rightClicks, now);
    }

    private static void pruneClicks(Deque<Long> deque, long now) {
        while (!deque.isEmpty() && now - deque.peekFirst() > 1000L) {
            deque.pollFirst();
        }
    }

    public int getLeftCps() {
        pruneClicks(this.leftClicks, System.currentTimeMillis());
        return this.leftClicks.size();
    }

    public int getRightCps() {
        pruneClicks(this.rightClicks, System.currentTimeMillis());
        return this.rightClicks.size();
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled()) {
            return;
        }
        pruneAll();
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc == null || mc.thePlayer == null || mc.gameSettings.showDebugInfo) {
            return;
        }
        pruneAll();
        renderAtLayout(false);
    }

    public void renderAtLayout(boolean previewMode) {
        MinimalTheme.markFontsReady();
        long nowMs = System.currentTimeMillis();
        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0.0f, (nowNs - this.lastRenderNs) / 1_000_000_000f));
        this.lastRenderNs = nowNs;

        boolean pW = !previewMode && mc.gameSettings.keyBindForward.isKeyDown();
        boolean pA = !previewMode && mc.gameSettings.keyBindLeft.isKeyDown();
        boolean pS = !previewMode && mc.gameSettings.keyBindBack.isKeyDown();
        boolean pD = !previewMode && mc.gameSettings.keyBindRight.isKeyDown();
        boolean pSpace = !previewMode && mc.gameSettings.keyBindJump.isKeyDown();
        boolean pLmb = !previewMode && (mc.gameSettings.keyBindAttack.isKeyDown() || (nowMs - this.lastLeftClickMs) < 90L);
        boolean pRmb = !previewMode && (mc.gameSettings.keyBindUseItem.isKeyDown() || (nowMs - this.lastRightClickMs) < 90L);

        this.animW = AnimationUtil.animateSmooth(pW ? 1f : 0f, this.animW, 18f, dt);
        this.animA = AnimationUtil.animateSmooth(pA ? 1f : 0f, this.animA, 18f, dt);
        this.animS = AnimationUtil.animateSmooth(pS ? 1f : 0f, this.animS, 18f, dt);
        this.animD = AnimationUtil.animateSmooth(pD ? 1f : 0f, this.animD, 18f, dt);
        this.animSpace = AnimationUtil.animateSmooth(pSpace ? 1f : 0f, this.animSpace, 18f, dt);
        this.animLmb = AnimationUtil.animateSmooth(pLmb ? 1f : 0f, this.animLmb, 18f, dt);
        this.animRmb = AnimationUtil.animateSmooth(pRmb ? 1f : 0f, this.animRmb, 18f, dt);

        float keySize = 24f;
        float gap = 3f;
        float totalW = keySize * 3f + gap * 2f;
        boolean hasRowW = this.showW.getValue();
        boolean hasRowASD = this.showA.getValue() || this.showS.getValue() || this.showD.getValue();
        boolean hasMouse = this.showLmb.getValue() || this.showRmb.getValue();
        boolean hasSpace = this.showSpace.getValue();

        float mouseH = 18f;
        float spaceH = 14f;

        float totalH = 0f;
        if (hasRowW) totalH += keySize + gap;
        if (hasRowASD) totalH += keySize + gap;
        if (hasMouse) totalH += mouseH + gap;
        if (hasSpace) totalH += spaceH + gap;
        if (totalH > 0f) totalH -= gap;
        if (totalH <= 0f) return;

        HudLayoutManager.ElementState state = HudLayoutManager.get(this.getName(), 10f, 10f);
        float scale = HUD.getUiScale() * state.scale;
        state.recordBounds(state.x, state.y, totalW * scale, totalH * scale);

        int accent = MinimalTheme.resolveTargetAccent();
        FontRenderer bodyFont = MinimalTheme.bodyFont();

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(state.x, state.y, 0f);
            GlStateManager.scale(scale, scale, 1f);

            float y = 0f;
            if (hasRowW) {
                drawKeyCap(keySize + gap, y, keySize, keySize, "W", this.animW, accent, bodyFont, false);
                y += keySize + gap;
            }
            if (hasRowASD) {
                if (this.showA.getValue()) {
                    drawKeyCap(0f, y, keySize, keySize, "A", this.animA, accent, bodyFont, false);
                }
                if (this.showS.getValue()) {
                    drawKeyCap(keySize + gap, y, keySize, keySize, "S", this.animS, accent, bodyFont, false);
                }
                if (this.showD.getValue()) {
                    drawKeyCap((keySize + gap) * 2f, y, keySize, keySize, "D", this.animD, accent, bodyFont, false);
                }
                y += keySize + gap;
            }
            if (hasMouse) {
                boolean both = this.showLmb.getValue() && this.showRmb.getValue();
                float mw = both ? (totalW - gap) * 0.5f : totalW;
                int lCps = this.showCps.getValue() ? getLeftCps() : 0;
                int rCps = this.showCps.getValue() ? getRightCps() : 0;
                boolean showLCpsNum = this.showCps.getValue() && lCps > 0 && !previewMode;
                boolean showRCpsNum = this.showCps.getValue() && rCps > 0 && !previewMode;
                String lLabel = showLCpsNum ? String.valueOf(lCps) : "LMB";
                String rLabel = showRCpsNum ? String.valueOf(rCps) : "RMB";
                if (this.showLmb.getValue()) {
                    drawKeyCap(0f, y, mw, mouseH, lLabel, this.animLmb, accent, bodyFont, showLCpsNum);
                }
                if (this.showRmb.getValue()) {
                    float rx = both ? mw + gap : 0f;
                    drawKeyCap(rx, y, mw, mouseH, rLabel, this.animRmb, accent, bodyFont, showRCpsNum);
                }
                y += mouseH + gap;
            }
            if (hasSpace) {
                drawSpaceBar(0f, y, totalW, spaceH, this.animSpace, accent);
            }
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    private void drawKeyCap(float x, float y, float w, float h, String label,
                            float pressAnim, int accent, FontRenderer bodyFont, boolean highlightText) {
        int style = this.getResolvedVisualStyle();
        int effAccent = style == 1 ? MinimalTheme.astolfoGradient(accent, System.currentTimeMillis(), 0) : accent;
        int idleBg = MinimalTheme.styleCardBg(style, false);
        int idleBorder = MinimalTheme.styleBorder(style, effAccent, false);
        float rad = MinimalTheme.styleRadius(style);
        int bg = MinimalTheme.blend(idleBg, MinimalTheme.withAlpha(effAccent, style == 0 ? 0.34f : 0.28f), pressAnim);
        int border = MinimalTheme.blend(idleBorder, MinimalTheme.withAlpha(effAccent, 0.85f), pressAnim);
        if (pressAnim > 0.03f && style == 0) {
            MinimalRenderer.drawGlowCard(x, y, w, h, rad, bg, effAccent, pressAnim * 0.7f, w * 0.5f, h * 0.5f);
        } else {
            MinimalRenderer.drawRoundedRectBorder(x, y, w, h, rad, style == 0 ? 1f : 0.85f, bg, border);
        }

        int baseCol = highlightText ? MinimalTheme.lighten(effAccent, 0.35f) : MinimalTheme.styleTextPrimary(style);
        int textCol = MinimalTheme.blend(baseCol, 0xFFFFFFFF, pressAnim);
        float lw = MinimalTheme.textWidth(bodyFont, label);
        float lh = MinimalTheme.textHeight(bodyFont);
        MinimalTheme.drawText(bodyFont, label, x + (w - lw) * 0.5f, y + (h - lh) * 0.5f + 0.5f, textCol);
    }

    private void drawSpaceBar(float x, float y, float w, float h, float pressAnim, int accent) {
        int style = this.getResolvedVisualStyle();
        int effAccent = style == 1 ? MinimalTheme.astolfoGradient(accent, System.currentTimeMillis(), 0) : accent;
        int idleBg = MinimalTheme.styleCardBg(style, false);
        int idleBorder = MinimalTheme.styleBorder(style, effAccent, false);
        float rad = MinimalTheme.styleRadius(style);
        int bg = MinimalTheme.blend(idleBg, MinimalTheme.withAlpha(effAccent, style == 0 ? 0.34f : 0.28f), pressAnim);
        int border = MinimalTheme.blend(idleBorder, MinimalTheme.withAlpha(effAccent, 0.85f), pressAnim);
        if (pressAnim > 0.03f && style == 0) {
            MinimalRenderer.drawGlowCard(x, y, w, h, rad, bg, effAccent, pressAnim * 0.7f, w * 0.5f, h * 0.5f);
        } else {
            MinimalRenderer.drawRoundedRectBorder(x, y, w, h, rad, style == 0 ? 1f : 0.85f, bg, border);
        }
        float barW = w * 0.48f;
        float barH = 1.8f;
        int lineCol = MinimalTheme.blend(MinimalTheme.textDisabled(), 0xFFFFFFFF, pressAnim * 0.85f + 0.15f);
        MinimalRenderer.drawRoundedRect(x + (w - barW) * 0.5f, y + (h - barH) * 0.5f, barW, barH, 0.9f, lineCol);
    }
}
