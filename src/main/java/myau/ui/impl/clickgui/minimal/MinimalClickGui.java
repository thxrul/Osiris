package myau.ui.impl.clickgui.minimal;

import myau.Myau;
import myau.module.Module;
import myau.module.ModuleCatalog;
import myau.module.modules.ClickGUIModule;
import myau.module.modules.InvWalk;
import myau.property.Property;
import myau.property.PropertyDescriptions;
import myau.util.AnimationUtil;
import myau.util.RenderUtil;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.*;

/**
 * Minimal Figma-inspired ClickGUI with an inset 5-tab icon rail,
 * 2-column alphabetical masonry module cards, and an accent changer popover.
 */
public class MinimalClickGui extends GuiScreen {
    public static final String[] TABS = {"Combat", "Movement", "Player", "Render", "Misc"};

    private static final float WINDOW_W = 740f;
    private static final float WINDOW_H = 472f;
    private static final float WINDOW_R = 12f;

    private static final float RAIL_X = 10f;
    private static final float RAIL_Y = 10f;
    private static final float RAIL_W = 46f;
    private static final float RAIL_H = WINDOW_H - 20f;
    private static final float RAIL_R = 8f;

    private static final float LOGO_Y_OFFSET = 24f;
    private static final float LOGO_SIZE = 26f;
    private static final float CAT_START_Y_OFFSET = 72f;
    private static final float CAT_STEP_Y = 34f;
    private static final float CAT_ICON_SIZE = 15f;
    private static final float CAT_HIT_W = 34f;
    private static final float CAT_HIT_H = 30f;

    private static final float ORB_BOTTOM_OFFSET = 90f;
    private static final float ORB_RADIUS = 8.5f;
    private static final float ORB_HIT_SIZE = 26f;

    private static final float HUD_BTN_BOTTOM_OFFSET = 58f;
    private static final float HUD_BTN_HIT_SIZE = 26f;

    private static final float AVATAR_BOTTOM_OFFSET = 24f;
    private static final float AVATAR_RADIUS = 12.5f;
    private static final float AVATAR_HIT_SIZE = 28f;

    private static final float CONTENT_X = 68f;
    private static final float CONTENT_Y = 12f;
    private static final float CONTENT_W = WINDOW_W - 80f;
    private static final float CONTENT_H = WINDOW_H - 24f;
    private static final float COL_GAP = 10f;
    private static final float CARD_GAP = 10f;
    private static final float COL_W = (CONTENT_W - COL_GAP) / 2f;

    private static final float TOP_BAR_H = 28f;
    private static final float TOP_BAR_GAP = 8f;
    private static final float HEADER_OFFSET = TOP_BAR_H + TOP_BAR_GAP;
    private static final float SEARCH_W = 220f;

    private static MinimalClickGui instance;

    private final AccentChangerPopover accentPopover = new AccentChangerPopover();
    private final Map<Module, MinimalModuleCard> cardCache = new IdentityHashMap<>();
    private final Set<Module> initializedModules = Collections.newSetFromMap(new IdentityHashMap<Module, Boolean>());
    private final Set<String> initializedTabs = new HashSet<>();
    private final List<MinimalModuleCard> visibleCards = new ArrayList<>();

    private String activeTab = TABS[0];
    private Module binding;
    private Module hoveredModule;
    private Module hoveredBindModeModule;
    private Property<?> hoveredProperty;
    private Module hoveredPropertyModule;
    private boolean searchFocused;
    private String searchText = "";
    private float windowX = -1f;
    private float windowY = -1f;
    private float scale = 1f;
    private float scroll;
    private float targetScroll;
    private int lastWidth = -1;
    private int lastHeight = -1;
    private long lastFrame;
    private float openProgress = 1f;
    private float visualScale = 1f;
    private boolean closing;
    private boolean openingSubScreen;
    private float animatedTabPillY = -1f;

    private int accentAnim = MinimalTheme.DEFAULT_ACCENT;
    private float accentR = (MinimalTheme.DEFAULT_ACCENT >> 16) & 0xFF;
    private float accentG = (MinimalTheme.DEFAULT_ACCENT >> 8) & 0xFF;
    private float accentB = MinimalTheme.DEFAULT_ACCENT & 0xFF;

    public static MinimalClickGui getInstance() {
        if (instance == null) {
            instance = new MinimalClickGui();
        }
        return instance;
    }

    public static void refreshIfInitialized() {
        if (instance != null) {
            instance.rebuildCards();
        }
    }

    /** Switches to the target module's tab and expands its settings card directly. */
    public void openToModule(Module target) {
        if (target == null) {
            return;
        }
        this.activeTab = mapCategoryToTab(ModuleCatalog.category(target));
        this.searchText = "";
        this.searchFocused = false;
        this.binding = null;
        this.scroll = this.targetScroll = 0f;
        rebuildCards();
        MinimalModuleCard card = cardCache.get(target);
        if (card != null) {
            card.setExpandedImmediate(true);
        }
    }

    public static String mapCategoryToTab(String catalogCategory) {
        if (catalogCategory == null) {
            return "Misc";
        }
        if ("Combat".equalsIgnoreCase(catalogCategory)) return "Combat";
        if ("Movement".equalsIgnoreCase(catalogCategory)) return "Movement";
        if ("Player".equalsIgnoreCase(catalogCategory)) return "Player";
        if ("Render".equalsIgnoreCase(catalogCategory)) return "Render";
        return "Misc";
    }

    @Override
    public void initGui() {
        ensureFontsReady();
        Keyboard.enableRepeatEvents(true);
        scale = computeScale();
        centerWindow();
        lastWidth = width;
        lastHeight = height;
        setAccentImmediate(MinimalTheme.resolveTargetAccent());
        rebuildCards();
        updatePopoverAnchor();
        openProgress = 0f;
        closing = false;
        openingSubScreen = false;
        binding = null;
        lastFrame = System.nanoTime();
        myau.util.AstolfoSoundPlayer.playGuiOpen();
    }

