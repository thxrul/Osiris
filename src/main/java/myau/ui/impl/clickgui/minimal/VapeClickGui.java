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
import myau.util.AnimationUtil;
import myau.util.AstolfoSoundPlayer;
import myau.util.KeyBindUtil;
import myau.util.RenderUtil;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Native Vape v4.21-style multi-panel ClickGUI.
 * - Loads ALL modules including Misc (Minemen + BedWars + Settings).
 * - Renders native flat Vape rows & inline settings (no cramped Osiris cards).
 * - Zero-snap exponential animations for open/close, panel collapse, module expand,
 *   enabled/hover transitions, and scrolling.
 */
public class VapeClickGui extends GuiScreen {
    private static VapeClickGui instance;

    private static final String[] PANELS = {"Combat", "Movement", "Player", "Render", "Misc"};
    private static final String[] THEME_LABELS = {"Osiris", "Hades", "Vape", "Rise"};
    private static final ResourceLocation[] PANEL_ICONS = {
            new ResourceLocation("myau", "textures/vape/combat.png"),
            new ResourceLocation("myau", "textures/vape/movement.png"),
            new ResourceLocation("myau", "textures/vape/player.png"),
            new ResourceLocation("myau", "textures/vape/render.png"),
            new ResourceLocation("myau", "textures/vape/misc.png")
    };
    private static final ResourceLocation SEARCH_ICON = new ResourceLocation("myau", "textures/vape/search.png");
    private static final ResourceLocation CLOSE_ICON = new ResourceLocation("myau", "textures/vape/close.png");

    private static final float PANEL_W = 148f;
    private static final float PANEL_GAP = 9f;
    private static final float HEADER_H = 24f;
    private static final float ROW_H = 19f;
    private static final float SETTING_H = 17f;
    private static final float SLIDER_H = 24f;
    private static final float BIND_H = 18f;
    private static final float MAX_BODY_H = 300f;
    private static final float TOP_BAR_H = 24f;

    private static final class ModuleRow {
        final Module module;
        boolean expanded;
        float expandAnim;
        float enabledAnim;
        float hoverAnim;

        ModuleRow(Module module) {
            this.module = module;
            this.enabledAnim = module.isEnabled() ? 1f : 0f;
        }
    }

    private static final class PanelState {
        final String category;
        float x;
        float y;
        boolean collapsed;
        float expandAnim = 1f;
        float scroll;
        float targetScroll;
        float maxScroll;
        final List<ModuleRow> rows = new ArrayList<ModuleRow>();
        final Map<Module, ModuleRow> rowMap = new HashMap<Module, ModuleRow>();

        PanelState(String category) {
            this.category = category;
        }
    }

    private final List<PanelState> panels = new ArrayList<PanelState>();
    private boolean layoutInitialized = false;
    private PanelState draggingPanel = null;
    private float dragOffsetX = 0f;
    private float dragOffsetY = 0f;

    private Property<?> draggingSlider = null;
    private float sliderX = 0f;
    private float sliderW = 1f;

    private String searchText = "";
    private boolean searchFocused = false;
    private Module binding = null;
    private boolean openingSubScreen = false;
    private boolean closing = false;
    private float openAnim = 0f;
    private long lastFrameNs = 0L;

    public static VapeClickGui getInstance() {
        if (instance == null) {
            instance = new VapeClickGui();
        }
        return instance;
    }

