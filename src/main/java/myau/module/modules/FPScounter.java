/*
 * Decompiled with CFR 0.152.
 *
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.ScaledResolution
 *  net.minecraft.client.renderer.GlStateManager
 */
package myau.module.modules;

import java.awt.Color;
import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.util.render.BlurShadowRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;

public class FPScounter
        extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    public final BooleanProperty enabled = new BooleanProperty("Enabled", true);
    public final ModeProperty posX = new ModeProperty("Position X", 1, new String[]{"Left", "Center", "Right"});
    public final ModeProperty posY = new ModeProperty("Position Y", 1, new String[]{"Top", "Center", "Bottom"});
    public final IntProperty offsetX = new IntProperty("X Offset", 0, -200, 200);
    public final IntProperty offsetY = new IntProperty("Y Offset", 0, -200, 200);
    public final FloatProperty scale = new FloatProperty("Scale", 1.0f, 0.6f, 2.0f);
    public final IntProperty blurStrength = new IntProperty("Blur Strength", 6, 1, 10);
    public final IntProperty cornerRadius = new IntProperty("Corner Radius", 8, 5, 20);
    public final IntProperty backgroundAlpha = new IntProperty("Background Alpha", 160, 0, 255);
    public final ColorProperty textColor = new ColorProperty("Text Color", Color.WHITE.getRGB());

    public FPScounter() {
        super("FPSCounter", false, false);
    }

    @EventTarget
    public void onRender2DEvent(Render2DEvent event) {
        if (!((Boolean)this.enabled.getValue()).booleanValue() || !this.isEnabled()) {
            return;
        }
        renderAtLayout(false);
    }

    public void renderAtLayout(boolean previewMode) {
        ScaledResolution sr = new ScaledResolution(mc);
        myau.ui.hud.HudLayoutManager.ElementState state = myau.ui.hud.HudLayoutManager.peek(this.getName());
        float baseX = 0.0f;
        float baseY = 0.0f;
        switch ((int) this.posX.getValue()) {
            case 0: {
                baseX = 10.0f;
                break;
            }
            case 1: {
                baseX = (float) sr.getScaledWidth() / 2.0f;
                break;
            }
            case 2: {
                baseX = sr.getScaledWidth() - 10;
            }
        }
        switch ((int) this.posY.getValue()) {
            case 0: {
                baseY = 10.0f;
                break;
            }
            case 1: {
                baseY = (float) sr.getScaledHeight() / 2.0f;
                break;
            }
            case 2: {
                baseY = sr.getScaledHeight() - 10;
            }
        }
        baseX += (int) this.offsetX.getValue();
        baseY += (int) this.offsetY.getValue();

        int fps = Minecraft.getDebugFPS();
        String text = "FPS " + fps;
        int textWidth = mc.fontRendererObj.getStringWidth(text);
        int textHeight = mc.fontRendererObj.FONT_HEIGHT;
        float w = textWidth + 12;
        float h = textHeight + 6;
        float elemScale = state != null ? state.scale : 1.0f;
        float scaleFactor = ((Float)this.scale.getValue()).floatValue() * HUD.getUiScale() * elemScale;
        if (state != null) {
            baseX = state.x + (w * scaleFactor) * 0.5f;
            baseY = state.y + (h * scaleFactor) * 0.5f;
        } else {
            state = myau.ui.hud.HudLayoutManager.get(this.getName(), baseX - (w * scaleFactor) * 0.5f, baseY - (h * scaleFactor) * 0.5f);
        }
        state.recordBounds(baseX - (w * scaleFactor) * 0.5f, baseY - (h * scaleFactor) * 0.5f, w * scaleFactor, h * scaleFactor);

        float radius = ((Integer)this.cornerRadius.getValue()).intValue();
        GlStateManager.pushMatrix();
        GlStateManager.scale(scaleFactor, scaleFactor, 1.0f);
        float drawX = baseX / scaleFactor;
        float drawY = baseY / scaleFactor;

        float rectX = drawX - w / 2.0f;
        float rectY = drawY - h / 2.0f;

        int alpha = (Integer)this.backgroundAlpha.getValue();
        int blur = (Integer)this.blurStrength.getValue();

        int style = this.getResolvedVisualStyle();
        if (style != 0) {
            myau.ui.impl.clickgui.minimal.MinimalTheme.markFontsReady();
            myau.util.font.impl.FontRenderer bf = myau.ui.impl.clickgui.minimal.MinimalTheme.bodyFont();
            int accent = myau.ui.impl.clickgui.minimal.MinimalTheme.styleAccent(style, System.currentTimeMillis(), 0);
            float aw = myau.ui.impl.clickgui.minimal.MinimalTheme.textWidth(bf, text) + 14f;
            float ah = myau.ui.impl.clickgui.minimal.MinimalTheme.textHeight(bf) + 8f;
            float ax = drawX - aw * 0.5f;
            float ay = drawY - ah * 0.5f;
            int bg = myau.ui.impl.clickgui.minimal.MinimalTheme.styleCardBg(style, style == 2);
            int border = myau.ui.impl.clickgui.minimal.MinimalTheme.styleBorder(style, accent, style == 2 || style == 1);
            float rad = myau.ui.impl.clickgui.minimal.MinimalTheme.styleRadius(style);
            myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRectBorder(ax, ay, aw, ah, rad, 0.85f, bg, border);
            String prefix = "FPS ";
            float pw = myau.ui.impl.clickgui.minimal.MinimalTheme.textWidth(bf, prefix);
            float tx = ax + 7f;
            float ty = ay + (ah - myau.ui.impl.clickgui.minimal.MinimalTheme.textHeight(bf)) * 0.5f + 0.5f;
            myau.ui.impl.clickgui.minimal.MinimalTheme.drawText(bf, prefix, tx, ty, accent);
            myau.ui.impl.clickgui.minimal.MinimalTheme.drawText(bf, String.valueOf(fps), tx + pw, ty,
                    myau.ui.impl.clickgui.minimal.MinimalTheme.styleTextPrimary(style));
        } else {
            if (blur > 0) {
                myau.util.shader.ShadowShader.drawShadow(rectX, rectY, w, h, radius, blur * 2.0f, ((Math.min(255, alpha)) << 24) | 0x000000);
            }

            myau.util.RoundedUtils.drawRoundedRect(rectX, rectY, w, h, radius, ((Math.min(255, alpha)) << 24) | 0x000000);

            int color = (Integer)this.textColor.getValue();
            mc.fontRendererObj.drawString(text, (int)(drawX - (float)textWidth / 2.0f), (int)(drawY - (float)textHeight / 2.0f), color);
        }
        GlStateManager.popMatrix();
    }
}

