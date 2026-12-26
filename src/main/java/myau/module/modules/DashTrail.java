package myau.module.modules;

import myau.event.EventTarget;
import myau.events.LoadWorldEvent;
import myau.events.Render3DEvent;
import myau.events.TickEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Glowing movement dash trail ported from AstolfoVisuals using a lean trimmed set of dash textures.
 */
public class DashTrail extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final ResourceLocation DASH_BLOOM = new ResourceLocation("myau", "textures/effects/dashbloom.png");
    private static final ResourceLocation[] DASH_CUBICS = {
            new ResourceLocation("myau", "textures/effects/dashcubic1.png"),
            new ResourceLocation("myau", "textures/effects/dashcubic5.png"),
            new ResourceLocation("myau", "textures/effects/dashcubic10.png"),
            new ResourceLocation("myau", "textures/effects/dashcubic15.png")
    };

    public final FloatProperty duration = new FloatProperty("Duration", 0.55f, 0.2f, 1.5f);
    public final FloatProperty size = new FloatProperty("Size", 0.65f, 0.25f, 1.5f);
    public final BooleanProperty useThemeColor = new BooleanProperty("Theme Color", true);
    public final ColorProperty customColor = new ColorProperty("Color", 0xE87454, () -> !this.useThemeColor.getValue());

    private final List<TrailNode> nodes = new ArrayList<>();
    private int frameCounter;

    private static final class TrailNode {
        final double x, y, z;
        final long startMs;
        final int color;
        final int texIndex;

        TrailNode(double x, double y, double z, int color, int texIndex) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.startMs = System.currentTimeMillis();
            this.color = color;
            this.texIndex = texIndex;
        }
    }

    public DashTrail() {
        super("DashTrail", false, false, "Leaves a glowing themed trail of dash bloom particles behind you while moving.");
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        nodes.clear();
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || mc == null || mc.thePlayer == null) {
            return;
        }
        double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX;
        double dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
        double dy = mc.thePlayer.posY - mc.thePlayer.prevPosY;
        double speedSq = dx * dx + dy * dy + dz * dz;
        if (speedSq < 0.008) {
            return;
        }
        int col = this.useThemeColor.getValue()
                ? MinimalTheme.astolfoGradient(MinimalTheme.resolveTargetAccent(), System.currentTimeMillis(), frameCounter)
                : (0xFF000000 | (this.customColor.getValue() & 0xFFFFFF));
        nodes.add(new TrailNode(
                mc.thePlayer.posX,
                mc.thePlayer.posY + mc.thePlayer.height * 0.48,
                mc.thePlayer.posZ,
                col,
                frameCounter % DASH_CUBICS.length
        ));
        frameCounter++;
        if (nodes.size() > 80) {
            nodes.remove(0);
        }
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!this.isEnabled() || nodes.isEmpty() || mc == null || mc.getRenderManager() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        float maxLife = this.duration.getValue() * 1000f;
        double rx = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
        double ry = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
        double rz = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();

        GlStateManager.pushMatrix();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);

        Iterator<TrailNode> it = nodes.iterator();
        while (it.hasNext()) {
            TrailNode n = it.next();
            float t = (now - n.startMs) / maxLife;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float alpha = (1f - t) * 0.72f;
            float s = this.size.getValue() * (0.55f + (1f - t) * 0.55f);
            float cr = ((n.color >> 16) & 0xFF) / 255f;
            float cg = ((n.color >> 8) & 0xFF) / 255f;
            float cb = (n.color & 0xFF) / 255f;

            GlStateManager.pushMatrix();
            GlStateManager.translate(n.x - rx, n.y - ry, n.z - rz);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0f, 1f, 0f);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1f, 0f, 0f);

            mc.getTextureManager().bindTexture(DASH_BLOOM);
            drawQuad(s * 1.4f, cr, cg, cb, alpha * 0.45f);

            mc.getTextureManager().bindTexture(DASH_CUBICS[n.texIndex]);
            drawQuad(s * 0.85f, cr, cg, cb, alpha);
            GlStateManager.popMatrix();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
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
