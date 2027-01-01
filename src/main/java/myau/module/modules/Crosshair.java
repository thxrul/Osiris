package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Minimal dynamic crosshair ported from AstolfoVisuals' CrosshairManager.
 */
public class Crosshair extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final FloatProperty length = new FloatProperty("Length", 4.5f, 1.5f, 14.0f);
    public final FloatProperty gap = new FloatProperty("Gap", 2.5f, 0.0f, 10.0f);
    public final FloatProperty thickness = new FloatProperty("Thickness", 1.2f, 0.6f, 3.0f);
    public final BooleanProperty dot = new BooleanProperty("Dot", true);
    public final BooleanProperty dynamic = new BooleanProperty("Dynamic", true);
    public final BooleanProperty targetColor = new BooleanProperty("Target Color", true);

    private float animGap = 2.5f;
    private long lastNs = System.nanoTime();
    private boolean registered;

    public Crosshair() {
        super("Crosshair", false, false, "Replaces the vanilla crosshair with a minimal themed dynamic crosshair.");
    }

    @Override
    public void onEnabled() {
        if (!registered) {
            MinecraftForge.EVENT_BUS.register(this);
            registered = true;
        }
    }

    @Override
    public void onDisabled() {
        if (registered) {
            MinecraftForge.EVENT_BUS.unregister(this);
            registered = false;
        }
    }

    @SubscribeEvent
    public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (this.isEnabled() && event.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS) {
            event.setCanceled(true);
        }
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc == null || mc.thePlayer == null || mc.gameSettings.showDebugInfo || mc.currentScreen != null) {
            return;
        }
        ScaledResolution sr = new ScaledResolution(mc);
        float cx = sr.getScaledWidth() * 0.5f;
        float cy = sr.getScaledHeight() * 0.5f;

        long now = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0f, (now - lastNs) / 1_000_000_000f));
        lastNs = now;

        float targetGap = this.gap.getValue();
        if (this.dynamic.getValue()) {
            boolean moving = Math.abs(mc.thePlayer.motionX) + Math.abs(mc.thePlayer.motionZ) > 0.04;
            if (moving) targetGap += 2.2f;
            if (!mc.thePlayer.onGround) targetGap += 2.5f;
            if (mc.thePlayer.isSwingInProgress) targetGap += 1.8f;
        }
        animGap += (targetGap - animGap) * Math.min(1f, dt * 16f);

        boolean aimingEntity = this.targetColor.getValue()
                && mc.objectMouseOver != null
                && mc.objectMouseOver.entityHit instanceof EntityLivingBase;

        int style = this.getResolvedVisualStyle();
        int color = aimingEntity
                ? 0xFFFF3232
                : (style != 0
                    ? MinimalTheme.styleAccent(style, System.currentTimeMillis(), 0)
                    : 0xFFFFFFFF);

        float len = this.length.getValue();
        float th = this.thickness.getValue();
        float halfTh = th * 0.5f;
        float g = animGap;

        // Crisp dark shadow backdrop for readability on bright skies/snow.
        int shadow = 0xAA000000;
        MinimalRenderer.drawRoundedRect(cx - g - len - 0.5f, cy - halfTh - 0.5f, len + 1f, th + 1f, 0.8f, shadow);
        MinimalRenderer.drawRoundedRect(cx + g - 0.5f, cy - halfTh - 0.5f, len + 1f, th + 1f, 0.8f, shadow);
        MinimalRenderer.drawRoundedRect(cx - halfTh - 0.5f, cy - g - len - 0.5f, th + 1f, len + 1f, 0.8f, shadow);
        MinimalRenderer.drawRoundedRect(cx - halfTh - 0.5f, cy + g - 0.5f, th + 1f, len + 1f, 0.8f, shadow);

        MinimalRenderer.drawRoundedRect(cx - g - len, cy - halfTh, len, th, 0.5f, color);
        MinimalRenderer.drawRoundedRect(cx + g, cy - halfTh, len, th, 0.5f, color);
        MinimalRenderer.drawRoundedRect(cx - halfTh, cy - g - len, th, len, 0.5f, color);
        MinimalRenderer.drawRoundedRect(cx - halfTh, cy + g, th, len, 0.5f, color);

        if (this.dot.getValue()) {
            MinimalRenderer.drawCircle(cx, cy, Math.max(0.9f, halfTh + 0.5f), shadow);
            MinimalRenderer.drawCircle(cx, cy, Math.max(0.6f, halfTh), color);
        }
    }
}