    private VapeClickGui() {
        for (String cat : PANELS) {
            panels.add(new PanelState(cat));
        }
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

        float scale = uiScale();
        float sw = width / scale;
        float sh = height / scale;
        if (!layoutInitialized) {
            float totalW = PANELS.length * PANEL_W + (PANELS.length - 1) * PANEL_GAP;
            float startX = (sw - totalW) * 0.5f;
            float startY = Math.max(42f, (sh - (HEADER_H + MAX_BODY_H)) * 0.45f);
            for (int i = 0; i < panels.size(); i++) {
                PanelState p = panels.get(i);
                p.x = startX + i * (PANEL_W + PANEL_GAP);
                p.y = startY;
            }
            layoutInitialized = true;
        }
        rebuildPanels();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        draggingPanel = null;
        draggingSlider = null;
        binding = null;
        closing = false;
        ClickGUIModule gui = MinimalTheme.guiModule();
        if (!openingSubScreen && gui != null && !gui.isSwitchingGuiStyle() && gui.isEnabled()) {
            gui.setEnabled(false);
        }
        super.onGuiClosed();
    }

    static List<Module> modulesForTab(String tab) {
        List<Module> result = new ArrayList<Module>();
        if ("Misc".equalsIgnoreCase(tab)) {
            result.addAll(ModuleCatalog.modules("Minemen"));
            result.addAll(ModuleCatalog.modules("BedWars"));
            result.addAll(ModuleCatalog.modules("Settings"));
            result.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
            return result;
        }
        return ModuleCatalog.modules(tab);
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
        return h + 4f;
    }

