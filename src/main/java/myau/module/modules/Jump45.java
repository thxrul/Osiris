package myau.module.modules;

import myau.Myau;
import myau.event.EventTarget;
import myau.events.JumpEvent;
import myau.events.Render2DEvent;
import myau.font.CFontRenderer;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.TextProperty;
import myau.util.MoveUtil;
import myau.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

public class Jump45 extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final BooleanProperty indicator = new BooleanProperty("Indicator", true);
    public final TextProperty indicatorText = new TextProperty("Indicator Text", "[jump45]", this.indicator::getValue);
    public final IntProperty yOffset = new IntProperty("Y Offset", 42, 20, 120, this.indicator::getValue);
    public final ModeProperty colorMode = new ModeProperty("Color Mode", 0, new String[]{"HUD", "Custom"}, this.indicator::getValue);
    public final ColorProperty customColor = new ColorProperty("Color", 0xE87454, () -> this.indicator.getValue() && this.colorMode.getValue() == 1);
    public final BooleanProperty shadow = new BooleanProperty("Text Shadow", true, this.indicator::getValue);

    public Jump45() {
        super("Jump45", false, false, "Angles jumps at 45 degrees for optimized movement.");
    }

    @EventTarget
    public void onJump(JumpEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null) {
            return;
        }
        if (MoveUtil.isForwardPressed()) {
            mc.thePlayer.rotationYaw += 45.0f;
        }
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || !this.indicator.getValue() || mc.gameSettings.showDebugInfo || mc.thePlayer == null) {
            return;
        }

        HUD hud = null;
        if (Myau.moduleManager != null) {
            Module module = Myau.moduleManager.modules.get(HUD.class);
            if (module instanceof HUD) {
                hud = (HUD) module;
            }
        }

        CFontRenderer cFont = (hud == null || hud.isMinecraftFont()) ? null : hud.getFontRenderer();
        if (cFont == null && mc.fontRendererObj == null) {
            return;
        }

        String rawText = this.indicatorText.getValue();
        String text = (rawText == null || rawText.trim().isEmpty()) ? "[jump45]" : rawText;

        int color;
        if (this.colorMode.getValue() == 1) {
            color = 0xFF000000 | (this.customColor.getValue() & 0xFFFFFF);
        } else if (hud != null) {
            color = hud.getColor(System.currentTimeMillis());
        } else {
            color = 0xFFE87454;
        }

        ScaledResolution sr = new ScaledResolution(mc);
        float uiScale = HUD.getUiScale();
        float textWidth = cFont != null ? cFont.getStringWidth(text) : mc.fontRendererObj.getStringWidth(text);
        float textHeight = cFont != null ? Math.max(8.0F, cFont.FONT_HEIGHT - 1.0F) : mc.fontRendererObj.FONT_HEIGHT;
        float padX = 5.0F;
        float padY = 2.5F;
        float boxWidth = textWidth + padX * 2.0F;
        float boxHeight = textHeight + padY * 2.0F;
        float textX = -textWidth / 2.0F;
        float textY = -textHeight / 2.0F + (cFont == null ? 0.5F : 0.0F);

        GlStateManager.pushMatrix();
        GlStateManager.translate(sr.getScaledWidth() / 2.0F, sr.getScaledHeight() - this.yOffset.getValue() * uiScale, 0.0F);
        GlStateManager.scale(uiScale, uiScale, 1.0F);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        RenderUtil.drawRoundedRect(-boxWidth / 2.0F, -boxHeight / 2.0F, boxWidth, boxHeight, 3.0F, 0x78101018);

        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        boolean useShadow = this.shadow.getValue();
        if (cFont != null) {
            if (useShadow) {
                cFont.drawStringWithShadow(text, textX, textY, color);
            } else {
                cFont.drawString(text, textX, textY, color);
            }
        } else {
            mc.fontRendererObj.drawString(text, textX, textY, color, useShadow);
        }

        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }
}
