package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.ModeProperty;
import myau.util.RenderUtil;
import myau.util.RotationUtil;
import myau.util.TeamUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.awt.Color;
import java.util.List;
import java.util.stream.Collectors;

public class Indicators extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final FloatProperty scale = new FloatProperty("Scale", 1.0F, 0.5F, 1.5F);
    public final FloatProperty offset = new FloatProperty("Offset", 50.0F, 0.0F, 255.0F);
    public final ModeProperty colorMode = new ModeProperty("Color Mode", 1, new String[]{"Manual", "Dynamic"});
    public final ColorProperty staticColor = new ColorProperty("Color", 0xE87454, () -> this.colorMode.getValue() == 0);
    public final BooleanProperty directionCheck = new BooleanProperty("Direction Check", true);
    public final BooleanProperty fireballs = new BooleanProperty("Fireballs", true);
    public final BooleanProperty pearls = new BooleanProperty("Pearls", true);
    public final BooleanProperty arrows = new BooleanProperty("Arrows", true);
    public final BooleanProperty eggs = new BooleanProperty("Eggs", true);
    public final BooleanProperty snowballs = new BooleanProperty("Snowballs", true);

    public Indicators() {
        super("Indicators", false, true, "Displays directional indicators for incoming projectiles.");
    }

    public Color resolveColor(double distance) {
        if (this.colorMode.getValue() == 0) {
            return new Color(this.staticColor.getValue() & 0xFFFFFF);
        }
        if (distance <= 15.0) {
            return new Color(0xFF4B4B);
        } else if (distance <= 30.0) {
            return new Color(0xFFD84D);
        } else {
            return new Color(0x52E06B);
        }
    }

    private boolean shouldRender(Entity entity) {
        if (mc.thePlayer == null || entity == null) {
            return false;
        }
        double d = (entity.posX - entity.lastTickPosX) * (mc.thePlayer.posX - entity.posX)
                + (entity.posY - entity.lastTickPosY) * (mc.thePlayer.posY + (double) mc.thePlayer.getEyeHeight() - entity.posY - (double) entity.height / 2.0)
                + (entity.posZ - entity.lastTickPosZ) * (mc.thePlayer.posZ - entity.posZ);
        if (d == 0.0) {
            return false;
        }
        if (d < 0.0 && this.directionCheck.getValue()) {
            return false;
        }
        if (this.fireballs.getValue() && entity instanceof EntityFireball) return true;
        if (this.pearls.getValue() && entity instanceof EntityEnderPearl) return true;
        if (this.arrows.getValue() && entity instanceof EntityArrow) return true;
        if (this.eggs.getValue() && entity instanceof EntityEgg) return true;
        return this.snowballs.getValue() && entity instanceof EntitySnowball;
    }

    private Item getIndicatorItem(Entity entity) {
        if (entity instanceof EntityFireball) {
            return Items.fire_charge;
        }
        if (entity instanceof EntityEnderPearl) {
            return Items.ender_pearl;
        }
        if (entity instanceof EntityArrow) {
            return Items.arrow;
        }
        if (entity instanceof EntityEgg) {
            return Items.egg;
        }
        if (entity instanceof EntitySnowball) {
            return Items.snowball;
        }
        return new Item();
    }

    @EventTarget
    public void onRender(Render2DEvent render2DEvent) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        List<Entity> targets = TeamUtil.getLoadedEntitiesSorted().stream()
                .filter(this::shouldRender)
                .collect(Collectors.toList());
        if (targets.isEmpty()) {
            return;
        }

        ScaledResolution sr = new ScaledResolution(mc);
        float effectiveScale = this.scale.getValue() * HUD.getUiScale();
        if (effectiveScale <= 0.01F) {
            return;
        }
        float centerX = (float) sr.getScaledWidth() / 2.0F / effectiveScale;
        float centerY = (float) sr.getScaledHeight() / 2.0F / effectiveScale;
        float radiusOffset = 10.0F + this.offset.getValue();
        double playerX = RenderUtil.lerpDouble(mc.thePlayer.posX, mc.thePlayer.prevPosX, render2DEvent.getPartialTicks());
        double playerZ = RenderUtil.lerpDouble(mc.thePlayer.posZ, mc.thePlayer.prevPosZ, render2DEvent.getPartialTicks());

        for (Entity entity : targets) {
            float yawBetween = RotationUtil.getYawBetween(
                    playerX,
                    playerZ,
                    RenderUtil.lerpDouble(entity.posX, entity.prevPosX, render2DEvent.getPartialTicks()),
                    RenderUtil.lerpDouble(entity.posZ, entity.prevPosZ, render2DEvent.getPartialTicks())
            );
            if (mc.gameSettings.thirdPersonView == 2) {
                yawBetween += 180.0F;
            }
            float x = (float) Math.sin(Math.toRadians(yawBetween));
            float z = (float) Math.cos(Math.toRadians(yawBetween)) * -1.0F;
            double distance = mc.thePlayer.getDistanceToEntity(entity);
            Color resolvedColor = this.resolveColor(distance);
            int arrowColor = resolvedColor.getRGB();
            int labelColor = (arrowColor & 0xFFFFFF) | 0xE6000000;

            GlStateManager.pushMatrix();
            try {
                GlStateManager.disableDepth();
                GlStateManager.scale(effectiveScale, effectiveScale, 1.0F);
                GlStateManager.translate(centerX, centerY, 0.0F);

                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(radiusOffset * x - 8.0F, radiusOffset * z - 8.0F, -300.0F);
                    RenderHelper.enableGUIStandardItemLighting();
                    mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(this.getIndicatorItem(entity)), 0, 0);
                } finally {
                    RenderHelper.disableStandardItemLighting();
                    GlStateManager.popMatrix();
                }

                String distText = String.format("%dm", (int) distance);
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(
                            radiusOffset * x - (float) mc.fontRendererObj.getStringWidth(distText) / 2.0F + 1.0F,
                            radiusOffset * z + 1.0F,
                            -100.0F
                    );
                    mc.fontRendererObj.drawStringWithShadow(distText, 0.0F, 0.0F, labelColor);
                } finally {
                    GlStateManager.popMatrix();
                }

                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate((radiusOffset + 15.0F) * x + 1.0F, (radiusOffset + 15.0F) * z + 1.0F, -100.0F);
                    RenderUtil.enableRenderState();
                    try {
                        RenderUtil.drawArrow(0.0F, 0.0F, (float) (Math.atan2(z, x) + Math.PI), 7.5F, 1.5F, arrowColor);
                    } finally {
                        RenderUtil.disableRenderState();
                    }
                } finally {
                    GlStateManager.popMatrix();
                }
            } finally {
                GlStateManager.enableDepth();
                GlStateManager.resetColor();
                GlStateManager.popMatrix();
            }
        }
    }
}
