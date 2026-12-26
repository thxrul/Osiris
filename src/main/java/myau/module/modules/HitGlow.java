package myau.module.modules;

import myau.event.EventTarget;
import myau.events.AttackEvent;
import myau.events.LoadWorldEvent;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 3D additive hit-glow burst using AstolfoVisuals' hit_effect.png and bloom.png textures.
 */
public class HitGlow extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final ResourceLocation HIT_EFFECT_TEX = new ResourceLocation("myau", "textures/effects/hit_effect.png");
    private static final ResourceLocation BLOOM_TEX = new ResourceLocation("myau", "textures/effects/bloom.png");

    public final FloatProperty size = new FloatProperty("Size", 1.3f, 0.4f, 3.0f);
    public final FloatProperty duration = new FloatProperty("Duration", 0.45f, 0.15f, 1.2f);
    public final BooleanProperty useThemeColor = new BooleanProperty("Theme Color", true);
    public final ColorProperty customColor = new ColorProperty("Color", 0xE87454, () -> !this.useThemeColor.getValue());

    private final List<Burst> bursts = new ArrayList<>();

    private static final class Burst {
        final double x, y, z;
        final long startMs;
        final float maxLifeMs;
        final float baseSize;
        final int color;

        Burst(double x, double y, double z, float maxLifeMs, float baseSize, int color) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.startMs = System.currentTimeMillis();
            this.maxLifeMs = maxLifeMs;
            this.baseSize = baseSize;
            this.color = color;
        }
    }

    public HitGlow() {
        super("HitGlow", false, false, "Displays a themed additive glow burst when hitting entities.");
    }

    @EventTarget
    public void onAttack(AttackEvent event) {
        if (!this.isEnabled() || !(event.getTarget() instanceof EntityLivingBase)) {
            return;
        }
        EntityLivingBase target = (EntityLivingBase) event.getTarget();
        int col = this.useThemeColor.getValue()
                ? MinimalTheme.astolfoGradient(MinimalTheme.resolveTargetAccent(), System.currentTimeMillis(), bursts.size())
                : (0xFF000000 | (this.customColor.getValue() & 0xFFFFFF));
        bursts.add(new Burst(
                target.posX,
                target.posY + target.height * 0.55,
                target.posZ,
                this.duration.getValue() * 1000f,
                this.size.getValue(),
                col
        ));
        if (bursts.size() > 24) {
            bursts.remove(0);
        }
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        bursts.clear();
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!this.isEnabled() || bursts.isEmpty() || mc == null || mc.getRenderManager() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        double rx = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
        double ry = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
        double rz = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();

        GlStateManager.pushMatrix();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.disableDepth();
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);

        Iterator<Burst> it = bursts.iterator();
        while (it.hasNext()) {
            Burst b = it.next();
            float t = (now - b.startMs) / b.maxLifeMs;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float ease = 1f - (1f - t) * (1f - t);
            float alpha = (1f - t) * 0.9f;
            float s = b.baseSize * (0.45f + ease * 0.85f);
            float cr = ((b.color >> 16) & 0xFF) / 255f;
            float cg = ((b.color >> 8) & 0xFF) / 255f;
            float cb = (b.color & 0xFF) / 255f;

            GlStateManager.pushMatrix();
            GlStateManager.translate(b.x - rx, b.y - ry, b.z - rz);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0f, 1f, 0f);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1f, 0f, 0f);

            mc.getTextureManager().bindTexture(BLOOM_TEX);
            drawQuad(s * 1.35f, cr, cg, cb, alpha * 0.55f);

            GlStateManager.rotate(ease * 75f, 0f, 0f, 1f);
            mc.getTextureManager().bindTexture(HIT_EFFECT_TEX);
            drawQuad(s, cr, cg, cb, alpha);
            GlStateManager.popMatrix();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private static void drawQuad(float size, float r, float g, float b, float a) {
        float h = size * 0.5f;
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex3f(-h, h, 0f);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex3f(-h, -h, 0f);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex3f(h, -h, 0f);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex3f(h, h, 0f);
        GL11.glEnd();
    }
}