    private void rebuildCards() {
        visibleCards.clear();
        if (Myau.moduleManager == null) {
            scroll = targetScroll = 0f;
            return;
        }
        Collection<Module> all = Myau.moduleManager.allModules();
        if (all == null) {
            scroll = targetScroll = 0f;
            return;
        }

        String query = searchText.toLowerCase(Locale.ROOT).trim();
        boolean filteringByQuery = !query.isEmpty();

        List<Module> matched = new ArrayList<>();
        for (Module module : all) {
            if (module == null || module.getName() == null || module.isHiddenFromGui()) {
                continue;
            }
            if (filteringByQuery) {
                String desc = module.getDescription();
                String target = (module.getName() + " " + (desc == null ? "" : desc)).toLowerCase(Locale.ROOT);
                if (target.contains(query)) {
                    matched.add(module);
                }
            } else {
                String tab = mapCategoryToTab(ModuleCatalog.category(module));
                if (activeTab.equalsIgnoreCase(tab)) {
                    matched.add(module);
                }
            }
        }

        matched.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));

        for (Module module : matched) {
            MinimalModuleCard card = cardCache.get(module);
            if (card == null) {
                card = new MinimalModuleCard(module);
                cardCache.put(module, card);
            }
            visibleCards.add(card);
        }

        if (!filteringByQuery && !initializedTabs.contains(activeTab)) {
            for (MinimalModuleCard card : visibleCards) {
                initializedModules.add(card.getModule());
            }
            initializedTabs.add(activeTab);
        }

        float max = maxScroll();
        scroll = clamp(scroll, 0f, max);
        targetScroll = clamp(targetScroll, 0f, max);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ensureFontsReady();
        float nextScale = computeScale();
        if (Math.abs(nextScale - scale) > 0.001f || width != lastWidth || height != lastHeight) {
            scale = nextScale;
            lastWidth = width;
            lastHeight = height;
        }
        centerWindow();
        float mx = localX(mouseX);
        float my = localY(mouseY);

        long now = System.nanoTime();
        float delta = Math.min(0.25f, Math.max(0f, (now - lastFrame) / 1_000_000_000f));
        lastFrame = now;

        openProgress = AnimationUtil.animateSmooth(closing ? 0f : 1f, openProgress, 18f, delta);
        if (closing && openProgress < 0.02f) {
            mc.displayGuiScreen(null);
            return;
        }

        visualScale = 0.96f + openProgress * 0.04f;
        int targetAcc = MinimalTheme.resolveTargetAccent();
        ClickGUIModule activeGui = MinimalTheme.guiModule();
        if (activeGui != null && (activeGui.isVapeVisuals() || activeGui.isRiseVisuals())) {
            activeGui.openSelectedGui();
            return;
        }
        boolean astolfo = MinimalTheme.isAstolfo();
        if (astolfo) {
            targetAcc = MinimalTheme.astolfoGradient(targetAcc, System.currentTimeMillis(), 0);
        }
        updateAccent(targetAcc, delta);
        float desiredPillY = categoryCenterY(activeTabIndex());
        if (animatedTabPillY < 0f) {
            animatedTabPillY = desiredPillY;
        } else {
            animatedTabPillY = AnimationUtil.animateSmooth(desiredPillY, animatedTabPillY, 16f, delta);
        }
        targetScroll = clamp(targetScroll, 0f, maxScroll());
        scroll = AnimationUtil.animateSmooth(targetScroll, scroll, 16f, delta);

        ClickGUIModule gui = MinimalTheme.guiModule();
        boolean useGlass = gui != null && gui.glass.getValue();
        float winR = MinimalTheme.panelRadius();
        MinimalRenderer.drawSafeBlur(windowX, windowY, WINDOW_W, WINDOW_H, winR,
                scale, visualScale, width, height, useGlass, openProgress);

        String tooltipLabel = null;
        float tooltipY = 0f;
        hoveredModule = null;
        hoveredBindModeModule = null;
        hoveredProperty = null;
        hoveredPropertyModule = null;

        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2f, height / 2f, 0f);
        GlStateManager.scale(visualScale, visualScale, 1f);
        GlStateManager.translate(-width / 2f, -height / 2f, 0f);
        GlStateManager.scale(scale, scale, 1f);

        try {
            updatePopoverAnchor();
            boolean popoverBlocking = accentPopover.isOpen() && accentPopover.contains(mx, my);

            if (gui == null || gui.shadow.getValue()) {
                MinimalRenderer.drawShadow(windowX, windowY, WINDOW_W, WINDOW_H, winR, 18f, 0.55f * openProgress);
            }

            int windowBg = MinimalTheme.windowBg(useGlass);
            MinimalRenderer.drawRoundedRectBorder(windowX, windowY, WINDOW_W, WINDOW_H, winR, 1f,
                    windowBg, MinimalTheme.windowBorder());

            boolean labeledSidebar = MinimalTheme.hasLabeledSidebar();
            boolean isVape = MinimalTheme.isVape();
            boolean isRise = MinimalTheme.isRise();
            float rw = railW();
            float railLeft = windowX + RAIL_X;
            float railTop = windowY + RAIL_Y;
            float railRadius = isVape ? 4f : isRise ? 6f : astolfo ? 7f : RAIL_R;
            // Inset left navigation rail (compact icon rail in Osiris, labeled sidebar in Hades/Vape/Rise).
            MinimalRenderer.drawRoundedRectBorder(railLeft, railTop, rw, RAIL_H, railRadius, 1f,
                    MinimalTheme.railBg(), MinimalTheme.railBorder());

            float rcx = railCenterX();
            if (labeledSidebar) {
                FontRenderer titleF = MinimalTheme.titleFont();
                FontRenderer bodyF = MinimalTheme.bodyFont();
                MinimalIcons.drawLogoMonogram(railLeft + 24f, railTop + LOGO_Y_OFFSET, LOGO_SIZE * 0.92f, accentAnim);
                MinimalTheme.drawText(titleF, "Osiris", railLeft + 44f, railTop + LOGO_Y_OFFSET - MinimalTheme.textHeight(titleF) * 0.5f, MinimalTheme.textPrimary());
                MinimalRenderer.drawRoundedRect(railLeft + 12f, railTop + 46f, rw - 24f, 1f, 0.5f, MinimalTheme.railBorder());

                // Smooth animated sliding active-tab pill styled per theme.
                float pillH = 26f;
                if (isVape) {
                    MinimalRenderer.drawRoundedRectBorder(railLeft + 8f, animatedTabPillY - pillH * 0.5f, rw - 16f, pillH, 3.5f, 0.85f,
                            MinimalTheme.VAPE_CARD_BG_ENABLED, MinimalTheme.withAlpha(accentAnim, 0.65f));
                    MinimalRenderer.drawRoundedRect(railLeft + 9f, animatedTabPillY - 6f, 2f, 12f, 1f, accentAnim);
                } else if (isRise) {
                    MinimalRenderer.drawRoundedRectBorder(railLeft + 8f, animatedTabPillY - pillH * 0.5f, rw - 16f, pillH, 6f, 0.85f,
                            MinimalTheme.withAlpha(accentAnim, 0.20f), MinimalTheme.withAlpha(accentAnim, 0.40f));
                } else {
                    MinimalRenderer.drawRoundedRectBorder(railLeft + 8f, animatedTabPillY - pillH * 0.5f, rw - 16f, pillH, 5.5f, 0.9f,
                            MinimalTheme.withAlpha(accentAnim, 0.16f), MinimalTheme.withAlpha(accentAnim, 0.52f));
                    MinimalRenderer.drawRoundedRect(railLeft + 9f, animatedTabPillY - 7f, 2f, 14f, 1f, accentAnim);
                }

                for (int i = 0; i < TABS.length; i++) {
                    float cy = categoryCenterY(i);
                    boolean active = activeTab.equalsIgnoreCase(TABS[i]);
                    boolean hover = !popoverBlocking && over(mx, my, railLeft + 8f, cy - CAT_HIT_H / 2f, rw - 16f, CAT_HIT_H);
                    int iconColor = active ? accentAnim : hover ? MinimalTheme.textPrimary() : MinimalTheme.iconInactive();
                    int textColor = active ? MinimalTheme.textPrimary() : hover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary();
                    MinimalIcons.drawCategoryIcon(i, railLeft + 24f, cy, 13f, iconColor, active, accentAnim);
                    MinimalTheme.drawText(bodyF, TABS[i], railLeft + 40f, cy - MinimalTheme.textHeight(bodyF) * 0.5f + 0.5f, textColor);
                }

                MinimalRenderer.drawRoundedRect(railLeft + 12f, railTop + RAIL_H - 110f, rw - 24f, 1f, 0.5f, MinimalTheme.railBorder());

                float orbCy = accentOrbY();
                boolean orbHover = !popoverBlocking && over(mx, my, railLeft + 8f, orbCy - 13f, rw - 16f, 26f);
                boolean rainbow = gui != null && gui.isRainbowAccent();
                if (orbHover || accentPopover.isOpen()) {
                    MinimalRenderer.drawRoundedRect(railLeft + 8f, orbCy - 12f, rw - 16f, 24f, 5f, MinimalTheme.cardBg(true));
                }
                MinimalIcons.drawAccentButton(railLeft + 24f, orbCy, 7.5f, accentAnim, accentPopover.isOpen(), orbHover, rainbow);
                MinimalTheme.drawText(bodyF, "Theme Color", railLeft + 40f, orbCy - MinimalTheme.textHeight(bodyF) * 0.5f + 0.5f,
                        orbHover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary());

                float hudBtnCy = hudButtonY();
                boolean hudBtnHover = !popoverBlocking && over(mx, my, railLeft + 8f, hudBtnCy - 13f, rw - 16f, 26f);
                if (hudBtnHover) {
                    MinimalRenderer.drawRoundedRectBorder(railLeft + 8f, hudBtnCy - 12f, rw - 16f, 24f, 5f, 0.9f,
                            MinimalTheme.cardBg(true), MinimalTheme.withAlpha(accentAnim, 0.52f));
                }
                MinimalIcons.drawHudEditorIcon(railLeft + 24f, hudBtnCy, 13f, hudBtnHover ? accentAnim : MinimalTheme.iconInactive());
                MinimalTheme.drawText(bodyF, "HUD Editor", railLeft + 40f, hudBtnCy - MinimalTheme.textHeight(bodyF) * 0.5f + 0.5f,
                        hudBtnHover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary());

                float avCy = avatarY();
                boolean avatarHover = !popoverBlocking && over(mx, my, railLeft + 8f, avCy - 14f, rw - 16f, 28f);
                if (avatarHover) {
                    MinimalRenderer.drawRoundedRectBorder(railLeft + 8f, avCy - 13f, rw - 16f, 26f, 5f, 0.9f,
                            MinimalTheme.cardBg(true), MinimalTheme.withAlpha(accentAnim, 0.52f));
                }
                int rimColor = avatarHover ? MinimalTheme.textPrimary() : MinimalTheme.withAlpha(accentAnim, 0.72f);
                MinimalRenderer.drawPlayerAvatar(railLeft + 24f, avCy, 10.5f, rimColor);
                MinimalTheme.drawText(bodyF, "Configs", railLeft + 40f, avCy - MinimalTheme.textHeight(bodyF) * 0.5f + 0.5f,
                        avatarHover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary());
            } else {
                MinimalIcons.drawLogoMonogram(rcx, railTop + LOGO_Y_OFFSET, LOGO_SIZE, accentAnim);

                for (int i = 0; i < TABS.length; i++) {
                    float cy = categoryCenterY(i);
                    boolean active = activeTab.equalsIgnoreCase(TABS[i]);
                    boolean hover = !popoverBlocking && over(mx, my, rcx - CAT_HIT_W / 2f, cy - CAT_HIT_H / 2f, CAT_HIT_W, CAT_HIT_H);
                    int iconColor = active ? accentAnim : hover ? MinimalTheme.textPrimary() : MinimalTheme.iconInactive();
                    MinimalIcons.drawCategoryIcon(i, rcx, cy, CAT_ICON_SIZE, iconColor, active, accentAnim);
                    if (hover) {
                        tooltipLabel = TABS[i];
                        tooltipY = cy;
                    }
                }

                float orbCy = accentOrbY();
                boolean orbHover = !popoverBlocking && over(mx, my, rcx - ORB_HIT_SIZE / 2f, orbCy - ORB_HIT_SIZE / 2f, ORB_HIT_SIZE, ORB_HIT_SIZE);
                boolean rainbow = gui != null && gui.isRainbowAccent();
                MinimalIcons.drawAccentButton(rcx, orbCy, ORB_RADIUS, accentAnim, accentPopover.isOpen(), orbHover, rainbow);
                if (orbHover && !accentPopover.isOpen()) {
                    tooltipLabel = "Accent";
                    tooltipY = orbCy;
                }

                float hudBtnCy = hudButtonY();
                boolean hudBtnHover = !popoverBlocking && over(mx, my, rcx - HUD_BTN_HIT_SIZE / 2f, hudBtnCy - HUD_BTN_HIT_SIZE / 2f, HUD_BTN_HIT_SIZE, HUD_BTN_HIT_SIZE);
                if (hudBtnHover) {
                    MinimalRenderer.drawRoundedRectBorder(rcx - 12f, hudBtnCy - 12f, 24f, 24f, 6f, 1f,
                            MinimalTheme.cardBg(true), MinimalTheme.withAlpha(accentAnim, 0.55f));
                    tooltipLabel = "HUD Editor";
                    tooltipY = hudBtnCy;
                }
                MinimalIcons.drawHudEditorIcon(rcx, hudBtnCy, 14f, hudBtnHover ? accentAnim : MinimalTheme.iconInactive());

                float avCy = avatarY();
                boolean avatarHover = !popoverBlocking && over(mx, my, rcx - AVATAR_HIT_SIZE / 2f, avCy - AVATAR_HIT_SIZE / 2f, AVATAR_HIT_SIZE, AVATAR_HIT_SIZE);
                int rimColor = avatarHover ? MinimalTheme.textPrimary() : MinimalTheme.withAlpha(accentAnim, 0.72f);
                MinimalRenderer.drawPlayerAvatar(rcx, avCy, AVATAR_RADIUS, rimColor);
                if (avatarHover) {
                    tooltipLabel = "Configs";
                    tooltipY = avCy;
                }
            }

            drawSectionHeader();
            drawSearchBar(popoverBlocking ? -9999f : mx, popoverBlocking ? -9999f : my);
            if (isRenderBarVisible()) {
                drawRenderStyleBar(popoverBlocking ? -9999f : mx, popoverBlocking ? -9999f : my);
            }

            float vx = contentX();
            float vy = viewportY();
            float vw = contentW();
            float vh = viewportH();
            float cw = colW();
            boolean anyCardDragging = false;

            try {
                clip(vx, vy, vw, vh);
                if (visibleCards.isEmpty()) {
                    FontRenderer body = MinimalTheme.bodyFont();
                    String empty = !searchText.trim().isEmpty() ? "No matching modules" : "No modules in this category";
                    float ew = MinimalTheme.textWidth(body, empty);
                    MinimalTheme.drawText(body, empty, vx + (vw - ew) * 0.5f, vy + 36f, MinimalTheme.textDisabled());
                } else {
                    float cardMx = popoverBlocking ? -9999f : mx;
                    float cardMy = popoverBlocking ? -9999f : my;
                    boolean cursorInViewport = !popoverBlocking && over(mx, my, vx, vy, vw, vh);
                    float leftY = 0f;
                    float rightY = 0f;
                    for (int i = 0; i < visibleCards.size(); i++) {
                        MinimalModuleCard card = visibleCards.get(i);
                        boolean leftCol = (i % 2 == 0);
                        float cardX = vx + (leftCol ? 0f : cw + COL_GAP);
                        float cardY = vy + (leftCol ? leftY : rightY) - scroll;
                        float currentH = card.getHeight();
                        boolean hovered = cursorInViewport && over(mx, my, cardX, cardY, cw, currentH);
                        card.updateAnimations(delta, hovered);
                        float cardH = card.getHeight();
                        boolean cardDragging = card.isDragging();
                        if (cardDragging) {
                            anyCardDragging = true;
                        }

                        boolean inView = cardY + cardH >= vy - 4f && cardY <= vy + vh + 4f;
                        if (inView || cardDragging) {
                            card.draw(cardX, cardY, cw, cardMx, cardMy, delta, accentAnim, binding == card.getModule());
                        }
                        if (inView && cursorInViewport && !popoverBlocking && !accentPopover.isOpen()) {
                            if (card.isHeaderHovered(mx, my, cardX, cardY, cw)) {
                                if (card.isBindModeHovered(mx, my, cardX, cardY, cw)) {
                                    hoveredBindModeModule = card.getModule();
                                } else {
                                    hoveredModule = card.getModule();
                                }
                            } else {
                                Property<?> prop = card.getHoveredProperty(mx, my, cardX, cardY, cw);
                                if (prop != null) {
                                    hoveredProperty = prop;
                                    hoveredPropertyModule = card.getModule();
                                }
                            }
                        }

                        if (leftCol) {
                            leftY += cardH + CARD_GAP;
                        } else {
                            rightY += cardH + CARD_GAP;
                        }
                    }
                }
            } finally {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }

            float max = maxScroll();
            if (max > 0.5f) {
                float thumbH = Math.max(22f, vh * vh / (vh + max));
                float thumbY = vy + (vh - thumbH) * clamp(scroll / max, 0f, 1f);
                MinimalRenderer.drawRoundedRect(windowX + WINDOW_W - 7f, thumbY, 2.5f, thumbH, 1.25f, 0x38FFFFFF);
            }

            if (tooltipLabel != null && !accentPopover.isOpen()) {
                drawTooltipPill(tooltipLabel, windowX + RAIL_X + rw + 7f, tooltipY);
            }

            if (!anyCardDragging && !accentPopover.isOpen()) {
                if (hoveredBindModeModule != null) {
                    boolean hold = hoveredBindModeModule.isHoldBind();
                    drawDescriptionTooltip(
                            "Bind Mode: " + (hold ? "Hold" : "Toggle"),
                            "Click to switch this module between Toggle (press on/off) and Hold (active while key is held).",
                            mx, my
                    );
                } else if (hoveredModule != null) {
                    String name = hoveredModule.getName() != null ? hoveredModule.getName() : "";
                    String desc = hoveredModule.getDescription();
                    if (desc == null || desc.trim().isEmpty()) {
                        desc = ModuleCatalog.description(name);
                    }
                    drawDescriptionTooltip(name, desc, mx, my);
                } else if (hoveredProperty != null) {
                    String propName = hoveredProperty.getName() != null ? hoveredProperty.getName() : "";
                    String desc = PropertyDescriptions.describe(hoveredPropertyModule, hoveredProperty);
                    drawDescriptionTooltip(propName, desc, mx, my);
                }
            }

            accentPopover.draw(mx, my, delta, accentAnim);
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();
        }

        updateMovement();
    }

    private void drawSearchBar(float mx, float my) {
        float sx = contentX() + contentW() - SEARCH_W;
        float sy = contentY();
        float sw = SEARCH_W;
        int border = searchFocused ? MinimalTheme.withAlpha(accentAnim, 0.72f) : MinimalTheme.windowBorder();
        MinimalRenderer.drawRoundedRectBorder(sx, sy, sw, TOP_BAR_H, MinimalTheme.controlRadius(), 1f, MinimalTheme.controlBg(), border);

        // Minimal magnifying glass glyph.
        int glyphColor = searchFocused ? accentAnim : MinimalTheme.textDisabled();
        float glyphCy = sy + TOP_BAR_H * 0.5f;
        MinimalRenderer.drawCircleOutline(sx + 13f, glyphCy - 1f, 4f, 1.2f, glyphColor);
        MinimalRenderer.drawLine(sx + 16f, glyphCy + 2f, sx + 19f, glyphCy + 5f, 1.2f, glyphColor);

        FontRenderer body = MinimalTheme.bodyFont();
        float textY = sy + (TOP_BAR_H - MinimalTheme.textHeight(body)) * 0.5f + 0.5f;
        boolean blink = searchFocused && ((System.currentTimeMillis() / 450L) & 1L) == 0L;
        if (searchText.isEmpty()) {
            String placeholder = blink ? "| Search modules..." : "Search modules...";
            MinimalTheme.drawText(body, placeholder, sx + 26f, textY, MinimalTheme.textDisabled());
        } else {
            String shown = MinimalTheme.fit(body, searchText + (blink ? "|" : ""), sw - 54f);
            MinimalTheme.drawText(body, shown, sx + 26f, textY, MinimalTheme.textPrimary());

            boolean clearHover = over(mx, my, sx + sw - 24f, sy, 24f, TOP_BAR_H);
            int clearColor = clearHover ? MinimalTheme.textPrimary() : MinimalTheme.textDisabled();
            float cx = sx + sw - 12f;
            float cy = sy + TOP_BAR_H * 0.5f;
            MinimalRenderer.drawLine(cx - 3f, cy - 3f, cx + 3f, cy + 3f, 1.2f, clearColor);
            MinimalRenderer.drawLine(cx + 3f, cy - 3f, cx - 3f, cy + 3f, 1.2f, clearColor);
        }
    }

    private void drawSectionHeader() {
        float sx = contentX();
        float sy = contentY();
        float sw = contentW() - SEARCH_W - 8f;
        MinimalRenderer.drawRoundedRectBorder(
                sx, sy, sw, TOP_BAR_H, MinimalTheme.controlRadius(), 1f,
                MinimalTheme.withAlpha(MinimalTheme.controlBg(), MinimalTheme.isAstolfo() ? 0.92f : 0.72f),
                MinimalTheme.railBorder()
        );

        boolean showingSearch = !searchText.trim().isEmpty();
        float iconCx = sx + 13f;
        float iconCy = sy + TOP_BAR_H * 0.5f;
        if (showingSearch) {
            MinimalRenderer.drawCircleOutline(iconCx - 0.8f, iconCy - 0.8f, 3.6f, 1.2f, accentAnim);
            MinimalRenderer.drawLine(iconCx + 1.9f, iconCy + 1.9f, iconCx + 4.4f, iconCy + 4.4f, 1.2f, accentAnim);
        } else {
            MinimalIcons.drawCategoryIcon(activeTabIndex(), iconCx, iconCy, 12f, accentAnim, false, accentAnim);
        }

        String sectionTitle = showingSearch ? "Search Results" : activeTab;
        FontRenderer titleFont = MinimalTheme.titleFont();
        FontRenderer smallFont = MinimalTheme.smallFont();

        String countStr = String.valueOf(visibleCards.size());
        float badgeH = 16f;
        float badgeW = Math.max(22f, MinimalTheme.textWidth(smallFont, countStr) + 10f);
        float badgeX = sx + sw - 6f - badgeW;
        float badgeY = sy + (TOP_BAR_H - badgeH) * 0.5f;

        float maxTitleW = Math.max(0f, badgeX - 8f - (sx + 25f));
        float titleH = MinimalTheme.textHeight(titleFont);
        MinimalTheme.drawText(
                titleFont,
                MinimalTheme.fit(titleFont, sectionTitle, maxTitleW),
                sx + 25f,
                sy + (TOP_BAR_H - titleH) * 0.5f + 0.5f,
                MinimalTheme.textPrimary()
        );

        MinimalRenderer.drawRoundedRectBorder(
                badgeX, badgeY, badgeW, badgeH, 4f, 1f,
                MinimalTheme.withAlpha(accentAnim, 0.16f),
                MinimalTheme.withAlpha(accentAnim, 0.34f)
        );
        float countW = MinimalTheme.textWidth(smallFont, countStr);
        float countH = MinimalTheme.textHeight(smallFont);
        MinimalTheme.drawText(
                smallFont,
                countStr,
                badgeX + (badgeW - countW) * 0.5f,
                badgeY + (badgeH - countH) * 0.5f + 0.5f,
                MinimalTheme.lighten(accentAnim, 0.25f)
        );
    }

    private void drawDescriptionTooltip(String title, String description, float mx, float my) {
        String safeTitle = title != null ? title : "";
        FontRenderer descFont = MinimalTheme.descriptionFont();
        FontRenderer titleFont = descFont != null ? descFont : MinimalTheme.titleFont();
        float maxDescW = 290f;
        List<String> lines = (description == null || description.trim().isEmpty())
                ? Collections.<String>emptyList()
                : wrapText(descFont, description.trim(), maxDescW);

        float contentW = MinimalTheme.textWidth(titleFont, safeTitle);
        for (String line : lines) {
            contentW = Math.max(contentW, MinimalTheme.textWidth(descFont, line));
        }
        float padX = 10f;
        float padY = 8f;
        float tipW = Math.min(316f, contentW + padX * 2f);
        float titleH = MinimalTheme.textHeight(titleFont);
        float lineH = Math.max(15f, MinimalTheme.textHeight(descFont) + 3f);
        float tipH = padY * 2f + titleH + (lines.isEmpty() ? 0f : 4f + lines.size() * lineH);

        float tipX = clamp(mx + 12f, windowX + 8f, windowX + WINDOW_W - tipW - 8f);
        float tipY = clamp(my + 12f, windowY + 8f, windowY + WINDOW_H - tipH - 8f);

        MinimalRenderer.drawShadow(tipX, tipY, tipW, tipH, 7f, 10f, 0.48f);
        MinimalRenderer.drawRoundedRectBorder(
                tipX, tipY, tipW, tipH, 7f, 1f,
                MinimalTheme.popoverBg(),
                MinimalTheme.blend(MinimalTheme.windowBorder(), accentAnim, 0.34f)
        );
        MinimalTheme.drawText(titleFont, MinimalTheme.fit(titleFont, safeTitle, Math.max(0f, tipW - padX * 2f)),
                tipX + padX, tipY + padY, accentAnim);
        if (!lines.isEmpty()) {
            float ly = tipY + padY + titleH + 4f;
            for (String line : lines) {
                MinimalTheme.drawText(descFont, line, tipX + padX, ly, MinimalTheme.textSecondary());
                ly += lineH;
            }
        }
    }

    private static List<String> wrapText(FontRenderer font, String text, float maxWidth) {
        List<String> lines = new ArrayList<>();
        String current = "";
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) continue;
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (!current.isEmpty() && MinimalTheme.textWidth(font, candidate) > maxWidth) {
                lines.add(current);
                current = MinimalTheme.fit(font, word, maxWidth);
            } else {
                current = candidate;
            }
        }
        if (!current.isEmpty()) {
            lines.add(current);
        }
        return lines;
    }

    private int activeTabIndex() {
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i].equalsIgnoreCase(activeTab)) {
                return i;
            }
        }
        return 0;
    }

    private void drawTooltipPill(String label, float x, float centerY) {
        FontRenderer small = MinimalTheme.smallFont();
        float tw = MinimalTheme.textWidth(small, label);
        float th = MinimalTheme.textHeight(small);
        float pillW = tw + 14f;
        float pillH = 20f;
        float py = centerY - pillH * 0.5f;
        MinimalRenderer.drawShadow(x, py, pillW, pillH, 5f, 6f, 0.35f);
        MinimalRenderer.drawRoundedRectBorder(x, py, pillW, pillH, 5f, 1f, MinimalTheme.popoverBg(), MinimalTheme.windowBorder());
        MinimalTheme.drawText(small, label, x + 7f, py + (pillH - th) * 0.5f + 0.5f, MinimalTheme.textPrimary());
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (closing) {
            return;
        }
        float mx = localX(mouseX);
        float my = localY(mouseY);

        // Route to accent popover first; clicks outside close it and are consumed (no leak to cards).
        if (accentPopover.isOpen()) {
            if (accentPopover.mouseClicked(mx, my, button)) {
                return;
            }
            accentPopover.setOpen(false);
            return;
        }

        if (!over(mx, my, windowX, windowY, WINDOW_W, WINDOW_H)) {
            searchFocused = false;
            clearCardFocusExcept(null);
            return;
        }

        float searchX = contentX() + contentW() - SEARCH_W;
        float searchY = contentY();
        if (button == 0 && over(mx, my, searchX, searchY, SEARCH_W, TOP_BAR_H)) {
            searchFocused = true;
            myau.util.AstolfoSoundPlayer.playSearchClick();
            clearCardFocusExcept(null);
            if (!searchText.isEmpty() && over(mx, my, searchX + SEARCH_W - 24f, searchY, 24f, TOP_BAR_H)) {
                searchText = "";
                scroll = targetScroll = 0f;
                rebuildCards();
            }
            return;
        }
        searchFocused = false;

        float rcx = railCenterX();
        float railHitW = MinimalTheme.hasLabeledSidebar() ? railW() - 16f : CAT_HIT_W;
        float utilHitW = MinimalTheme.hasLabeledSidebar() ? railW() - 16f : ORB_HIT_SIZE;
        float avHitW = MinimalTheme.hasLabeledSidebar() ? railW() - 16f : AVATAR_HIT_SIZE;
        if (button == 0) {
            for (int i = 0; i < TABS.length; i++) {
                float cy = categoryCenterY(i);
                if (over(mx, my, rcx - railHitW / 2f, cy - CAT_HIT_H / 2f, railHitW, CAT_HIT_H)) {
                    activeTab = TABS[i];
                    myau.util.AstolfoSoundPlayer.playCategorySwitch();
                    searchFocused = false;
                    searchText = "";
                    binding = null;
                    clearCardFocusExcept(null);
                    scroll = targetScroll = 0f;
                    rebuildCards();
                    return;
                }
            }

            if (over(mx, my, rcx - utilHitW / 2f, accentOrbY() - ORB_HIT_SIZE / 2f, utilHitW, ORB_HIT_SIZE)) {
                searchFocused = false;
                clearCardFocusExcept(null);
                updatePopoverAnchor();
                accentPopover.toggle();
                return;
            }

            if (over(mx, my, rcx - utilHitW / 2f, hudButtonY() - HUD_BTN_HIT_SIZE / 2f, utilHitW, HUD_BTN_HIT_SIZE)) {
                searchFocused = false;
                accentPopover.setOpen(false);
                clearCardFocusExcept(null);
                openingSubScreen = true;
                this.mc.displayGuiScreen(new myau.ui.hud.HudEditorScreen());
                return;
            }

            if (over(mx, my, rcx - avHitW / 2f, avatarY() - AVATAR_HIT_SIZE / 2f, avHitW, AVATAR_HIT_SIZE)) {
                searchFocused = false;
                accentPopover.setOpen(false);
                clearCardFocusExcept(null);
                openingSubScreen = true;
                this.mc.displayGuiScreen(new OsirisConfigMenu(this));
                return;
            }

            if (isRenderBarVisible() && handleRenderStyleBarClick(mx, my)) {
                return;
            }
        }

        float vx = contentX();
        float vy = viewportY();
        float vw = contentW();
        float vh = viewportH();
        float cw = colW();

        if (over(mx, my, vx, vy, vw, vh)) {
            float leftY = 0f;
            float rightY = 0f;
            for (int i = 0; i < visibleCards.size(); i++) {
                MinimalModuleCard card = visibleCards.get(i);
                boolean leftCol = (i % 2 == 0);
                float cardX = vx + (leftCol ? 0f : cw + COL_GAP);
                float cardY = vy + (leftCol ? leftY : rightY) - scroll;
                float cardH = card.getHeight();
                if (over(mx, my, cardX, cardY, cw, cardH)) {
                    searchFocused = false;
                    clearCardFocusExcept(card);
                    int result = card.mouseClicked(mx, my, button, cardX, cardY, cw);
                    if (result == 2) {
                        binding = card.getModule();
                        return;
                    }
                    if (result == 1) {
                        return;
                    }
                }
                if (leftCol) {
                    leftY += cardH + CARD_GAP;
                } else {
                    rightY += cardH + CARD_GAP;
                }
            }
            clearCardFocusExcept(null);
            return;
        }

        if (button == 0) {
            clearCardFocusExcept(null);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        float mx = localX(Mouse.getEventX() * width / (float) Math.max(1, mc.displayWidth));
        float my = localY(height - Mouse.getEventY() * height / (float) Math.max(1, mc.displayHeight) - 1f);
        if (accentPopover.isOpen()) {
            return;
        }
        if (over(mx, my, contentX(), viewportY(), contentW(), viewportH())) {
            float amount = wheel > 0 ? -36f : 36f;
            targetScroll = clamp(targetScroll + amount, 0f, maxScroll());
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        accentPopover.mouseReleased();
        releaseAllControls();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        // Priority 1: active module keybind capture.
        if (binding != null) {
            if (keyCode != Keyboard.KEY_ESCAPE) {
                binding.setKey(keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK ? 0 : keyCode);
            }
            binding = null;
            return;
        }

        // Ctrl+F focuses the always-visible search bar across all tabs.
        if (keyCode == Keyboard.KEY_F && isCtrlDown()) {
            accentPopover.setOpen(false);
            clearCardFocusExcept(null);
            searchFocused = true;
            return;
        }

        // Priority 2: accent popover (handles hex typing and Escape to unfocus/close).
        if (accentPopover.isOpen()) {
            if (accentPopover.keyTyped(typedChar, keyCode) || keyCode == Keyboard.KEY_ESCAPE) {
                return;
            }
        }

        // Priority 3: Escape clears and unfocuses search without closing GUI.
        if ((searchFocused || !searchText.isEmpty()) && keyCode == Keyboard.KEY_ESCAPE) {
            searchFocused = false;
            searchText = "";
            scroll = targetScroll = 0f;
            rebuildCards();
            return;
        }

        if (searchFocused) {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                searchFocused = false;
                return;
            }
            if (keyCode == Keyboard.KEY_BACK) {
                if (!searchText.isEmpty()) {
                    searchText = searchText.substring(0, searchText.length() - 1);
                }
            } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && searchText.length() < 48) {
                searchText += typedChar;
            }
            scroll = targetScroll = 0f;
            rebuildCards();
            return;
        }

        // Priority 4: card text/numeric editing consumes input (including Escape).
        for (MinimalModuleCard card : visibleCards) {
            if (card.isTyping()) {
                card.keyTyped(typedChar, keyCode);
                return;
            }
        }

        // Priority 5: close GUI with fade-out animation.
        if (keyCode == Keyboard.KEY_ESCAPE) {
            closing = true;
            accentPopover.mouseReleased();
            releaseAllControls();
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        binding = null;
        searchFocused = false;
        accentPopover.mouseReleased();
        accentPopover.setOpen(false);
        clearCardFocusExcept(null);
        releaseAllControls();
        KeyBinding.unPressAllKeys();
        boolean keepingOpenForSubScreen = openingSubScreen;
        openingSubScreen = false;
        ClickGUIModule gui = MinimalTheme.guiModule();
        if (gui != null && !gui.isSwitchingGuiStyle() && !keepingOpenForSubScreen) {
            gui.setEnabled(false);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void updatePopoverAnchor() {
        float anchorX = windowX + RAIL_X + railW() + 8f;
        float anchorY = accentOrbY() - accentPopover.getHeight() + 18f;
        accentPopover.setAnchor(anchorX, anchorY, width / scale, height / scale);
    }

    private boolean isTyping() {
        if (binding != null || searchFocused || accentPopover.isTyping()) {
            return true;
        }
        for (MinimalModuleCard card : visibleCards) {
            if (card.isTyping()) {
                return true;
            }
        }
        return false;
    }

    private void updateMovement() {
        if (Myau.moduleManager == null) {
            return;
        }
        Module mod = Myau.moduleManager.getModule("InvWalk");
        if (!(mod instanceof InvWalk)) {
            return;
        }
        InvWalk invWalk = (InvWalk) mod;
        if (invWalk.isEnabled() && invWalk.guiEnabled.getValue()) {
            if (isTyping()) {
                KeyBinding.unPressAllKeys();
            } else {
                invWalk.pressMovementKeys(true);
            }
        }
    }

    private void releaseAllControls() {
        for (MinimalModuleCard card : visibleCards) {
            card.mouseReleased();
        }
    }

    private void clearCardFocusExcept(MinimalModuleCard keep) {
        for (MinimalModuleCard card : cardCache.values()) {
            if (card != keep) {
                card.mouseClicked(-9999f, -9999f, 0, 0f, 0f, 0f);
            }
        }
    }

    private void setAccentImmediate(int argb) {
        int full = 0xFF000000 | (argb & 0xFFFFFF);
        accentAnim = full;
        accentR = (full >> 16) & 0xFF;
        accentG = (full >> 8) & 0xFF;
        accentB = full & 0xFF;
    }

    private void updateAccent(int targetArgb, float delta) {
        int full = 0xFF000000 | (targetArgb & 0xFFFFFF);
        accentR = AnimationUtil.animateSmooth((full >> 16) & 0xFF, accentR, 12f, delta);
        accentG = AnimationUtil.animateSmooth((full >> 8) & 0xFF, accentG, 12f, delta);
        accentB = AnimationUtil.animateSmooth(full & 0xFF, accentB, 12f, delta);
        int r = Math.max(0, Math.min(255, Math.round(accentR)));
        int g = Math.max(0, Math.min(255, Math.round(accentG)));
        int b = Math.max(0, Math.min(255, Math.round(accentB)));
        accentAnim = (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    private float computeScale() {
        float maxFit = Math.max(0.25f, Math.min((width - 12f) / WINDOW_W, (height - 12f) / WINDOW_H));
        float desired = 0.85f * myau.module.modules.HUD.getUiScale();
        return Math.max(0.25f, Math.min(maxFit, desired));
    }

    private void centerWindow() {
        windowX = (width / scale - WINDOW_W) * 0.5f;
        windowY = (height / scale - WINDOW_H) * 0.5f;
    }

    private float railW() {
        if (MinimalTheme.isVape()) return 122f;
        if (MinimalTheme.isRise()) return 128f;
        return MinimalTheme.isAstolfo() ? 138f : RAIL_W;
    }

    private float contentW() {
        if (MinimalTheme.hasLabeledSidebar()) {
            return WINDOW_W - (railW() + 34f);
        }
        return CONTENT_W;
    }

    private float colW() {
        return (contentW() - COL_GAP) / 2f;
    }

    private float railCenterX() {
        return windowX + RAIL_X + railW() * 0.5f;
    }

    private float categoryCenterY(int index) {
        return windowY + RAIL_Y + CAT_START_Y_OFFSET + index * CAT_STEP_Y;
    }

    private float accentOrbY() {
        return windowY + RAIL_Y + RAIL_H - ORB_BOTTOM_OFFSET;
    }

    private float hudButtonY() {
        return windowY + RAIL_Y + RAIL_H - HUD_BTN_BOTTOM_OFFSET;
    }

    private float avatarY() {
        return windowY + RAIL_Y + RAIL_H - AVATAR_BOTTOM_OFFSET;
    }

    private float contentX() {
        return windowX + (MinimalTheme.hasLabeledSidebar() ? (RAIL_X + railW() + 12f) : CONTENT_X);
    }

    private float contentY() {
        return windowY + CONTENT_Y;
    }

    private static final float RENDER_BAR_H = 22f;
    private static final float RENDER_BAR_GAP = 6f;
    private static final String[] RENDER_BAR_LABELS = {"Follow GUI", "Client", "Vape", "Rise", "Custom"};
    private static final int[] RENDER_BAR_VALUES = {0, 1, 3, 4, -1}; // 0=Follow GUI, 1=Client (Osiris/Hades), 3=Vape, 4=Rise, -1=Custom

    private boolean isRenderBarVisible() {
        return "Render".equalsIgnoreCase(activeTab) && searchText.trim().isEmpty();
    }

    private int detectGlobalRenderStyle() {
        List<Module> renderModules = ModuleCatalog.modules("Render");
        int seen = -2;
        for (Module m : renderModules) {
            if (m == null || m.isHiddenFromGui()) continue;
            myau.property.properties.ModeProperty prop = m.getVisualStyleProperty();
            if (prop == null) continue;
            int val = prop.getValue();
            if (seen == -2) {
                seen = val;
            } else if (seen != val) {
                return -1; // Custom (mixed)
            }
        }
        if (seen == 0) return 0; // Follow GUI
        if (seen == 1 || seen == 2) return 1; // Client (Osiris or Hades)
        if (seen == 3) return 3; // Vape
        if (seen == 4) return 4; // Rise
        return -1; // Custom (mixed)
    }

    private void drawRenderStyleBar(float mx, float my) {
        float bx = contentX();
        float by = contentY() + HEADER_OFFSET;
        float bw = contentW();
        MinimalRenderer.drawRoundedRectBorder(
                bx, by, bw, RENDER_BAR_H, MinimalTheme.controlRadius(), 0.9f,
                MinimalTheme.withAlpha(MinimalTheme.controlBg(), 0.85f),
                MinimalTheme.railBorder()
        );

        FontRenderer small = MinimalTheme.smallFont();
        String label = "Render Style";
        float labelH = MinimalTheme.textHeight(small);
        MinimalTheme.drawText(small, label, bx + 8f, by + (RENDER_BAR_H - labelH) * 0.5f + 0.5f, MinimalTheme.textSecondary());

        int current = detectGlobalRenderStyle();
        float right = bx + bw - 4f;
        float pillH = RENDER_BAR_H - 6f;
        float pillY = by + 3f;
        float gap = 3.5f;

        for (int i = RENDER_BAR_LABELS.length - 1; i >= 0; i--) {
            String txt = RENDER_BAR_LABELS[i];
            float pillW = Math.max(34f, MinimalTheme.textWidth(small, txt) + 10f);
            float pillX = right - pillW;
            boolean active = (current == RENDER_BAR_VALUES[i]);
            boolean hover = over(mx, my, pillX, pillY, pillW, pillH);

            int bg = active
                    ? MinimalTheme.withAlpha(accentAnim, 0.22f)
                    : hover ? MinimalTheme.withAlpha(MinimalTheme.textPrimary(), 0.08f) : MinimalTheme.cardBg(false);
            int border = active
                    ? MinimalTheme.withAlpha(accentAnim, 0.70f)
                    : MinimalTheme.railBorder();
            int fg = active ? MinimalTheme.textPrimary() : hover ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary();

            MinimalRenderer.drawRoundedRectBorder(pillX, pillY, pillW, pillH, 3.5f, 0.8f, bg, border);
            float tw = MinimalTheme.textWidth(small, txt);
            MinimalTheme.drawText(small, txt, pillX + (pillW - tw) * 0.5f, pillY + (pillH - labelH) * 0.5f + 0.5f, fg);
            right = pillX - gap;
        }
    }

    private boolean handleRenderStyleBarClick(float mx, float my) {
        float bx = contentX();
        float by = contentY() + HEADER_OFFSET;
        float bw = contentW();
        if (!over(mx, my, bx, by, bw, RENDER_BAR_H)) {
            return false;
        }
        FontRenderer small = MinimalTheme.smallFont();
        float right = bx + bw - 4f;
        float pillH = RENDER_BAR_H - 6f;
        float pillY = by + 3f;
        float gap = 3.5f;

        for (int i = RENDER_BAR_LABELS.length - 1; i >= 0; i--) {
            String txt = RENDER_BAR_LABELS[i];
            float pillW = Math.max(34f, MinimalTheme.textWidth(small, txt) + 10f);
            float pillX = right - pillW;
            if (over(mx, my, pillX, pillY, pillW, pillH)) {
                int target = RENDER_BAR_VALUES[i];
                if (target >= 0) {
                    int applied = (target == 1) ? (MinimalTheme.isAstolfo() ? 2 : 1) : target;
                    for (Module m : ModuleCatalog.modules("Render")) {
                        if (m == null || m.isHiddenFromGui()) continue;
                        myau.property.properties.ModeProperty prop = m.getVisualStyleProperty();
                        if (prop != null) {
                            prop.setValue(applied);
                        }
                    }
                }
                myau.util.AstolfoSoundPlayer.playCategorySwitch();
                return true;
            }
            right = pillX - gap;
        }
        return true;
    }

    private float viewportY() {
        return contentY() + HEADER_OFFSET + (isRenderBarVisible() ? (RENDER_BAR_H + RENDER_BAR_GAP) : 0f);
    }

    private float viewportH() {
        return CONTENT_H - HEADER_OFFSET - (isRenderBarVisible() ? (RENDER_BAR_H + RENDER_BAR_GAP) : 0f);
    }

    private float maxScroll() {
        if (visibleCards.isEmpty()) {
            return 0f;
        }
        float leftY = 0f;
        float rightY = 0f;
        int leftCount = 0;
        int rightCount = 0;
        for (int i = 0; i < visibleCards.size(); i++) {
            float h = visibleCards.get(i).getHeight();
            if (i % 2 == 0) {
                leftY += h + CARD_GAP;
                leftCount++;
            } else {
                rightY += h + CARD_GAP;
                rightCount++;
            }
        }
        if (leftCount > 0) leftY -= CARD_GAP;
        if (rightCount > 0) rightY -= CARD_GAP;
        float contentHeight = Math.max(leftY, rightY) + 2f;
        return Math.max(0f, contentHeight - viewportH());
    }

    private float localX(float x) {
        return ((x - width / 2f) / visualScale + width / 2f) / scale;
    }

    private float localY(float y) {
        return ((y - height / 2f) / visualScale + height / 2f) / scale;
    }

    private void clip(float x, float y, float w, float h) {
        RenderUtil.scissor(
                width / 2f + (x * scale - width / 2f) * visualScale,
                height / 2f + (y * scale - height / 2f) * visualScale,
                w * scale * visualScale,
                h * scale * visualScale
        );
    }

    private static void ensureFontsReady() {
        try {
            if (Display.isCreated()) {
                MinimalTheme.markFontsReady();
            }
        } catch (Throwable ignored) {
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, Math.max(min, max)));
    }

    private static boolean over(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static boolean isCtrlDown() {
        try {
            if (!Keyboard.isCreated()) {
                return false;
            }
            return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
