package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.LoadWorldEvent;
import myau.events.Render3DEvent;
import myau.events.TickEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class DamageTags extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final long PARTICLE_LIFETIME_MS = 1000L;
    private static final long FADE_DURATION_MS = 300L;
    private static final double RISE_HEIGHT = 0.65;

    private final Map<Integer, Float> healthMap = new HashMap<>();
    private final List<DamageParticle> particles = new ArrayList<>();
    private final Random random = new Random();

    public final BooleanProperty players = new BooleanProperty("Players", true);
    public final BooleanProperty mobs = new BooleanProperty("Mobs", true);

    public DamageTags() {
        super("DamageTags", false, false, "Displays floating damage numbers above hit players and mobs.");
    }

    public static boolean shouldTrack(boolean isPlayer, boolean playersEnabled, boolean mobsEnabled) {
        return isPlayer ? playersEnabled : mobsEnabled;
    }

    public static String formatDamageDelta(float delta) {
        float abs = Math.abs(delta);
        if (abs < 0.05F) {
            return "0";
        }
        String sign = delta > 0.0F ? "+" : "-";
        if (Math.abs(abs - Math.round(abs)) < 0.05F) {
            return sign + Math.round(abs);
        }
        return sign + String.format(Locale.ROOT, "%.1f", abs);
    }

    @Override
    public void onDisabled() {
        this.healthMap.clear();
        this.particles.clear();
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        this.healthMap.clear();
        this.particles.clear();
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || event.getType() != EventType.POST) {
            return;
        }
        if (mc.theWorld == null || mc.thePlayer == null) {
            this.healthMap.clear();
            this.particles.clear();
            return;
        }

        long now = System.currentTimeMillis();
        Set<Integer> seenIds = new HashSet<>();

        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase) || entity == mc.thePlayer || entity.isDead) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            boolean isPlayer = living instanceof EntityPlayer;
            if (!shouldTrack(isPlayer, this.players.getValue(), this.mobs.getValue())) {
                continue;
            }
            int id = living.getEntityId();
            seenIds.add(id);

            float currentHealth = Math.max(0.0F, living.getHealth() + living.getAbsorptionAmount());
            Float previous = this.healthMap.put(id, currentHealth);
            if (previous != null) {
                float delta = currentHealth - previous;
                if (Math.abs(delta) >= 0.05F) {
                    int colorRgb;
                    if (delta > 0.0F) {
                        colorRgb = 0x55FF55;
                    } else if (delta <= -4.0F) {
                        colorRgb = 0xFF3333;
                    } else {
                        colorRgb = 0xFF5555;
                    }
                    double offsetX = (this.random.nextDouble() - 0.5) * 0.4;
                    double offsetZ = (this.random.nextDouble() - 0.5) * 0.4;
                    this.particles.add(new DamageParticle(
                            living.posX + offsetX,
                            living.posY + living.height + 0.25,
                            living.posZ + offsetZ,
                            formatDamageDelta(delta),
                            colorRgb,
                            now
                    ));
                }
            }
        }

        this.healthMap.keySet().retainAll(seenIds);
        this.particles.removeIf(particle -> now - particle.createdAt >= PARTICLE_LIFETIME_MS);
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!this.isEnabled() || this.particles.isEmpty()
                || mc.theWorld == null || mc.thePlayer == null || mc.getRenderViewEntity() == null) {
            return;
        }

        long now = System.currentTimeMillis();
        double renderPosX = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
        double renderPosY = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
        double renderPosZ = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
        float flip = mc.gameSettings.thirdPersonView == 2 ? -1.0F : 1.0F;

        Iterator<DamageParticle> iterator = this.particles.iterator();
        while (iterator.hasNext()) {
            DamageParticle particle = iterator.next();
            long age = now - particle.createdAt;
            if (age >= PARTICLE_LIFETIME_MS) {
                iterator.remove();
                continue;
            }
            float progress = Math.max(0.0F, Math.min(1.0F, age / (float) PARTICLE_LIFETIME_MS));
            double yOffset = RISE_HEIGHT * (1.0 - Math.pow(1.0 - progress, 2.0));
            long remaining = PARTICLE_LIFETIME_MS - age;
            float alpha = remaining < FADE_DURATION_MS ? Math.max(0.0F, remaining / (float) FADE_DURATION_MS) : 1.0F;
            int alphaByte = Math.round(alpha * 255.0F);
            if (alphaByte <= 4) {
                continue;
            }
            int colorWithAlpha = (alphaByte << 24) | (particle.colorRgb & 0xFFFFFF);

            GlStateManager.pushMatrix();
            try {
                GlStateManager.translate(
                        particle.x - renderPosX,
                        particle.y + yOffset - renderPosY,
                        particle.z - renderPosZ
                );
                GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(mc.getRenderManager().playerViewX * flip, 1.0F, 0.0F, 0.0F);
                double distance = mc.getRenderViewEntity().getDistance(particle.x, particle.y + yOffset, particle.z);
                float scale = (float) Math.max(0.025, Math.min(0.055, 0.022 + distance * 0.0012));
                GlStateManager.scale(-scale, -scale, scale);

                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                GlStateManager.depthMask(false);
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
                GlStateManager.enableTexture2D();

                float textX = -mc.fontRendererObj.getStringWidth(particle.text) / 2.0F;
                mc.fontRendererObj.drawStringWithShadow(particle.text, textX, 0.0F, colorWithAlpha);
            } finally {
                GlStateManager.depthMask(true);
                GlStateManager.enableDepth();
                GlStateManager.disableBlend();
                GlStateManager.resetColor();
                GlStateManager.popMatrix();
            }
        }
    }

    private static final class DamageParticle {
        final double x;
        final double y;
        final double z;
        final String text;
        final int colorRgb;
        final long createdAt;

        DamageParticle(double x, double y, double z, String text, int colorRgb, long createdAt) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.text = text;
            this.colorRgb = colorRgb;
            this.createdAt = createdAt;
        }
    }
}
