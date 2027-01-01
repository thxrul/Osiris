package myau.ui.impl.clickgui.minimal;

import myau.Myau;
import myau.module.Module;
import myau.module.ModuleCatalog;
import myau.module.modules.ClickGUIModule;
import myau.property.Property;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.ui.hud.HudEditorScreen;
import myau.util.AnimationUtil;
import myau.util.AstolfoSoundPlayer;
import myau.util.KeyBindUtil;
import myau.util.RenderUtil;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Native Rise 6.9.5-style single-column ClickGUI.
 * - Loads ALL modules including Misc (Minemen + BedWars + Settings).
 * - Uses ONE unified Rise card component so text and enabled indicators NEVER snap on expand/close.
 * - Smooth exponential animations for open/close, tab-pill glide, enabled bar/color, card expand, and scroll.
 */
public class RiseClickGui extends GuiScreen {
    private static RiseClickGui instance;

    private static final String[] TABS = {"Combat", "Movement", "Player", "Render", "Misc"};
    private static final String[] THEME_LABELS = {"Osiris", "Hades", "Vape", "Rise"};
    private static final String[] RENDER_LABELS = {"Follow GUI", "Client", "Vape", "Rise", "Custom"};
    private static final int[] RENDER_VALUES = {0, 1, 3, 4, -1};

    private static final float WIN_W = 540f;
    private static final float WIN_H = 360f;
    private static final float SIDE_W = 108f;
    private static final float TOP_H = 30f;
    private static final float CARD_GAP = 6f;
    private static final float RISE_CARD_H = 38f;
    private static final float SETTING_H = 19f;
    private static final float SLIDER_H = 24f;
    private static final float BIND_H = 20f;

    private static final class RiseCard {
        final Module module;
        boolean expanded;
        float expandAnim;
        float enabledAnim;
        float hoverAnim;

        RiseCard(Module module) {
            this.module = module;
            this.enabledAnim = module.isEnabled() ? 1f : 0f;
        }
    }

    private String activeTab = "Combat";
    private String searchText = "";
    private boolean searchFocused = false;
    private float scroll = 0f;
    private float targetScroll = 0f;
    private float maxScroll = 0f;
    private float tabPillY = -1f;
    private float openAnim = 0f;
    private boolean closing = false;
    private Module binding = null;
    private Property<?> draggingSlider = null;
    private float sliderX = 0f;
    private float sliderW = 1f;
    private boolean openingSubScreen = false;
    private long lastFrameNs = 0L;

    private final List<RiseCard> visibleCards = new ArrayList<RiseCard>();
    private final Map<Module, RiseCard> cardMap = new HashMap<Module, RiseCard>();

    public static RiseClickGui getInstance() {
        if (instance == null) {
            instance = new RiseClickGui();
        }
        return instance;
    }

    private RiseClickGui() {
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        super.initGui();
        MinimalTheme.markFontsReady();
        openingSubScreen = false;
        closing = false;
        openAnim = 0f;
        binding = null;
        draggingSlider = null;
        lastFrameNs = System.nanoTime();
        Keyboard.enableRepeatEvents(true);
        rebuildCards();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        binding = null;
        draggingSlider = null;
        closing = false;
        ClickGUIModule gui = MinimalTheme.guiModule();
        if (!openingSubScreen && gui != null && !gui.isSwitchingGuiStyle() && gui.isEnabled()) {
            gui.setEnabled(false);
        }
        super.onGuiClosed();
    }

    private float uiScale() {
        return Math.max(0.75f, Math.min(1.5f, width / 960f));
    }

    private float visualScale() {
        return 0.94f + openAnim * 0.06f;
    }

    private float winX() {
        return (width / uiScale() - WIN_W) * 0.5f;
    }

    private float winY() {
        return (height / uiScale() - WIN_H) * 0.5f;
    }

    private boolean isRenderBarVisible() {
        return "Render".equalsIgnoreCase(activeTab) && searchText.trim().isEmpty();
    }

