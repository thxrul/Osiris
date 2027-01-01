package myau.module.modules;

import myau.Myau;
import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.font.CFontRenderer;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.util.AnimationUtil;
import myau.util.OptifineUtil;
import myau.util.RenderUtil;
import myau.util.shader.BlurUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

import java.awt.Color;

public class Hotbar extends Module {
    protected static final Minecraft mc = Minecraft.getMinecraft();

    public final BooleanProperty xpBar = new BooleanProperty("XP Bar", true);
    public final ModeProperty xpMode = new ModeProperty("XP Mode", 0, new String[]{"Gradient", "HUD Theme", "Custom", "Rainbow"});
    public final BooleanProperty xpGlassEffect = new BooleanProperty("XP Glass", true);
    public final BooleanProperty xpShowLevel = new BooleanProperty("XP Level", true);
    public final ModeProperty xpTextFormat = new ModeProperty("XP Text Format", 0, new String[]{"Level Only", "Lvl X", "Level X", "Level + %", "Percentage"});
    public final ColorProperty xpColor1 = new ColorProperty("XP Color 1", 0x00F2FE);
    public final ColorProperty xpColor2 = new ColorProperty("XP Color 2", 0x4FACFE);
    public final FloatProperty xpHeight = new FloatProperty("XP Height", 3.0F, 1.0F, 10.0F);
    public final FloatProperty xpRadius = new FloatProperty("XP Radius", 1.5F, 0.5F, 5.0F);
    public final IntProperty xpYOffset = new IntProperty("XP Y Offset", 0, -50, 50);
    public final IntProperty healthYOffset = new IntProperty("Health Y Offset", 10, -100, 100);

    private AnimationUtil animationUtil;
    private int lastSlot = -1;

    private float animatedXPProgress = 0.0f;
    private long lastXPRenderTime = System.currentTimeMillis();

    public Hotbar() {
        super("Hotbar", true, false, "Custom Hotbar rendering with custom XP bar");
    }

    @Override
    public void onEnabled() {
        animationUtil = new AnimationUtil(AnimationUtil.Easing.EASE_OUT_QUINT, 300);
        lastSlot = -1;
        animatedXPProgress = 0.0f;
        lastXPRenderTime = System.currentTimeMillis();
        super.onEnabled();
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc.gameSettings.showDebugInfo || mc.thePlayer == null || mc.playerController.isSpectator()) return;

        ScaledResolution sr = new ScaledResolution(mc);
        int middleX = sr.getScaledWidth() / 2;
        int bottomY = sr.getScaledHeight();
        float uiScale = HUD.getUiScale();