    private void rebuildPanels() {
        String q = searchText.trim().toLowerCase(Locale.ROOT);
        for (PanelState p : panels) {
            p.rows.clear();
            for (Module m : modulesForTab(p.category)) {
                if (m == null || m.isHiddenFromGui()) continue;
                if (!q.isEmpty() && !m.getName().toLowerCase(Locale.ROOT).contains(q)
                        && !m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
                ModuleRow row = p.rowMap.get(m);
                if (row == null) {
                    row = new ModuleRow(m);
                    p.rowMap.put(m, row);
                }
                p.rows.add(row);
            }
            p.scroll = 0f;
            p.targetScroll = 0f;
        }
    }

    private float uiScale() {
        return Math.max(0.75f, Math.min(1.45f, width / 960f));
    }

    private float visualScale() {
        return 0.95f + openAnim * 0.05f;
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
        float sw = width / scale;
        int accent = MinimalTheme.resolveTargetAccent();

        if (draggingSlider != null) {
            updateSlider(draggingSlider, mx, sliderX, sliderW);
        }

        drawRect(0, 0, width, height, Math.round(0x88 * openAnim) << 24);

        GlStateManager.pushMatrix();
        GlStateManager.translate(width * 0.5f, height * 0.5f + slideY, 0f);
        GlStateManager.scale(vs, vs, 1f);
        GlStateManager.translate(-width * 0.5f, -height * 0.5f, 0f);
        GlStateManager.scale(scale, scale, 1f);

        try {
            if (draggingPanel != null) {
                draggingPanel.x = mx - dragOffsetX;
                draggingPanel.y = my - dragOffsetY;
            }

            drawTopBar(sw, mx, my, accent);

            FontRenderer titleF = MinimalTheme.titleFont();
            FontRenderer bodyF = MinimalTheme.bodyFont();
            FontRenderer smallF = MinimalTheme.smallFont();

            for (int pi = 0; pi < panels.size(); pi++) {
                PanelState p = panels.get(pi);
                p.expandAnim = AnimationUtil.animateSmooth(p.collapsed ? 0f : 1f, p.expandAnim, 18f, delta);
                float px = p.x;
                float py = p.y;

                // Update row animations & compute total height
                float contentH = 0f;
                for (ModuleRow row : p.rows) {
                    row.enabledAnim = AnimationUtil.animateSmooth(row.module.isEnabled() ? 1f : 0f, row.enabledAnim, 18f, delta);
                    row.expandAnim = AnimationUtil.animateSmooth(row.expanded ? 1f : 0f, row.expandAnim, 18f, delta);
                    float setH = fullSettingsHeight(row.module) * row.expandAnim;
                    contentH += ROW_H + setH;
                }
                float fullBodyH = Math.min(MAX_BODY_H, Math.max(20f, contentH));
                p.maxScroll = Math.max(0f, contentH - fullBodyH);
                p.targetScroll = Math.max(0f, Math.min(p.targetScroll, p.maxScroll));
                p.scroll = AnimationUtil.animateSmooth(p.targetScroll, p.scroll, 18f, delta);

                float bodyH = fullBodyH * p.expandAnim;

                MinimalRenderer.drawShadow(px, py, PANEL_W, HEADER_H + bodyH, 3f, 10f, 0.40f * openAnim);
                MinimalRenderer.drawRoundedRectBorder(px, py, PANEL_W, HEADER_H, 2.5f, 1f,
                        MinimalTheme.VAPE_RAIL_BG, MinimalTheme.VAPE_WINDOW_BORDER);
                MinimalRenderer.drawRoundedRect(px + 1f, py + HEADER_H - 1.5f, PANEL_W - 2f, 1.5f, 0.5f,
                        MinimalTheme.withAlpha(accent, 0.80f));

                MinimalRenderer.drawTintedTexture(PANEL_ICONS[pi], px + 7f, py + (HEADER_H - 10f) * 0.5f, 10f, 10f, MinimalTheme.VAPE_TEXT_PRIMARY);
                float th = MinimalTheme.textHeight(titleF);
                MinimalTheme.drawText(titleF, p.category.toUpperCase(Locale.ROOT),
                        px + 21f, py + (HEADER_H - th) * 0.5f + 0.5f, MinimalTheme.VAPE_TEXT_PRIMARY);
                String ind = p.collapsed ? "+" : "−";
                float iw = MinimalTheme.textWidth(smallF, ind);
                MinimalTheme.drawText(smallF, ind, px + PANEL_W - 8f - iw,
                        py + (HEADER_H - MinimalTheme.textHeight(smallF)) * 0.5f + 0.5f, MinimalTheme.VAPE_TEXT_DISABLED);

                if (bodyH <= 1f) continue;

                float bodyY = py + HEADER_H;
                MinimalRenderer.drawRoundedRectBorder(px, bodyY, PANEL_W, bodyH, 2.0f, 1f,
                        MinimalTheme.VAPE_WINDOW_BG_SOLID, MinimalTheme.VAPE_WINDOW_BORDER);

                clip(px + 1f, bodyY + 1f, PANEL_W - 2f, Math.max(0f, bodyH - 2f), scale, vs, slideY);
                try {
                    float cy = bodyY - p.scroll;
                    for (ModuleRow row : p.rows) {
                        float fullSetH = fullSettingsHeight(row.module);
                        float setH = fullSetH * row.expandAnim;
                        float totalRowH = ROW_H + setH;
                        boolean hov = over(mx, my, px, cy, PANEL_W, ROW_H) && over(mx, my, px, bodyY, PANEL_W, bodyH);
                        row.hoverAnim = AnimationUtil.animateSmooth(hov ? 1f : 0f, row.hoverAnim, 20f, delta);

                        if (cy + totalRowH >= bodyY && cy <= bodyY + bodyH) {
                            // Unified header row — NEVER swaps or truncates into "AntiA..."
                            int baseBg = MinimalTheme.blend(MinimalTheme.VAPE_CARD_BG_DISABLED, MinimalTheme.VAPE_CARD_BG_ENABLED, row.enabledAnim);
                            int rowBg = MinimalTheme.blend(baseBg, 0xFF2B2A2C, row.hoverAnim * 0.65f);
                            MinimalRenderer.drawRoundedRect(px + 1f, cy, PANEL_W - 2f, ROW_H, 0f, rowBg);
                            if (row.enabledAnim > 0.01f) {
                                MinimalRenderer.drawRoundedRect(px + 1f, cy + 2f, 2f, ROW_H - 4f, 0.5f,
                                        MinimalTheme.withAlpha(accent, row.enabledAnim));
                            }
                            int nameCol = MinimalTheme.blend(MinimalTheme.VAPE_TEXT_SECONDARY, accent, row.enabledAnim);
                            nameCol = MinimalTheme.blend(nameCol, 0xFFFFFFFF, row.hoverAnim * (1f - row.enabledAnim) * 0.7f);
                            MinimalTheme.drawText(bodyF, MinimalTheme.fit(bodyF, row.module.getName(), PANEL_W - 26f),
                                    px + 8f, cy + (ROW_H - MinimalTheme.textHeight(bodyF)) * 0.5f + 0.5f, nameCol);

                            // Smooth dots / expand indicator
                            String dots = row.expandAnim > 0.5f ? "▾" : "▸";
                            float dw = MinimalTheme.textWidth(smallF, dots);
                            int dotCol = MinimalTheme.blend(MinimalTheme.VAPE_TEXT_DISABLED, accent, row.expandAnim);
                            MinimalTheme.drawText(smallF, dots, px + PANEL_W - 7f - dw,
                                    cy + (ROW_H - MinimalTheme.textHeight(smallF)) * 0.5f + 0.5f, dotCol);

                            // Smoothly sliding inline Vape settings tray
                            if (setH > 1.5f) {
                                float trayY = cy + ROW_H;
                                MinimalRenderer.drawRoundedRect(px + 1f, trayY, PANEL_W - 2f, setH, 0f, 0xFF181718);
                                clip(px + 1f, Math.max(bodyY + 1f, trayY), PANEL_W - 2f,
                                        Math.max(0f, Math.min(trayY + setH, bodyY + bodyH - 1f) - Math.max(bodyY + 1f, trayY)),
                                        scale, vs, slideY);
                                try {
                                    drawSettings(row.module, px + 8f, trayY + 2f, PANEL_W - 16f, mx, my, smallF, accent);
                                } finally {
                                    clip(px + 1f, bodyY + 1f, PANEL_W - 2f, Math.max(0f, bodyH - 2f), scale, vs, slideY);
                                }
                            }

                            MinimalRenderer.drawRoundedRect(px + 1f, cy + totalRowH - 0.7f, PANEL_W - 2f, 0.7f, 0f,
                                    MinimalTheme.VAPE_WINDOW_BORDER);
                        }
                        cy += totalRowH;
                    }
                } finally {
                    GL11.glDisable(GL11.GL_SCISSOR_TEST);
                }
            }
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void drawSettings(Module m, float x, float y, float w, float mx, float my, FontRenderer f, int accent) {
        float cy = y;
        float fh = MinimalTheme.textHeight(f);
        for (Property<?> p : visibleProps(m)) {
            if (p instanceof BooleanProperty) {
                boolean val = ((BooleanProperty) p).getValue();
                MinimalTheme.drawText(f, MinimalTheme.fit(f, p.getName(), w - 24f), x, cy + (SETTING_H - fh) * 0.5f + 0.5f,
                        val ? MinimalTheme.VAPE_TEXT_PRIMARY : MinimalTheme.VAPE_TEXT_DISABLED);
                float sw = 18f, sh = 9f;
                float sx = x + w - sw;
                float sy = cy + (SETTING_H - sh) * 0.5f;
                MinimalRenderer.drawRoundedRect(sx, sy, sw, sh, 4.5f, val ? accent : 0xFF333233);
                float knobX = val ? sx + sw - 7.5f : sx + 1.5f;
                MinimalRenderer.drawCircle(knobX + 3f, sy + sh * 0.5f, 3f, 0xFFFFFFFF);
                cy += SETTING_H;
            } else if (p instanceof ModeProperty) {
                ModeProperty mp = (ModeProperty) p;
                MinimalTheme.drawText(f, MinimalTheme.fit(f, p.getName(), w * 0.55f), x, cy + (SETTING_H - fh) * 0.5f + 0.5f,
                        MinimalTheme.VAPE_TEXT_SECONDARY);
                String mv = MinimalTheme.fit(f, mp.getModeString(), w * 0.45f);
                float mw = MinimalTheme.textWidth(f, mv);
                MinimalTheme.drawText(f, mv, x + w - mw, cy + (SETTING_H - fh) * 0.5f + 0.5f, accent);
                cy += SETTING_H;
            } else if (p instanceof IntProperty || p instanceof FloatProperty || p instanceof PercentProperty) {
                float pct = sliderPercent(p);
                String valStr = formatPropValue(p);
                MinimalTheme.drawText(f, MinimalTheme.fit(f, p.getName(), w - 34f), x, cy + 2f, MinimalTheme.VAPE_TEXT_SECONDARY);
                float vw = MinimalTheme.textWidth(f, valStr);
                MinimalTheme.drawText(f, valStr, x + w - vw, cy + 2f, MinimalTheme.VAPE_TEXT_PRIMARY);
                float barY = cy + 16f;
                MinimalRenderer.drawRoundedRect(x, barY, w, 2.5f, 1.25f, 0xFF333233);
                MinimalRenderer.drawRoundedRect(x, barY, Math.max(2f, w * pct), 2.5f, 1.25f, accent);
                MinimalRenderer.drawCircle(x + w * pct, barY + 1.25f, 3f, 0xFFFFFFFF);
                cy += SLIDER_H;
            }
        }
        // Keybind + Toggle/Hold row
        String keyStr = binding == m ? "..." : (m.getKey() == 0 ? "NONE" : KeyBindUtil.getKeyName(m.getKey()));
        String modeStr = m.isHoldBind() ? "HOLD" : "TOGGLE";
        MinimalTheme.drawText(f, "Bind", x, cy + (BIND_H - fh) * 0.5f + 0.5f, MinimalTheme.VAPE_TEXT_DISABLED);
        float mw = MinimalTheme.textWidth(f, modeStr);
        float kw = MinimalTheme.textWidth(f, keyStr);
        MinimalTheme.drawText(f, modeStr, x + w - mw, cy + (BIND_H - fh) * 0.5f + 0.5f, accent);
        MinimalTheme.drawText(f, keyStr, x + w - mw - 8f - kw, cy + (BIND_H - fh) * 0.5f + 0.5f, MinimalTheme.VAPE_TEXT_PRIMARY);
    }

    private void drawTopBar(float sw, float mx, float my, int accent) {
        float barW = 432f;
        float bx = (sw - barW) * 0.5f;
        float by = 8f;
        MinimalRenderer.drawShadow(bx, by, barW, TOP_BAR_H, 3f, 10f, 0.35f * openAnim);
        MinimalRenderer.drawRoundedRectBorder(bx, by, barW, TOP_BAR_H, 3f, 1f,
                MinimalTheme.VAPE_RAIL_BG, MinimalTheme.VAPE_WINDOW_BORDER);

        FontRenderer small = MinimalTheme.smallFont();
        float sh = MinimalTheme.textHeight(small);

        float sx = bx + 6f;
        float swBox = 180f;
        MinimalRenderer.drawRoundedRectBorder(sx, by + 3f, swBox, TOP_BAR_H - 6f, 2f, 0.8f,
                MinimalTheme.VAPE_WINDOW_BG_SOLID, searchFocused ? MinimalTheme.withAlpha(accent, 0.7f) : MinimalTheme.VAPE_WINDOW_BORDER);
        MinimalRenderer.drawTintedTexture(SEARCH_ICON, sx + 4f, by + (TOP_BAR_H - 9f) * 0.5f, 9f, 9f,
                searchFocused ? MinimalTheme.VAPE_TEXT_PRIMARY : MinimalTheme.VAPE_TEXT_DISABLED);
        String text = searchText.isEmpty() ? "Search modules..." : searchText;
        int col = searchText.isEmpty() ? MinimalTheme.VAPE_TEXT_DISABLED : MinimalTheme.VAPE_TEXT_PRIMARY;
        MinimalTheme.drawText(small, MinimalTheme.fit(small, text, swBox - 28f), sx + 17f, by + (TOP_BAR_H - sh) * 0.5f + 0.5f, col);
        if (!searchText.isEmpty()) {
            MinimalRenderer.drawTintedTexture(CLOSE_ICON, sx + swBox - 12f, by + (TOP_BAR_H - 8f) * 0.5f, 8f, 8f, MinimalTheme.VAPE_TEXT_SECONDARY);
        }

        ClickGUIModule gui = MinimalTheme.guiModule();
        int currentTheme = gui != null ? gui.uiTheme.getValue() : 2;
        float right = bx + barW - 6f;
        for (int i = THEME_LABELS.length - 1; i >= 0; i--) {
            String lbl = THEME_LABELS[i];
            float bw = Math.max(38f, MinimalTheme.textWidth(small, lbl) + 12f);
            float tx = right - bw;
            boolean active = currentTheme == i;
            boolean hov = over(mx, my, tx, by + 3f, bw, TOP_BAR_H - 6f);
            int bg = active ? MinimalTheme.withAlpha(accent, 0.25f) : hov ? MinimalTheme.VAPE_CARD_BG_ENABLED : MinimalTheme.VAPE_CARD_BG_DISABLED;
            int bd = active ? accent : MinimalTheme.VAPE_WINDOW_BORDER;
            MinimalRenderer.drawRoundedRectBorder(tx, by + 3f, bw, TOP_BAR_H - 6f, 2f, 0.8f, bg, bd);
            float tw = MinimalTheme.textWidth(small, lbl);
            MinimalTheme.drawText(small, lbl, tx + (bw - tw) * 0.5f, by + (TOP_BAR_H - sh) * 0.5f + 0.5f,
                    active ? 0xFFFFFFFF : MinimalTheme.VAPE_TEXT_SECONDARY);
            right = tx - 4f;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (closing) return;
        float scale = uiScale();
        float mx = mouseX / scale;
        float my = mouseY / scale;
        float sw = width / scale;

        float barW = 432f;
        float bx = (sw - barW) * 0.5f;
        float by = 8f;
        if (over(mx, my, bx, by, barW, TOP_BAR_H)) {
            if (!searchText.isEmpty() && over(mx, my, bx + 6f + 180f - 16f, by + 3f, 16f, TOP_BAR_H - 6f)) {
                searchText = "";
                rebuildPanels();
                return;
            }
            searchFocused = over(mx, my, bx + 6f, by + 3f, 180f, TOP_BAR_H - 6f);
            FontRenderer small = MinimalTheme.smallFont();
            float right = bx + barW - 6f;
            for (int i = THEME_LABELS.length - 1; i >= 0; i--) {
                float bw = Math.max(38f, MinimalTheme.textWidth(small, THEME_LABELS[i]) + 12f);
                float tx = right - bw;
                if (over(mx, my, tx, by + 3f, bw, TOP_BAR_H - 6f)) {
                    ClickGUIModule gui = MinimalTheme.guiModule();
                    if (gui != null) {
                        gui.uiTheme.setValue(i);
                        gui.openSelectedGui();
                    }
                    return;
                }
                right = tx - 4f;
            }
            return;
        }
        searchFocused = false;

        for (int idx = panels.size() - 1; idx >= 0; idx--) {
            PanelState p = panels.get(idx);
            if (over(mx, my, p.x, p.y, PANEL_W, HEADER_H)) {
                if (button == 1) {
                    p.collapsed = !p.collapsed;
                    AstolfoSoundPlayer.playCategorySwitch();
                } else if (button == 0) {
                    draggingPanel = p;
                    dragOffsetX = mx - p.x;
                    dragOffsetY = my - p.y;
                }
                return;
            }
            if (p.collapsed) continue;

            float bodyY = p.y + HEADER_H;
            float contentH = 0f;
            for (ModuleRow r : p.rows) {
                contentH += ROW_H + fullSettingsHeight(r.module) * r.expandAnim;
            }
            float bodyH = Math.min(MAX_BODY_H, Math.max(20f, contentH));
            if (!over(mx, my, p.x, bodyY, PANEL_W, bodyH)) continue;

            float cy = bodyY - p.scroll;
            for (ModuleRow row : p.rows) {
                float setH = fullSettingsHeight(row.module) * row.expandAnim;
                if (over(mx, my, p.x, cy, PANEL_W, ROW_H)) {
                    if (button == 0) {
                        row.module.toggle();
                    } else if (button == 1) {
                        row.expanded = !row.expanded;
                        AstolfoSoundPlayer.playSectionExpand();
                    } else if (button == 2) {
                        binding = row.module;
                    }
                    return;
                }
                if (row.expanded && setH > 4f && over(mx, my, p.x, cy + ROW_H, PANEL_W, setH)) {
                    clickSetting(row.module, p.x + 8f, cy + ROW_H + 2f, PANEL_W - 16f, mx, my, button);
                    return;
                }
                cy += ROW_H + setH;
            }
            return;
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
                    updateSlider(p, mx, x, w);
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
        draggingPanel = null;
        draggingSlider = null;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            float scale = uiScale();
            float mx = Mouse.getEventX() / scale;
            float my = (height - Mouse.getEventY()) / scale;
            for (PanelState p : panels) {
                if (p.collapsed) continue;
                float bodyY = p.y + HEADER_H;
                if (over(mx, my, p.x, bodyY, PANEL_W, MAX_BODY_H)) {
                    p.targetScroll = Math.max(0f, Math.min(p.maxScroll, p.targetScroll - Math.signum(wheel) * 28f));
                    break;
                }
            }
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
                    rebuildPanels();
                }
            } else if (typedChar >= 32 && typedChar < 127) {
                searchText += typedChar;
                rebuildPanels();
            }
        }
    }

    static float sliderPercent(Property<?> p) {
        if (p instanceof IntProperty) {
            IntProperty ip = (IntProperty) p;
            return clamp01((ip.getValue() - ip.getMinimum()) / (float) Math.max(1, ip.getMaximum() - ip.getMinimum()));
        }
        if (p instanceof FloatProperty) {
            FloatProperty fp = (FloatProperty) p;
            return clamp01((fp.getValue() - fp.getMinimum()) / Math.max(0.0001f, fp.getMaximum() - fp.getMinimum()));
        }
        if (p instanceof PercentProperty) {
            PercentProperty pp = (PercentProperty) p;
            return clamp01(pp.getValue() / 100f);
        }
        return 0f;
    }

    static void updateSlider(Property<?> p, float mx, float x, float w) {
        float t = clamp01((mx - x) / Math.max(1f, w));
        if (p instanceof IntProperty) {
            IntProperty ip = (IntProperty) p;
            ip.setValue(Math.round(ip.getMinimum() + t * (ip.getMaximum() - ip.getMinimum())));
        } else if (p instanceof FloatProperty) {
            FloatProperty fp = (FloatProperty) p;
            float v = fp.getMinimum() + t * (fp.getMaximum() - fp.getMinimum());
            fp.setValue(Math.round(v * 100f) / 100f);
        } else if (p instanceof PercentProperty) {
            ((PercentProperty) p).setValue(Math.round(t * 100f));
        }
    }

    static String formatPropValue(Property<?> p) {
        if (p instanceof PercentProperty) return ((PercentProperty) p).getValue() + "%";
        if (p instanceof FloatProperty) return String.format(Locale.US, "%.2f", ((FloatProperty) p).getValue());
        return String.valueOf(p.getValue());
    }

    private void clip(float x, float y, float w, float h, float scale, float vs, float slideY) {
        RenderUtil.scissor(
                width * 0.5f + (x * scale - width * 0.5f) * vs,
                height * 0.5f + slideY + (y * scale - height * 0.5f) * vs,
                w * scale * vs,
                h * scale * vs
        );
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static boolean over(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