    private int activeTabIndex() {
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i].equalsIgnoreCase(activeTab)) return i;
        }
        return 0;
    }

    private static List<Property<?>> visibleProps(Module m) {
        List<Property<?>> out = new ArrayList<Property<?>>();
        if (Myau.propertyManager == null) return out;
        List<Property<?>> raw = Myau.propertyManager.properties.get(m);
        if (raw == null) return out;
        for (Property<?> p : raw) {
            if (p == null || !p.isVisible()) continue;
            if (p instanceof BooleanProperty || p instanceof ModeProperty
                    || p instanceof IntProperty || p instanceof FloatProperty || p instanceof PercentProperty) {
                out.add(p);
            }
        }
        return out;
    }

    private float fullSettingsHeight(Module m) {
        float h = BIND_H;
        for (Property<?> p : visibleProps(m)) {
            h += (p instanceof IntProperty || p instanceof FloatProperty || p instanceof PercentProperty)
                    ? SLIDER_H : SETTING_H;
        }
        return h + 8f;
    }

    private void rebuildCards() {
        visibleCards.clear();
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        List<Module> source = new ArrayList<Module>();
        if (q.isEmpty()) {
            source.addAll(VapeClickGui.modulesForTab(activeTab));
        } else {
            for (String cat : TABS) {
                source.addAll(VapeClickGui.modulesForTab(cat));
            }
        }
        for (Module m : source) {
            if (m == null || m.isHiddenFromGui()) continue;
            if (!q.isEmpty() && !m.getName().toLowerCase(Locale.ROOT).contains(q)
                    && !m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            RiseCard card = cardMap.get(m);
            if (card == null) {
                card = new RiseCard(m);
                cardMap.put(m, card);
            }
            visibleCards.add(card);
        }
        scroll = 0f;
        targetScroll = 0f;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = System.nanoTime();
        float delta = lastFrameNs == 0L ? 0.016f : Math.min(0.05f, (now - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = now;

        openAnim = AnimationUtil.animateSmooth(closing ? 0f : 1f, openAnim, closing ? 22f : 16f, delta);
        if (closing && openAnim <= 0.02f) {
            closing = false;
            mc.displayGuiScreen(null);
            return;
        }

        float scale = uiScale();
        float vs = visualScale();
        float slideY = (1f - openAnim) * 10f;
        float mx = mouseX / scale;
        float my = mouseY / scale;
        float wx = winX();
        float wy = winY();
        int accent = MinimalTheme.resolveTargetAccent();

        if (draggingSlider != null) {
            VapeClickGui.updateSlider(draggingSlider, mx, sliderX, sliderW);
        }

        ClickGUIModule guiMod = MinimalTheme.guiModule();
        boolean useGlass = guiMod != null && guiMod.glass.getValue();
        MinimalRenderer.drawSafeBlur(wx, wy, WIN_W, WIN_H, 7f, scale, vs, width, height, useGlass, openAnim);

        GlStateManager.pushMatrix();
        GlStateManager.translate(width * 0.5f, height * 0.5f + slideY, 0f);
        GlStateManager.scale(vs, vs, 1f);
        GlStateManager.translate(-width * 0.5f, -height * 0.5f, 0f);
        GlStateManager.scale(scale, scale, 1f);

        try {
            MinimalRenderer.drawShadow(wx, wy, WIN_W, WIN_H, 7f, 18f, 0.55f * openAnim);
            MinimalRenderer.drawRoundedRectBorder(wx, wy, WIN_W, WIN_H, 7f, 1f,
                    useGlass ? MinimalTheme.RISE_WINDOW_BG_BLUR : MinimalTheme.RISE_WINDOW_BG_SOLID,
                    MinimalTheme.RISE_WINDOW_BORDER);

            // Sidebar (#121419) + Rise rightward shadow gradient
            MinimalRenderer.drawRoundedRect(wx + 1f, wy + 1f, SIDE_W, WIN_H - 2f, 6f, MinimalTheme.RISE_RAIL_BG);
            MinimalRenderer.drawHorizontalGradient(wx + SIDE_W, wy + 1f, 24f, WIN_H - 2f, 0x26000000, 0x00000000);

            FontRenderer titleF = MinimalTheme.titleFont();
            FontRenderer bodyF = MinimalTheme.bodyFont();
            FontRenderer smallF = MinimalTheme.smallFont();

            MinimalIcons.drawLogoMonogram(wx + 20f, wy + 22f, 13f, accent);
            MinimalTheme.drawText(titleF, "Osiris", wx + 34f, wy + 22f - MinimalTheme.textHeight(titleF) * 0.5f, 0xFFFFFFFF);
            MinimalTheme.drawText(smallF, "Rise UI", wx + 34f, wy + 31f, MinimalTheme.RISE_TEXT_DISABLED);

            float targetPillY = wy + 56f + activeTabIndex() * 28f;
            tabPillY = (tabPillY < 0f) ? targetPillY : AnimationUtil.animateSmooth(targetPillY, tabPillY, 18f, delta);
            if (searchText.trim().isEmpty()) {
                MinimalRenderer.drawRoundedRectBorder(wx + 6f, tabPillY, SIDE_W - 12f, 22f, 5f, 0.85f,
                        MinimalTheme.withAlpha(accent, 0.22f), MinimalTheme.withAlpha(accent, 0.45f));
            }

            for (int i = 0; i < TABS.length; i++) {
                float ry = wy + 56f + i * 28f;
                boolean active = activeTab.equalsIgnoreCase(TABS[i]) && searchText.trim().isEmpty();
                boolean hov = over(mx, my, wx + 6f, ry, SIDE_W - 12f, 22f);
                if (!active && hov) {
                    MinimalRenderer.drawRoundedRect(wx + 6f, ry, SIDE_W - 12f, 22f, 5f, 0x12FFFFFF);
                }
                MinimalIcons.drawCategoryIcon(i, wx + 18f, ry + 11f, 10.5f, active ? accent : MinimalTheme.RISE_ICON_INACTIVE, active, accent);
                MinimalTheme.drawText(bodyF, TABS[i], wx + 30f, ry + (22f - MinimalTheme.textHeight(bodyF)) * 0.5f + 0.5f,
                        active ? 0xFFFFFFFF : MinimalTheme.RISE_TEXT_SECONDARY);
            }

            float hudY = wy + WIN_H - 78f;
            drawSideBtn(wx + 6f, hudY, SIDE_W - 12f, 20f, "HUD Editor", mx, my, smallF, accent);
            drawSideBtn(wx + 6f, hudY + 24f, SIDE_W - 12f, 20f, "Configs", mx, my, smallF, accent);

            ClickGUIModule gui = MinimalTheme.guiModule();
            int curTheme = gui != null ? gui.uiTheme.getValue() : 3;
            float pillW = (SIDE_W - 12f - 6f) / 4f;
            float ty = wy + WIN_H - 28f;
            for (int i = 0; i < THEME_LABELS.length; i++) {
                float tx = wx + 6f + i * (pillW + 2f);
                boolean active = curTheme == i;
                MinimalRenderer.drawRoundedRectBorder(tx, ty, pillW, 18f, 3.5f, 0.7f,
                        active ? MinimalTheme.withAlpha(accent, 0.28f) : 0x10FFFFFF,
                        active ? accent : 0x1AFFFFFF);
                String abbr = THEME_LABELS[i].substring(0, 1);
                float aw = MinimalTheme.textWidth(smallF, abbr);
                MinimalTheme.drawText(smallF, abbr, tx + (pillW - aw) * 0.5f,
                        ty + (18f - MinimalTheme.textHeight(smallF)) * 0.5f + 0.5f, active ? 0xFFFFFFFF : MinimalTheme.RISE_TEXT_DISABLED);
            }

            float cx = wx + SIDE_W + 12f;
            float cw = WIN_W - SIDE_W - 24f;
            boolean searching = !searchText.trim().isEmpty();
            MinimalTheme.drawText(titleF, searching ? "Search" : activeTab, cx, wy + 12f, 0xFFFFFFFF);

            float swBox = 162f;
            float sx = cx + cw - swBox;
            MinimalRenderer.drawRoundedRectBorder(sx, wy + 8f, swBox, 20f, 5f, 0.85f,
                    MinimalTheme.RISE_RAIL_BG, searchFocused ? MinimalTheme.withAlpha(accent, 0.7f) : MinimalTheme.RISE_WINDOW_BORDER);
            int iconCol = searchFocused ? accent : 0x99FFFFFF;
            MinimalRenderer.drawCircleOutline(sx + 10f, wy + 17f, 3.2f, 1.1f, iconCol);
            MinimalRenderer.drawLine(sx + 12.3f, wy + 19.3f, sx + 14.8f, wy + 21.8f, 1.1f, iconCol);
            String st = searchText.isEmpty() ? "Search modules..." : searchText;
            MinimalTheme.drawText(smallF, MinimalTheme.fit(smallF, st, swBox - 24f), sx + 20f,
                    wy + 8f + (20f - MinimalTheme.textHeight(smallF)) * 0.5f + 0.5f,
                    searchText.isEmpty() ? MinimalTheme.RISE_TEXT_DISABLED : 0xFFFFFFFF);

            float listY = wy + TOP_H + 6f;
            if (isRenderBarVisible()) {
                drawRenderStyleBar(cx, listY, cw, mx, my, smallF, accent);
                listY += 26f;
            }
            float listH = wy + WIN_H - 12f - listY;

            // Compute total animated height
            float totalH = 0f;
            for (RiseCard card : visibleCards) {
                card.enabledAnim = AnimationUtil.animateSmooth(card.module.isEnabled() ? 1f : 0f, card.enabledAnim, 18f, delta);
                card.expandAnim = AnimationUtil.animateSmooth(card.expanded ? 1f : 0f, card.expandAnim, 18f, delta);
                totalH += RISE_CARD_H + fullSettingsHeight(card.module) * card.expandAnim + CARD_GAP;
            }
            maxScroll = Math.max(0f, totalH - listH);
            targetScroll = Math.max(0f, Math.min(targetScroll, maxScroll));
            scroll = AnimationUtil.animateSmooth(targetScroll, scroll, 18f, delta);

            clip(cx - 2f, listY, cw + 4f, listH, scale, vs, slideY);
            try {
                float y = listY - scroll;
                for (RiseCard card : visibleCards) {
                    float setH = fullSettingsHeight(card.module) * card.expandAnim;
                    float ch = RISE_CARD_H + setH;
                    boolean hov = over(mx, my, cx, y, cw, RISE_CARD_H) && over(mx, my, cx, listY, cw, listH);
                    card.hoverAnim = AnimationUtil.animateSmooth(hov ? 1f : 0f, card.hoverAnim, 20f, delta);

                    if (y + ch >= listY && y <= listY + listH) {
                        // ONE unified Rise card — header text & enabled indicator NEVER snap!
                        int baseBg = MinimalTheme.blend(0x36000000, 0x52000000, card.hoverAnim);
                        int cardBorder = MinimalTheme.blend(0x14FFFFFF, MinimalTheme.withAlpha(accent, 0.42f), card.enabledAnim);
                        MinimalRenderer.drawRoundedRectBorder(cx, y, cw, ch, 6f, 0.8f, baseBg, cardBorder);

                        // Smoothly animated left accent bar (height + alpha fade)
                        if (card.enabledAnim > 0.01f) {
                            float barH = (RISE_CARD_H - 14f) * card.enabledAnim;
                            MinimalRenderer.drawRoundedRect(cx + 1f, y + (RISE_CARD_H - barH) * 0.5f, 2f, barH, 1f,
                                    MinimalTheme.withAlpha(accent, card.enabledAnim));
                        }

                        int nameCol = MinimalTheme.blend(0xD2FFFFFF, accent, card.enabledAnim);
                        String nameStr = binding == card.module ? "Press any key..." : card.module.getName();
                        MinimalTheme.drawText(titleF, nameStr, cx + 10f, y + 7f, nameCol);
                        if (searching) {
                            float nw = MinimalTheme.textWidth(titleF, nameStr);
                            MinimalTheme.drawText(smallF, "(" + ModuleCatalog.category(card.module) + ")",
                                    cx + 15f + nw, y + 9f, 0x55FFFFFF);
                        }
                        String desc = MinimalTheme.fit(smallF, card.module.getDescription(), cw - 42f);
                        MinimalTheme.drawText(smallF, desc, cx + 10f, y + 23f, 0x70FFFFFF);

                        // Right-side smooth indicator dot
                        int dotCol = MinimalTheme.blend(0x33FFFFFF, accent, card.enabledAnim);
                        MinimalRenderer.drawCircle(cx + cw - 14f, y + RISE_CARD_H * 0.5f, 3f, dotCol);

                        // Smoothly expanding inline settings tray clipped strictly below header
                        if (setH > 1.5f) {
                            float trayY = y + RISE_CARD_H;
                            MinimalRenderer.drawRoundedRect(cx + 10f, trayY, cw - 20f, 0.7f, 0.35f,
                                    MinimalTheme.withAlpha(0xFFFFFFFF, 0.09f * card.expandAnim));
                            float clipTop = Math.max(listY, trayY);
                            float clipBot = Math.min(listY + listH, trayY + setH);
                            if (clipBot > clipTop) {
                                clip(cx, clipTop, cw, clipBot - clipTop, scale, vs, slideY);
                                try {
                                    drawSettings(card.module, cx + 10f, trayY + 4f, cw - 20f, smallF, accent, card.expandAnim);
                                } finally {
                                    clip(cx - 2f, listY, cw + 4f, listH, scale, vs, slideY);
                                }
                            }
                        }
                    }
                    y += ch + CARD_GAP;
                }
            } finally {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void drawSettings(Module m, float x, float y, float w, FontRenderer f, int accent, float alpha) {
        float cy = y;
        float fh = MinimalTheme.textHeight(f);
        int textPrim = MinimalTheme.withAlpha(0xFFFFFFFF, 0.90f * alpha);
        int textSec = MinimalTheme.withAlpha(0xFFFFFFFF, 0.62f * alpha);
        int accA = MinimalTheme.withAlpha(accent, alpha);

        for (Property<?> p : visibleProps(m)) {
            if (p instanceof BooleanProperty) {
                boolean val = ((BooleanProperty) p).getValue();
                MinimalTheme.drawText(f, p.getName(), x, cy + (SETTING_H - fh) * 0.5f + 0.5f, val ? textPrim : textSec);
                float sw = 20f, sh = 10f;
                float sx = x + w - sw;
                float sy = cy + (SETTING_H - sh) * 0.5f;
                MinimalRenderer.drawRoundedRect(sx, sy, sw, sh, 5f, val ? accA : MinimalTheme.withAlpha(0xFFFFFFFF, 0.14f * alpha));
                MinimalRenderer.drawCircle(val ? sx + sw - 5f : sx + 5f, sy + sh * 0.5f, 3.2f,
                        MinimalTheme.withAlpha(0xFFFFFFFF, alpha));
                cy += SETTING_H;
            } else if (p instanceof ModeProperty) {
                ModeProperty mp = (ModeProperty) p;
                MinimalTheme.drawText(f, p.getName(), x, cy + (SETTING_H - fh) * 0.5f + 0.5f, textSec);
                String mv = mp.getModeString();
                float mw = MinimalTheme.textWidth(f, mv);
                MinimalTheme.drawText(f, mv, x + w - mw, cy + (SETTING_H - fh) * 0.5f + 0.5f, accA);
                cy += SETTING_H;
            } else if (p instanceof IntProperty || p instanceof FloatProperty || p instanceof PercentProperty) {
                float pct = VapeClickGui.sliderPercent(p);
                String vs = VapeClickGui.formatPropValue(p);
                MinimalTheme.drawText(f, p.getName(), x, cy + 2f, textSec);
                float vw = MinimalTheme.textWidth(f, vs);
                MinimalTheme.drawText(f, vs, x + w - vw, cy + 2f, textPrim);
                float barY = cy + 16f;
                MinimalRenderer.drawRoundedRect(x, barY, w, 3f, 1.5f, MinimalTheme.withAlpha(0xFFFFFFFF, 0.14f * alpha));
                MinimalRenderer.drawRoundedRect(x, barY, Math.max(3f, w * pct), 3f, 1.5f, accA);
                MinimalRenderer.drawCircle(x + w * pct, barY + 1.5f, 3.5f, MinimalTheme.withAlpha(0xFFFFFFFF, alpha));
                cy += SLIDER_H;
            }
        }
        String keyStr = binding == m ? "Press key..." : (m.getKey() == 0 ? "Unbound" : KeyBindUtil.getKeyName(m.getKey()));
        String modeStr = m.isHoldBind() ? "Mode: Hold" : "Mode: Toggle";
        MinimalTheme.drawText(f, "Keybind: " + keyStr, x, cy + (BIND_H - fh) * 0.5f + 0.5f, textSec);
        float mw = MinimalTheme.textWidth(f, modeStr);
        MinimalTheme.drawText(f, modeStr, x + w - mw, cy + (BIND_H - fh) * 0.5f + 0.5f, accA);
    }

    private void drawSideBtn(float x, float y, float w, float h, String label, float mx, float my, FontRenderer f, int accent) {
        boolean hov = over(mx, my, x, y, w, h);
        MinimalRenderer.drawRoundedRectBorder(x, y, w, h, 4.5f, 0.8f,
                hov ? MinimalTheme.withAlpha(accent, 0.2f) : 0x0EFFFFFF,
                hov ? MinimalTheme.withAlpha(accent, 0.55f) : 0x18FFFFFF);
        float tw = MinimalTheme.textWidth(f, label);
        MinimalTheme.drawText(f, label, x + (w - tw) * 0.5f, y + (h - MinimalTheme.textHeight(f)) * 0.5f + 0.5f,
                hov ? 0xFFFFFFFF : MinimalTheme.RISE_TEXT_SECONDARY);
    }

    private int detectGlobalRenderStyle() {
        int seen = -2;
        for (Module m : ModuleCatalog.modules("Render")) {
            if (m == null || m.isHiddenFromGui()) continue;
            ModeProperty prop = m.getVisualStyleProperty();
            if (prop == null) continue;
            int val = prop.getValue();
            if (seen == -2) seen = val;
            else if (seen != val) return -1;
        }
        if (seen == 0) return 0;
        if (seen == 1 || seen == 2) return 1;
        if (seen == 3) return 3;
        if (seen == 4) return 4;
        return -1;
    }

    private void drawRenderStyleBar(float x, float y, float w, float mx, float my, FontRenderer f, int accent) {
        float h = 20f;
        MinimalRenderer.drawRoundedRectBorder(x, y, w, h, 5f, 0.8f, MinimalTheme.RISE_RAIL_BG, MinimalTheme.RISE_WINDOW_BORDER);
        MinimalTheme.drawText(f, "Render Style", x + 8f, y + (h - MinimalTheme.textHeight(f)) * 0.5f + 0.5f, MinimalTheme.RISE_TEXT_SECONDARY);
        int cur = detectGlobalRenderStyle();
        float right = x + w - 4f;
        for (int i = RENDER_LABELS.length - 1; i >= 0; i--) {
            String lbl = RENDER_LABELS[i];
            float pw = Math.max(32f, MinimalTheme.textWidth(f, lbl) + 10f);
            float px = right - pw;
            boolean active = cur == RENDER_VALUES[i];
            boolean hov = over(mx, my, px, y + 3f, pw, h - 6f);
            MinimalRenderer.drawRoundedRectBorder(px, y + 3f, pw, h - 6f, 3.5f, 0.75f,
                    active ? MinimalTheme.withAlpha(accent, 0.25f) : hov ? 0x14FFFFFF : 0x0AFFFFFF,
                    active ? MinimalTheme.withAlpha(accent, 0.72f) : 0x18FFFFFF);
            float tw = MinimalTheme.textWidth(f, lbl);
            MinimalTheme.drawText(f, lbl, px + (pw - tw) * 0.5f, y + (h - MinimalTheme.textHeight(f)) * 0.5f + 0.5f,
                    active ? 0xFFFFFFFF : MinimalTheme.RISE_TEXT_SECONDARY);
            right = px - 3f;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (closing) return;
        float scale = uiScale();
        float mx = mouseX / scale;
        float my = mouseY / scale;
        float wx = winX();
        float wy = winY();

        for (int i = 0; i < TABS.length; i++) {
            float ry = wy + 56f + i * 28f;
            if (over(mx, my, wx + 6f, ry, SIDE_W - 12f, 22f)) {
                activeTab = TABS[i];
                searchFocused = false;
                AstolfoSoundPlayer.playCategorySwitch();
                rebuildCards();
                return;
            }
        }

        float hudY = wy + WIN_H - 78f;
        if (over(mx, my, wx + 6f, hudY, SIDE_W - 12f, 20f)) {
            openingSubScreen = true;
            mc.displayGuiScreen(new HudEditorScreen());
            return;
        }
        if (over(mx, my, wx + 6f, hudY + 24f, SIDE_W - 12f, 20f)) {
            openingSubScreen = true;
            mc.displayGuiScreen(new OsirisConfigMenu(this));
            return;
        }

        float pillW = (SIDE_W - 12f - 6f) / 4f;
        float ty = wy + WIN_H - 28f;
        for (int i = 0; i < THEME_LABELS.length; i++) {
            float tx = wx + 6f + i * (pillW + 2f);
            if (over(mx, my, tx, ty, pillW, 18f)) {
                ClickGUIModule gui = MinimalTheme.guiModule();
                if (gui != null) {
                    gui.uiTheme.setValue(i);
                    gui.openSelectedGui();
                }
                return;
            }
        }

        float cx = wx + SIDE_W + 12f;
        float cw = WIN_W - SIDE_W - 24f;
        float swBox = 162f;
        float sx = cx + cw - swBox;
        searchFocused = over(mx, my, sx, wy + 8f, swBox, 20f);
        if (searchFocused) return;

        float listY = wy + TOP_H + 6f;
        if (isRenderBarVisible()) {
            if (over(mx, my, cx, listY, cw, 20f)) {
                FontRenderer f = MinimalTheme.smallFont();
                float right = cx + cw - 4f;
                for (int i = RENDER_LABELS.length - 1; i >= 0; i--) {
                    float pw = Math.max(32f, MinimalTheme.textWidth(f, RENDER_LABELS[i]) + 10f);
                    float px = right - pw;
                    if (over(mx, my, px, listY + 3f, pw, 14f)) {
                        int target = RENDER_VALUES[i];
                        if (target >= 0) {
                            int applied = (target == 1) ? (MinimalTheme.isAstolfo() ? 2 : 1) : target;
                            for (Module m : ModuleCatalog.modules("Render")) {
                                if (m == null || m.isHiddenFromGui()) continue;
                                ModeProperty prop = m.getVisualStyleProperty();
                                if (prop != null) {
                                    prop.setValue(applied);
                                }
                            }
                        }
                        AstolfoSoundPlayer.playCategorySwitch();
                        return;
                    }
                    right = px - 3f;
                }
                return;
            }
            listY += 26f;
        }

        float listH = wy + WIN_H - 12f - listY;
        if (!over(mx, my, cx, listY, cw, listH)) return;

        float y = listY - scroll;
        for (RiseCard card : visibleCards) {
            float setH = fullSettingsHeight(card.module) * card.expandAnim;
            if (over(mx, my, cx, y, cw, RISE_CARD_H)) {
                if (button == 0) {
                    card.module.toggle();
                } else if (button == 1) {
                    card.expanded = !card.expanded;
                    AstolfoSoundPlayer.playSectionExpand();
                } else if (button == 2) {
                    binding = card.module;
                }
                return;
            }
            if (card.expanded && setH > 4f && over(mx, my, cx, y + RISE_CARD_H, cw, setH)) {
                clickSetting(card.module, cx + 10f, y + RISE_CARD_H + 4f, cw - 20f, mx, my, button);
                return;
            }
            y += RISE_CARD_H + setH + CARD_GAP;
        }
    }

    private void clickSetting(Module m, float x, float y, float w, float mx, float my, int button) {
        float cy = y;
        for (Property<?> p : visibleProps(m)) {
            float rh = (p instanceof IntProperty || p instanceof FloatProperty || p instanceof PercentProperty)
                    ? SLIDER_H : SETTING_H;
            if (over(mx, my, x - 4f, cy, w + 8f, rh)) {
                if (p instanceof BooleanProperty && button == 0) {
                    BooleanProperty bp = (BooleanProperty) p;
                    bp.setValue(!bp.getValue());
                    AstolfoSoundPlayer.playModuleClick();
                } else if (p instanceof ModeProperty) {
                    ModeProperty mp = (ModeProperty) p;
                    int next = button == 1 ? mp.getValue() - 1 : mp.getValue() + 1;
                    int max = mp.getModes().length;
                    mp.setValue((next + max) % max);
                    AstolfoSoundPlayer.playModuleClick();
                } else if ((p instanceof IntProperty || p instanceof FloatProperty || p instanceof PercentProperty) && button == 0) {
                    draggingSlider = p;
                    sliderX = x;
                    sliderW = w;
                    VapeClickGui.updateSlider(p, mx, x, w);
                }
                return;
            }
            cy += rh;
        }
        if (over(mx, my, x - 4f, cy, w + 8f, BIND_H)) {
            if (mx >= x + w * 0.65f) {
                m.toggleBindMode();
            } else {
                binding = m;
            }
            AstolfoSoundPlayer.playModuleClick();
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        draggingSlider = null;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            targetScroll = Math.max(0f, Math.min(maxScroll, targetScroll - Math.signum(wheel) * 32f));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (binding != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                binding = null;
            } else if (keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK) {
                binding.setKey(0);
                binding = null;
            } else {
                binding.setKey(keyCode);
                binding = null;
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            closing = true;
            return;
        }
        if (searchFocused) {
            if (keyCode == Keyboard.KEY_BACK) {
                if (!searchText.isEmpty()) {
                    searchText = searchText.substring(0, searchText.length() - 1);
                    rebuildCards();
                }
            } else if (typedChar >= 32 && typedChar < 127) {
                searchText += typedChar;
                rebuildCards();
            }
        }
    }

    private void clip(float x, float y, float w, float h, float scale, float vs, float slideY) {
        RenderUtil.scissor(
                width * 0.5f + (x * scale - width * 0.5f) * vs,
                height * 0.5f + slideY + (y * scale - height * 0.5f) * vs,
                w * scale * vs,
                h * scale * vs
        );
    }

    private static boolean over(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