        int style = this.getResolvedVisualStyle();
        boolean astolfo = style != 0;
        float slotSize = astolfo ? 22.0f : 20.0f;
        float slotGap = astolfo ? 3.0f : 0.0f;
        float width = astolfo ? (slotSize * 9.0f + slotGap * 8.0f) : 182.0f;
        float height = astolfo ? slotSize : 22.0f;
        float startX = -width / 2.0f;
        float startY = -height - (astolfo ? 4.0f : 2.0f);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) middleX, (float) bottomY, 0.0F);
        GlStateManager.scale(uiScale, uiScale, 1.0F);

        // 1. Render Custom XP Bar if enabled
        if (xpBar.getValue()) {
            renderXPBar(startX, startY);
        }

        int currentItem = mc.thePlayer.inventory.currentItem;
        float targetOffset = astolfo ? (currentItem * (slotSize + slotGap)) : (currentItem * 20.0f + 1.0f);

        if (animationUtil == null || lastSlot == -1) {
            animationUtil = new AnimationUtil(AnimationUtil.Easing.EASE_OUT_QUINT, 250);
            animationUtil.run(targetOffset);
            lastSlot = currentItem;
        }

        if (lastSlot != currentItem) {
            animationUtil.run(targetOffset);
            lastSlot = currentItem;
        }

        float highlightX = startX + (float) animationUtil.getValue();

        if (astolfo) {
            int accent = myau.ui.impl.clickgui.minimal.MinimalTheme.astolfoGradient(
                    myau.ui.impl.clickgui.minimal.MinimalTheme.resolveTargetAccent(), System.currentTimeMillis(), 0);
            for (int i = 0; i < 9; i++) {
                float sx = startX + i * (slotSize + slotGap);
                myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRectBorder(
                        sx, startY, slotSize, slotSize, 5.5F, 0.85F, 0xDC0A0A0C, 0x22FFFFFF
                );
            }
            myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRectBorder(
                    highlightX, startY, slotSize, slotSize, 5.5F, 1.1F,
                    myau.ui.impl.clickgui.minimal.MinimalTheme.withAlpha(accent, 0.20F),
                    myau.ui.impl.clickgui.minimal.MinimalTheme.withAlpha(accent, 0.85F)
            );
        } else {
            // 2. Draw Glassmorphic Background for Hotbar (OptiFine-safe blur + pure GL11)
            if (!OptifineUtil.shouldBypassBlur() && RenderFixes.shouldUseShaders()) {
                drawSafeBlurMask(startX, startY, width, height, 8.0F);
            }

            drawRoundedRectGL(startX, startY, width, height, 8.0F, 0x640F0F0F);

            // Draw Selection Highlight
            drawRoundedRectGL(highlightX, startY + 1.0f, 20.0f, 20.0f, 6.0F, 0x3CFFFFFF);
        }

        // Draw Items using clean vanilla GUI rendering
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
        RenderUtil.resetColor();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        for (int i = 0; i < 9; ++i) {
            int itemX = (int) (astolfo ? (startX + i * (slotSize + slotGap) + 3.0f) : (startX + i * 20.0f + 3.0f));
            int itemY = (int) (startY + 3.0f);

            ItemStack stack = mc.thePlayer.inventory.mainInventory[i];
            if (stack != null) {
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, itemX, itemY);
                mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, itemX, itemY);
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private void renderXPBar(float hotbarStartX, float hotbarStartY) {
        long currentTime = System.currentTimeMillis();
        float deltaTime = Math.min(0.1f, Math.max(0.001f, (currentTime - lastXPRenderTime) / 1000.0f));
        lastXPRenderTime = currentTime;

        float targetProgress = Math.max(0.0f, Math.min(1.0f, mc.thePlayer.experience));
        animatedXPProgress = AnimationUtil.animateSmooth(targetProgress, animatedXPProgress, 10.0f, deltaTime);

        float width = 182.0f;
        float height = xpHeight.getValue();
        float startX = hotbarStartX;
        float startY = hotbarStartY - height - 3.0f + xpYOffset.getValue();
        float radius = xpRadius.getValue();

        // 1. Draw Glassmorphic Background Blur (OptiFine-safe)
        if (xpGlassEffect.getValue() && !OptifineUtil.shouldBypassBlur() && RenderFixes.shouldUseShaders()) {
            drawSafeBlurMask(startX, startY, width, height, radius);
        }

        // 2. Draw Translucent Glass Background Frame (pure GL11 fill + outline)
        drawRoundedRectGL(startX, startY, width, height, radius, 0x46191919);
        RenderUtil.drawRoundedRectOutline(startX, startY, width, height, radius, 0.5f,
                0x28FFFFFF, true, true, true, true);
        GlStateManager.enableAlpha();
        RenderUtil.resetColor();

        // 3. Draw Animated Gradient Progress Bar Fill (pure GL11)
        if (animatedXPProgress > 0.005f) {
            float fillWidth = Math.max(radius * 2.0f, width * animatedXPProgress);
            fillWidth = Math.min(width, fillWidth);

            Color c1;
            Color c2;

            switch (xpMode.getValue()) {
                case 1: { // HUD Theme
                    HUD hud = Myau.moduleManager != null ? (HUD) Myau.moduleManager.modules.get(HUD.class) : null;
                    if (hud != null) {
                        c1 = new Color(hud.getColor(currentTime), true);
                        c2 = new Color(hud.getColor(currentTime + 500), true);
                    } else {
                        c1 = new Color(0x00F2FE);
                        c2 = new Color(0x4FACFE);
                    }
                    break;
                }
                case 3: { // Rainbow
                    float hue1 = ((currentTime % 4000) / 4000.0f);
                    float hue2 = (((currentTime + 800) % 4000) / 4000.0f);
                    c1 = Color.getHSBColor(hue1, 0.75f, 0.95f);
                    c2 = Color.getHSBColor(hue2, 0.75f, 0.95f);
                    break;
                }
                case 0: // Gradient
                case 2: // Custom
                default: {
                    c1 = new Color(xpColor1.getValue() & 0xFFFFFF);
                    c2 = new Color(xpColor2.getValue() & 0xFFFFFF);
                    break;
                }
            }

            drawRoundedGradientHorizontalGL(startX, startY, fillWidth, height, radius, c1.getRGB(), c2.getRGB());
        }

        // 4. Draw XP Level Text Display (using configured HUD font renderer)
        if (xpShowLevel.getValue()) {
            int level = mc.thePlayer.experienceLevel;
            int percent = (int) (mc.thePlayer.experience * 100.0f);
            String levelText;

            switch (xpTextFormat.getValue()) {
                case 1:
                    levelText = "Lvl " + level;
                    break;
                case 2:
                    levelText = "Level " + level;
                    break;
                case 3:
                    levelText = "Lvl " + level + " (" + percent + "%)";
                    break;
                case 4:
                    levelText = percent + "%";
                    break;
                case 0:
                default:
                    levelText = String.valueOf(level);
                    break;
            }

            HUD hud = Myau.moduleManager != null ? (HUD) Myau.moduleManager.modules.get(HUD.class) : null;
            int textColor = hud != null ? hud.getColor(System.currentTimeMillis()) : 0xFF80FF20;
            CFontRenderer fr = (hud != null && !hud.isMinecraftFont()) ? hud.getFontRenderer() : null;

            GlStateManager.enableTexture2D();
            GlStateManager.enableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
            if (fr != null) {
                float textWidth = fr.getStringWidth(levelText);
                float textX = startX + (width - textWidth) / 2.0f;
                float textY = startY - 10.0f;
                fr.drawStringWithShadow(levelText, textX, textY, textColor);
            } else {
                int textWidth = mc.fontRendererObj.getStringWidth(levelText);
                float textX = startX + (width - textWidth) / 2.0f;
                float textY = startY - 9.0f;
                mc.fontRendererObj.drawStringWithShadow(levelText, textX, textY, textColor);
            }
            RenderUtil.resetColor();
        }
    }

    private static void drawSafeBlurMask(float x, float y, float width, float height, float radius) {
        try {
            BlurUtils.prepareBlur();
            drawRoundedRectGL(x, y, width, height, radius, 0xFFFFFFFF);
            BlurUtils.blurEnd(2, 4.0F);
        } catch (Throwable t) {
            try {
                if (mc != null && mc.getFramebuffer() != null) {
                    mc.getFramebuffer().bindFramebuffer(false);
                }
            } catch (Throwable ignored) {
            }
        } finally {
            GlStateManager.enableTexture2D();
            GlStateManager.enableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
            RenderUtil.resetColor();
        }
    }

    private static void drawRoundedRectGL(float x, float y, float width, float height, float radius, int color) {
        if (width <= 0.0F || height <= 0.0F || (color >>> 24) == 0) {
            return;
        }
        float r = Math.max(0.0F, Math.min(radius, Math.min(width, height) * 0.5F));
        float a = (float) (color >> 24 & 0xFF) / 255.0F;
        float red = (float) (color >> 16 & 0xFF) / 255.0F;
        float g = (float) (color >> 8 & 0xFF) / 255.0F;
        float b = (float) (color & 0xFF) / 255.0F;

        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.color(red, g, b, a);

        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        emitRoundedPerimeter(x, y, width, height, r, color, color, true);
        GL11.glEnd();

        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.resetColor();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void drawRoundedGradientHorizontalGL(float x, float y, float width, float height, float radius, int leftColor, int rightColor) {
        if (width <= 0.0F || height <= 0.0F) {
            return;
        }
        float r = Math.max(0.0F, Math.min(radius, Math.min(width, height) * 0.5F));
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        emitRoundedPerimeter(x, y, width, height, r, leftColor, rightColor, true);
        GL11.glEnd();

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.resetColor();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void emitRoundedPerimeter(float x, float y, float w, float h, float r, int leftColor, int rightColor, boolean includeCenter) {
        float x2 = x + w;
        float y2 = y + h;
        if (includeCenter) {
            applyInterpolatedColor(0.5F, leftColor, rightColor);
            GL11.glVertex2f(x + w * 0.5F, y + h * 0.5F);
        }
        int segments = Math.max(6, Math.min(16, (int) Math.ceil(r * 2.0F)));
        // Top-left (180 -> 270)
        emitArc(x + r, y + r, r, 180.0, 270.0, segments, x, w, leftColor, rightColor);
        // Top-right (270 -> 360)
        emitArc(x2 - r, y + r, r, 270.0, 360.0, segments, x, w, leftColor, rightColor);
        // Bottom-right (0 -> 90)
        emitArc(x2 - r, y2 - r, r, 0.0, 90.0, segments, x, w, leftColor, rightColor);
        // Bottom-left (90 -> 180)
        emitArc(x + r, y2 - r, r, 90.0, 180.0, segments, x, w, leftColor, rightColor);
        // Close fan back to start vertex
        float startX = x;
        float startY = y + r;
        applyInterpolatedColor(w > 0.0F ? (startX - x) / w : 0.0F, leftColor, rightColor);
        GL11.glVertex2f(startX, startY);
    }

    private static void emitArc(float cx, float cy, float r, double startDeg, double endDeg, int segments,
                                float rectX, float rectW, int leftColor, int rightColor) {
        for (int i = 0; i <= segments; i++) {
            double rad = Math.toRadians(startDeg + (endDeg - startDeg) * i / segments);
            float vx = cx + (float) (Math.cos(rad) * r);
            float vy = cy + (float) (Math.sin(rad) * r);
            float t = rectW > 0.0F ? (vx - rectX) / rectW : 0.0F;
            applyInterpolatedColor(t, leftColor, rightColor);
            GL11.glVertex2f(vx, vy);
        }
    }

    private static void applyInterpolatedColor(float t, int leftColor, int rightColor) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        float a1 = (leftColor >> 24 & 0xFF) / 255.0F;
        float r1 = (leftColor >> 16 & 0xFF) / 255.0F;
        float g1 = (leftColor >> 8 & 0xFF) / 255.0F;
        float b1 = (leftColor & 0xFF) / 255.0F;

        float a2 = (rightColor >> 24 & 0xFF) / 255.0F;
        float r2 = (rightColor >> 16 & 0xFF) / 255.0F;
        float g2 = (rightColor >> 8 & 0xFF) / 255.0F;
        float b2 = (rightColor & 0xFF) / 255.0F;

        GL11.glColor4f(
                r1 + (r2 - r1) * k,
                g1 + (g2 - g1) * k,
                b1 + (b2 - b1) * k,
                a1 + (a2 - a1) * k
        );
    }
}
