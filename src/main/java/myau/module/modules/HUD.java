package myau.module.modules;

import myau.Myau;
import myau.enums.BlinkModules;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.Render2DEvent;
import myau.events.TickEvent;
import myau.font.CFontRenderer;
import myau.font.FontProcess;
import myau.mixin.IAccessorGuiChat;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class HUD extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    private static final Set<Class<?>> RENDER_MODULES = new HashSet<>(Arrays.<Class<?>>asList(
            PlayerESP.class, Chams.class, FullBright.class, NameTags.class,
            DamageTags.class, Saturation.class, PotionHUD.class, Indicators.class,
            BedESP.class, ItemESP.class, AntiDebuff.class, AntiObfuscate.class,
            NoCameraClip.class, NoHurtCam.class, DamageTint.class, FreeLook.class,
            HUD.class, ClickGUIModule.class, Trajectories.class, Ambience.class,
            Radar.class, RenderFixes.class, FPScounter.class, HitParticleEffects.class,
            Notifications.class, Keystrokes.class, Animations.class, Hotbar.class,
            Crosshair.class, ArmorHUD.class, InventoryHUD.class, HitGlow.class, DashTrail.class,
            BlockOverlay.class, BreakProgress.class, ItemPhysics.class
    ));
    private static final Set<Class<?>> PLAYER_MODULES = new HashSet<>(Arrays.<Class<?>>asList(
            AutoHeal.class, AutoTool.class, ChestStealer.class, InvManager.class,
            Scaffold.class, AutoBlockIn.class, AutoSwap.class, AntiFireball.class,
            FastPlace.class, DelayRemover.class, Freecam.class, NoRotate.class,
            AutoGapple.class, InventoryClicker.class, BedNuker.class, AutoBedDef.class,
            Refill.class, WaterBucket.class
    ));
    private static final Set<Class<?>> MISC_MODULES = new HashSet<>(Arrays.<Class<?>>asList(
            Spammer.class, NickHider.class, DummyPlayer.class, FlagDetector.class,
            ClientSpoofer.class, AutoHypixel.class, AutoAuth.class, AutoWho.class,
            BedwarUtils.class
    ));

    private List<Module> activeModules = new ArrayList<>();

    public final ModeProperty section = new ModeProperty("Section", 0, new String[]{"Layout", "Style", "Colors", "Extras"});

    // Layout (0)
    public final ModeProperty uiScaleMode = new ModeProperty("UI Scale Mode", 0, new String[]{"Auto", "Manual"}, () -> this.section.getValue() == 0);
    public final FloatProperty manualScale = new FloatProperty("Manual Scale", 1.0F, 0.5F, 2.0F, () -> this.section.getValue() == 0 && this.uiScaleMode.getValue() == 1);
    public final ModeProperty posX = new ModeProperty("Horizontal Position", 0, new String[]{"Right", "Left"}, () -> this.section.getValue() == 0);
    public final ModeProperty posY = new ModeProperty("Vertical Position", 0, new String[]{"Top", "Bottom"}, () -> this.section.getValue() == 0);
    public final IntProperty offsetX = new IntProperty("Offset X", 4, 0, 120, () -> this.section.getValue() == 0);
    public final IntProperty offsetY = new IntProperty("Offset Y", 4, 0, 120, () -> this.section.getValue() == 0);

    // Style (1)
    public final ModeProperty fontMode = new ModeProperty("Font", 0, new String[]{"Google Sans", "Nunito", "Tenacity", "Tenacity Bold", "SF Pro", "Sans", "Minecraft"}, () -> this.section.getValue() == 1);
    public final PercentProperty background = new PercentProperty("Background Opacity", 45, () -> this.section.getValue() == 1);
    public final ModeProperty sidebarMode = new ModeProperty("Sidebar", 0, new String[]{"Right", "Left", "None"}, () -> this.section.getValue() == 1);
    public final BooleanProperty rounded = new BooleanProperty("Rounded", true, () -> this.section.getValue() == 1);
    public final BooleanProperty shadow = new BooleanProperty("Text Shadow", true, () -> this.section.getValue() == 1);
    public final BooleanProperty suffixes = new BooleanProperty("Suffixes", true, () -> this.section.getValue() == 1);
    public final BooleanProperty lowerCase = new BooleanProperty("Lowercase", false, () -> this.section.getValue() == 1);

    // Colors (2)
    public final ModeProperty colorMode = new ModeProperty("Color Mode", 0, new String[]{"Custom", "Gradient", "Rainbow", "Chroma", "Astolfo"}, () -> this.section.getValue() == 2);
    public final ColorProperty custom1 = new ColorProperty("Primary Color", 0xE87454, () -> this.section.getValue() == 2 && (this.colorMode.getValue() == 0 || this.colorMode.getValue() == 1));
    public final ColorProperty custom2 = new ColorProperty("Secondary Color", 0x4FC3F7, () -> this.section.getValue() == 2 && this.colorMode.getValue() == 1);
    public final FloatProperty colorSpeed = new FloatProperty("Color Speed", 1.0F, 0.5F, 2.0F, () -> this.section.getValue() == 2 && this.colorMode.getValue() != 0);
    public final PercentProperty colorSaturation = new PercentProperty("Saturation", 70, () -> this.section.getValue() == 2 && this.colorMode.getValue() >= 2);
    public final PercentProperty colorBrightness = new PercentProperty("Brightness", 100, () -> this.section.getValue() == 2 && this.colorMode.getValue() >= 2);

    // Extras (3)
    public final BooleanProperty hideRender = new BooleanProperty("Hide Render", false, () -> this.section.getValue() == 3);
    public final BooleanProperty hidePlayer = new BooleanProperty("Hide Player", false, () -> this.section.getValue() == 3);
    public final BooleanProperty hideMisc = new BooleanProperty("Hide Misc", false, () -> this.section.getValue() == 3);
    public final BooleanProperty chatOutline = new BooleanProperty("Chat Outline", true, () -> this.section.getValue() == 3);
    public final BooleanProperty blinkTimer = new BooleanProperty("Blink Timer", true, () -> this.section.getValue() == 3);
    public final BooleanProperty toggleSound = new BooleanProperty("Toggle Sounds", true, () -> this.section.getValue() == 3);
    public final BooleanProperty toggleAlerts = new BooleanProperty("Toggle Alerts", false, () -> this.section.getValue() == 3);

    CFontRenderer fontRenderer;
    private CFontRenderer nunitoFontRenderer;
    private int lastFontMode = -1;

    public HUD() {
        super("HUD", true, true, "Displays active modules and configures global HUD scaling and colors.");
        updateFontRenderer();
    }

    public static float getUiScale() {
        return getUiScale(mc);
    }

    public static float getUiScale(Minecraft minecraft) {
        HUD hud = null;
        if (Myau.moduleManager != null) {
            Module module = Myau.moduleManager.modules.get(HUD.class);
            if (module instanceof HUD) {
                hud = (HUD) module;
            }
        }
        if (hud == null || hud.uiScaleMode.getValue() == 0) {
            return 1.0F;
        }
        float manual = Math.max(0.5F, Math.min(2.0F, hud.manualScale.getValue()));
        if (minecraft == null || minecraft.displayWidth <= 0 || minecraft.displayHeight <= 0) {
            return manual;
        }
        int factor = Math.max(1, new ScaledResolution(minecraft).getScaleFactor());
        return (2.0F / factor) * manual;
    }

    public boolean isMinecraftFont() {
        return this.fontMode.getValue() == 6;
    }

    public CFontRenderer getFontRenderer() {
        if (this.isMinecraftFont()) {
            return null;
        }
        updateFontRenderer();
        return this.fontRenderer;
    }

    private void updateFontRenderer() {
        int mode = this.fontMode.getValue();
        if (this.lastFontMode == mode && (mode == 6 || this.fontRenderer != null)) {
            return;
        }
        if (mode == 6) {
            this.lastFontMode = mode;
            return;
        }

        try {
            if (!Display.isCreated()) {
                return;
            }
        } catch (Throwable ignored) {
            return;
        }

        try {
            CFontRenderer selectedFont;
            switch (mode) {
                case 0:
                    selectedFont = FontProcess.getFont("google-sans");
                    break;
                case 1:
                    selectedFont = getNunitoFontRenderer();
                    break;
                case 2:
                    selectedFont = FontProcess.getFont("tenacity");
                    break;
                case 3:
                    selectedFont = FontProcess.getFont("tenacity-bold");
                    break;
                case 4:
                    selectedFont = FontProcess.getFont("sf-pro");
                    break;
                case 5:
                    selectedFont = FontProcess.getFont("sans");
                    break;
                default:
                    selectedFont = FontProcess.getFont("google-sans");
                    break;
            }

            if (selectedFont == null) {
                selectedFont = FontProcess.getFont("sans");
                if (selectedFont == null) {
                    return;
                }
                this.fontRenderer = selectedFont;
                this.lastFontMode = -1;
                return;
            }

            this.fontRenderer = selectedFont;
            this.lastFontMode = mode;
        } catch (Throwable ignored) {
            this.lastFontMode = -1;
        }
    }

    private CFontRenderer getNunitoFontRenderer() {
        if (this.nunitoFontRenderer == null) {
            this.nunitoFontRenderer = new CFontRenderer("nunito", 18, Font.PLAIN, true, false);
        }
        return this.nunitoFontRenderer;
    }

    private String getModuleName(Module module) {
        String moduleName = module.getName();
        if (this.lowerCase.getValue()) {
            moduleName = moduleName.toLowerCase(Locale.ROOT);
        }
        return moduleName;
    }

    private String[] getModuleSuffix(Module module) {
        String[] raw = module.getSuffix();
        if (raw == null || raw.length == 0) {
            return new String[0];
        }
        if (!this.lowerCase.getValue()) {
            return raw;
        }
        String[] lower = new String[raw.length];
        for (int i = 0; i < raw.length; i++) {
            lower[i] = raw[i] == null ? "" : raw[i].toLowerCase(Locale.ROOT);
        }
        return lower;
    }

    private float getTextWidth(String text) {
        if (text == null || text.isEmpty()) {
            return 0.0F;
        }
        CFontRenderer fr = this.getFontRenderer();
        if (fr != null) {
            return fr.getStringWidth(text);
        }
        FontRenderer mcFont = mc != null ? mc.fontRendererObj : null;
        return mcFont != null ? mcFont.getStringWidth(text) : text.length() * 6.0F;
    }

    private float getTextHeight() {
        CFontRenderer fr = this.getFontRenderer();
        if (fr != null) {
            return Math.max(8.0F, fr.FONT_HEIGHT - 1.0F);
        }
        FontRenderer mcFont = mc != null ? mc.fontRendererObj : null;
        return mcFont != null ? mcFont.FONT_HEIGHT : 9.0F;
    }

    private float drawHudText(String text, float x, float y, int color, boolean useShadow) {
        if (text == null || text.isEmpty()) {
            return 0.0F;
        }
        CFontRenderer fr = this.getFontRenderer();
        if (fr != null) {
            if (useShadow) {
                fr.drawStringWithShadow(text, x, y, color);
            } else {
                fr.drawString(text, x, y, color);
            }
            return fr.getStringWidth(text);
        }
        FontRenderer mcFont = mc != null ? mc.fontRendererObj : null;
        if (mcFont != null) {
            mcFont.drawString(text, x, y, color, useShadow);
            return mcFont.getStringWidth(text);
        }
        return 0.0F;
    }

    private float getModuleWidth(Module module) {
        float width = getTextWidth(getModuleName(module));
        if (this.suffixes.getValue()) {
            for (String suffix : getModuleSuffix(module)) {
                if (suffix != null && !suffix.isEmpty()) {
                    width += getTextWidth(" " + suffix);
                }
            }
        }
        return width;
    }

    private float getColorCycle(long time, long offset) {
        float clampedSpeed = Math.min(Math.max(0.5F, this.colorSpeed.getValue()), 2.0F);
        long cycleMs = Math.max(250L, (long) (3000.0 / Math.pow(clampedSpeed, 2.0)));
        return 1.0F - (float) (Math.abs(time - offset * 300L) % cycleMs) / (float) cycleMs;
    }

    public int getColor(long time) {
        return this.getColor(time, 0L);
    }

    public int getColor(long time, long offset) {
        float hue;
        switch (this.colorMode.getValue()) {
            case 0: // Custom
                return 0xFF000000 | (this.custom1.getValue() & 0xFFFFFF);
            case 1: { // Gradient
                double cycle = this.getColorCycle(time, offset);
                float t = (float) (2.0 * Math.abs(cycle - Math.floor(cycle + 0.5)));
                int c1 = 0xFF000000 | (this.custom1.getValue() & 0xFFFFFF);
                int c2 = 0xFF000000 | (this.custom2.getValue() & 0xFFFFFF);
                return interpolateInt(t, c1, c2);
            }
            case 2: // Rainbow
                hue = this.getColorCycle(time, offset);
                break;
            case 3: // Chroma
                hue = this.getColorCycle(time / 3L, 0L);
                break;
            case 4: { // Astolfo
                float cycle = this.getColorCycle(time, offset);
                if (cycle % 1.0F < 0.5F) {
                    cycle = 1.0F - cycle % 1.0F;
                }
                hue = cycle;
                break;
            }
            default:
                return 0xFF000000 | (this.custom1.getValue() & 0xFFFFFF);
        }

        float sat = this.colorSaturation.getValue().floatValue() / 100.0F;
        float bri = this.colorBrightness.getValue().floatValue() / 100.0F;
        return Color.HSBtoRGB(hue, sat, bri);
    }

    private int interpolateInt(float amount, int color1, int color2) {
        amount = Math.min(1.0F, Math.max(0.0F, amount));
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;
        int a1 = (color1 >> 24) & 0xFF;

        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;
        int a2 = (color2 >> 24) & 0xFF;

        int r = (int) (r1 + (r2 - r1) * amount);
        int g = (int) (g1 + (g2 - g1) * amount);
        int b = (int) (b1 + (b2 - b1) * amount);
        int a = (int) (a1 + (a2 - a1) * amount);

        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (this.isEnabled() && event.getType() == EventType.POST && Myau.moduleManager != null) {
            this.activeModules = Myau.moduleManager.allModules().stream()
                    .filter(this::shouldShowInArraylist)
                    .sorted(Comparator.comparingDouble(this::getModuleWidth).reversed())
                    .collect(Collectors.toList());
        }
    }

    private boolean shouldShowInArraylist(Module module) {
        return module != null
                && module.isEnabled()
                && !module.isHidden()
                && !module.isHiddenFromGui()
                && !isHiddenByArraylistCategory(module);
    }

    private boolean isHiddenByArraylistCategory(Module module) {
        Class<?> moduleClass = module.getClass();
        return (this.hideRender.getValue() && RENDER_MODULES.contains(moduleClass))
                || (this.hidePlayer.getValue() && PLAYER_MODULES.contains(moduleClass))
                || (this.hideMisc.getValue() && MISC_MODULES.contains(moduleClass));
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isMinecraftFont()) {
            updateFontRenderer();
        }

        if (this.chatOutline.getValue() && mc.currentScreen instanceof GuiChat) {
            String text = ((IAccessorGuiChat) mc.currentScreen).getInputField().getText().trim();
            if (Myau.commandManager != null && Myau.commandManager.isTypingCommand(text)) {
                RenderUtil.enableRenderState();
                RenderUtil.drawOutlineRect(
                        2.0F,
                        (float) (mc.currentScreen.height - 14),
                        (float) (mc.currentScreen.width - 2),
                        (float) (mc.currentScreen.height - 2),
                        1.5F,
                        0,
                        this.getColor(System.currentTimeMillis())
                );
                RenderUtil.disableRenderState();
            }
        }

        if (!this.isEnabled() || mc.gameSettings.showDebugInfo) {
            return;
        }

        ScaledResolution sr = new ScaledResolution(mc);
        float uiScale = getUiScale(mc);
        long now = System.currentTimeMillis();

        this.renderArrayList(sr, uiScale, now);

        if (this.blinkTimer.getValue()) {
            this.renderBlinkTimer(sr, uiScale, now);
        }

        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderArrayList(ScaledResolution sr, float uiScale, long now) {
        if (this.activeModules.isEmpty()) {
            return;
        }

        boolean alignRight = this.posX.getValue() == 0;
        boolean alignTop = this.posY.getValue() == 0;
        float textHeight = this.getTextHeight();
        float entryHeight = (float) Math.ceil(textHeight + 3.0F);
        float padX = 4.5F;
        float barThickness = 1.5F;
        int sidebar = this.sidebarMode.getValue(); // 0=Right, 1=Left, 2=None
        boolean hasRightBar = sidebar == 0;
        boolean hasLeftBar = sidebar == 1;
        float leftInset = hasLeftBar ? barThickness : 0.0F;
        float rightInset = hasRightBar ? barThickness : 0.0F;
        int bgAlpha = Math.round(this.background.getValue() * 2.55F);
        int bgColor = rgba(12, 12, 18, bgAlpha);
        boolean useRounded = this.rounded.getValue();
        boolean useShadow = this.shadow.getValue();

        float scaledW = sr.getScaledWidth() / uiScale;
        float scaledH = sr.getScaledHeight() / uiScale;
        float edgeX = this.offsetX.getValue();
        float edgeY = this.offsetY.getValue();

        float anchorX = (float) Math.round(alignRight ? scaledW - edgeX : edgeX);
        float y = (float) Math.round(alignTop ? edgeY : scaledH - edgeY - entryHeight);

        GlStateManager.pushMatrix();
        GlStateManager.scale(uiScale, uiScale, 1.0F);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        int count = this.activeModules.size();
        boolean astolfo = myau.ui.impl.clickgui.minimal.MinimalTheme.isAstolfo();
        int astolfoBase = myau.ui.impl.clickgui.minimal.MinimalTheme.resolveTargetAccent();
        for (int i = 0; i < count; i++) {
            Module module = this.activeModules.get(i);
            String moduleName = this.getModuleName(module);
            String[] moduleSuffix = this.getModuleSuffix(module);
            float nameWidth = this.getTextWidth(moduleName);
            float suffixWidth = 0.0F;
            if (this.suffixes.getValue() && moduleSuffix.length > 0) {
                for (String suffix : moduleSuffix) {
                    if (suffix != null && !suffix.isEmpty()) {
                        suffixWidth += this.getTextWidth(" " + suffix);
                    }
                }
            }

            float contentWidth = nameWidth + suffixWidth;
            float boxWidth = (float) Math.ceil(contentWidth + padX * 2.0F + leftInset + rightInset);
            float boxX = alignRight ? anchorX - boxWidth : anchorX;
            int accent = astolfo
                    ? myau.ui.impl.clickgui.minimal.MinimalTheme.astolfoGradient(astolfoBase, now, i)
                    : this.getColor(now, i);

            if (astolfo) {
                float cardH = entryHeight;
                myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRectBorder(
                        boxX, y, boxWidth, cardH, 4.0F, 0.75F,
                        0xF0000000, myau.ui.impl.clickgui.minimal.MinimalTheme.withAlpha(accent, 0.55F)
                );
                if (hasRightBar) {
                    myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRect(
                            boxX + boxWidth - 1.8F, y + 2.0F, 1.4F, cardH - 4.0F, 0.7F, accent
                    );
                } else if (hasLeftBar) {
                    myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRect(
                            boxX + 0.4F, y + 2.0F, 1.4F, cardH - 4.0F, 0.7F, accent
                    );
                }
                GlStateManager.enableTexture2D();
                GlStateManager.enableAlpha();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
                float textX = boxX + leftInset + padX;
                float textY = y + (cardH - textHeight) / 2.0F + (this.isMinecraftFont() ? 0.5F : 0.0F);
                this.drawHudText(moduleName, textX, textY, accent, useShadow);
                if (this.suffixes.getValue() && moduleSuffix.length > 0) {
                    float sx = textX + nameWidth;
                    for (String suffix : moduleSuffix) {
                        if (suffix != null && !suffix.isEmpty()) {
                            sx += this.drawHudText(" " + suffix, sx, textY, 0xFFA0A0A5, useShadow);
                        }
                    }
                }
                y += alignTop ? (cardH + 1.5F) : -(cardH + 1.5F);
                continue;
            }

            GlStateManager.disableTexture2D();
            GlStateManager.disableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

            if (bgAlpha > 0) {
                if (useRounded) {
                    boolean isFirst = i == 0;
                    boolean isLast = i == count - 1;
                    boolean isTopEntry = alignTop ? isFirst : isLast;
                    boolean isBottomEntry = alignTop ? isLast : isFirst;
                    boolean rTL = isTopEntry && !hasLeftBar;
                    boolean rTR = isTopEntry && !hasRightBar;
                    boolean rBL = isBottomEntry && !hasLeftBar;
                    boolean rBR = isBottomEntry && !hasRightBar;
                    float rad = 2.5F;
                    if (!rTL && !rTR && !rBL && !rBR) {
                        RenderUtil.drawRect(boxX, y, boxX + boxWidth, y + entryHeight, bgColor);
                    } else {
                        drawFlushRoundedRect(boxX, y, boxWidth, entryHeight, rad, bgColor, rTL, rTR, rBL, rBR);
                    }
                } else {
                    RenderUtil.drawRect(boxX, y, boxX + boxWidth, y + entryHeight, bgColor);
                }
            }

            if (hasRightBar) {
                RenderUtil.drawRect(boxX + boxWidth - barThickness, y, boxX + boxWidth, y + entryHeight, accent);
            } else if (hasLeftBar) {
                RenderUtil.drawRect(boxX, y, boxX + barThickness, y + entryHeight, accent);
            }

            GlStateManager.enableTexture2D();
            GlStateManager.enableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

            float textX = boxX + leftInset + padX;
            float textY = y + (entryHeight - textHeight) / 2.0F + (this.isMinecraftFont() ? 0.5F : 0.0F);
            this.drawHudText(moduleName, textX, textY, accent, useShadow);

            if (this.suffixes.getValue() && moduleSuffix.length > 0) {
                float sx = textX + nameWidth;
                for (String suffix : moduleSuffix) {
                    if (suffix != null && !suffix.isEmpty()) {
                        sx += this.drawHudText(" " + suffix, sx, textY, 0xFFBBBBCC, useShadow);
                    }
                }
            }

            y += alignTop ? entryHeight : -entryHeight;
        }

        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private static void drawFlushRoundedRect(
            float x,
            float y,
            float width,
            float height,
            float radius,
            int color,
            boolean roundTL,
            boolean roundTR,
            boolean roundBL,
            boolean roundBR
    ) {
        if (width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
            return;
        }
        float r = Math.max(0.0F, Math.min(radius, Math.min(width, height) * 0.5F));
        if (r <= 0.01F || (!roundTL && !roundTR && !roundBL && !roundBR)) {
            RenderUtil.drawRect(x, y, x + width, y + height, color);
            return;
        }

        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        RenderUtil.setColor(color);

        final int segments = 10;
        // Emit perimeter CCW on screen (TL -> BL -> BR -> TR) to match RenderUtil.drawRect winding.
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(x + width * 0.5F, y + height * 0.5F);

        if (roundTL) {
            emitCornerArc(x + r, y + r, r, 270.0, 180.0, segments);
        } else {
            GL11.glVertex2f(x, y);
        }
        if (roundBL) {
            emitCornerArc(x + r, y + height - r, r, 180.0, 90.0, segments);
        } else {
            GL11.glVertex2f(x, y + height);
        }
        if (roundBR) {
            emitCornerArc(x + width - r, y + height - r, r, 90.0, 0.0, segments);
        } else {
            GL11.glVertex2f(x + width, y + height);
        }
        if (roundTR) {
            emitCornerArc(x + width - r, y + r, r, 360.0, 270.0, segments);
        } else {
            GL11.glVertex2f(x + width, y);
        }

        if (roundTL) {
            GL11.glVertex2f(x + r, y);
        } else {
            GL11.glVertex2f(x, y);
        }
        GL11.glEnd();
        GlStateManager.resetColor();
    }

    private static void emitCornerArc(float cx, float cy, float r, double startDeg, double endDeg, int segments) {
        for (int s = 0; s <= segments; s++) {
            double rad = Math.toRadians(startDeg + (endDeg - startDeg) * s / (double) segments);
            GL11.glVertex2d(cx + Math.cos(rad) * r, cy + Math.sin(rad) * r);
        }
    }

    private void renderBlinkTimer(ScaledResolution sr, float uiScale, long now) {
        if (Myau.blinkManager == null) {
            return;
        }
        BlinkModules blinkingModule = Myau.blinkManager.getBlinkingModule();
        if (blinkingModule == BlinkModules.NONE || blinkingModule == BlinkModules.AUTO_BLOCK) {
            return;
        }
        long movementPacketSize = Myau.blinkManager.countMovement();
        if (movementPacketSize <= 0L) {
            return;
        }

        String movementText = String.valueOf(movementPacketSize);
        float textW = this.getTextWidth(movementText);
        float centerX = (sr.getScaledWidth() / 2.0F) / uiScale;
        float posYCoord = (sr.getScaledHeight() * 0.6F) / uiScale;

        GlStateManager.pushMatrix();
        GlStateManager.scale(uiScale, uiScale, 1.0F);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        this.drawHudText(
                movementText,
                centerX - textW / 2.0F,
                posYCoord,
                (this.getColor(now, this.activeModules.size()) & 0xFFFFFF) | 0xBF000000,
                this.shadow.getValue()
        );
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
    }

    private int rgba(int r, int g, int b, int a) {
        return ((Math.max(0, Math.min(255, a)) & 0xFF) << 24)
                | ((r & 0xFF) << 16)
                | ((g & 0xFF) << 8)
                | (b & 0xFF);
    }

    @Override
    public boolean shouldKeepSprint() {
        return false;
    }
}
