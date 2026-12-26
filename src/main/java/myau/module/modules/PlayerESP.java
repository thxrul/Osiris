package myau.module.modules;

import myau.Myau;
import myau.enums.ChatColors;
import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorEntityRenderer;
import myau.mixin.IAccessorMinecraft;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.util.ColorUtil;
import myau.util.RenderUtil;
import myau.util.RotationUtil;
import myau.util.TeamUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import javax.vecmath.Vector4d;
import java.awt.Color;
import java.util.List;
import java.util.stream.Collectors;

public class PlayerESP extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final ModeProperty mode = new ModeProperty("Mode", 0, new String[]{"3D", "2D"});
    public final ModeProperty style2D = new ModeProperty("2D Style", 0, new String[]{"Box", "Corners"}, () -> this.mode.getValue() == 1);
    public final BooleanProperty healthBar = new BooleanProperty("Health Bar", true);
    public final ModeProperty healthBarColorMode = new ModeProperty("Health Bar Color", 0, new String[]{"Dynamic", "Static"}, this.healthBar::getValue);
    public final ColorProperty healthBarStaticColor = new ColorProperty("Health Bar Static Color", 0x4ADE80, () -> this.healthBar.getValue() && this.healthBarColorMode.getValue() == 1);
    public final BooleanProperty armorBar = new BooleanProperty("Armor Bar", false, () -> this.mode.getValue() == 1);
    public final BooleanProperty tracers = new BooleanProperty("Tracers", false);
    public final BooleanProperty tracerArrows = new BooleanProperty("Tracer Arrows", false, this.tracers::getValue);
    public final PercentProperty tracerOpacity = new PercentProperty("Tracer Opacity", 80, this.tracers::getValue);
    public final ModeProperty colorMode = new ModeProperty("Color Mode", 0, new String[]{"Team", "Teams", "HUD", "Custom"});
    public final ColorProperty customColor = new ColorProperty("Color", 0xFFFFFF, () -> this.colorMode.getValue() == 3);
    public final IntProperty maxDistance = new IntProperty("Max Distance", 256, 16, 512);
    public final BooleanProperty players = new BooleanProperty("Players", true);
    public final BooleanProperty friends = new BooleanProperty("Friends", true);
    public final BooleanProperty enemies = new BooleanProperty("Enemies", true);
    public final BooleanProperty self = new BooleanProperty("Self", false);
    public final BooleanProperty bots = new BooleanProperty("Bots", false);

    public PlayerESP() {
        super("PlayerESP", false, false, "Highlights players in 3D/2D with health bars and tracers.");
    }

    @Override
    public String[] getSuffix() {
        return new String[]{this.mode.getModeString()};
    }

    private boolean shouldRenderPlayer(EntityPlayer entityPlayer, boolean checkFrustum, boolean allowSelf) {
        if (entityPlayer == null || entityPlayer.deathTime > 0) {
            return false;
        }
        if (mc.getRenderViewEntity().getDistanceToEntity(entityPlayer) > (float) this.maxDistance.getValue()) {
            return false;
        }
        if (checkFrustum && !entityPlayer.ignoreFrustumCheck
                && !RenderUtil.isInViewFrustum(entityPlayer.getEntityBoundingBox(), 0.1F)) {
            return false;
        }
        if (entityPlayer == mc.thePlayer || entityPlayer == mc.getRenderViewEntity()) {
            return allowSelf && this.self.getValue() && mc.gameSettings.thirdPersonView != 0;
        }
        if (TeamUtil.isBot(entityPlayer)) {
            return this.bots.getValue();
        }
        if (TeamUtil.isFriend(entityPlayer)) {
            return this.friends.getValue();
        }
        return TeamUtil.isTarget(entityPlayer) ? this.enemies.getValue() : this.players.getValue();
    }

    private List<EntityPlayer> collectPlayers(boolean checkFrustum, boolean allowSelf) {
        return TeamUtil.getLoadedEntitiesSorted().stream()
                .filter(entity -> entity instanceof EntityPlayer && this.shouldRenderPlayer((EntityPlayer) entity, checkFrustum, allowSelf))
                .map(EntityPlayer.class::cast)
                .collect(Collectors.toList());
    }

    private Color getEntityColor(EntityPlayer entityPlayer, float alpha) {
        float clampedAlpha = Math.max(0.0F, Math.min(1.0F, alpha));
        int alphaByte = Math.round(clampedAlpha * 255.0F);
        if (TeamUtil.isFriend(entityPlayer) && Myau.friendManager != null) {
            Color c = Myau.friendManager.getColor();
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), alphaByte);
        }
        if (TeamUtil.isTarget(entityPlayer) && Myau.targetManager != null) {
            Color c = Myau.targetManager.getColor();
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), alphaByte);
        }
        switch (this.colorMode.getValue()) {
            case 0:
                return TeamUtil.getTeamColor(entityPlayer, clampedAlpha);
            case 1: {
                int teamRgb = TeamUtil.isSameTeam(entityPlayer) ? ChatColors.BLUE.toAwtColor() : ChatColors.RED.toAwtColor();
                return new Color((teamRgb & 0xFFFFFF) | (alphaByte << 24), true);
            }
            case 2: {
                int hudRgb = 0xFFFFFF;
                if (Myau.moduleManager != null) {
                    Module hudModule = Myau.moduleManager.modules.get(HUD.class);
                    if (hudModule instanceof HUD) {
                        hudRgb = ((HUD) hudModule).getColor(System.currentTimeMillis());
                    }
                }
                return new Color((hudRgb & 0xFFFFFF) | (alphaByte << 24), true);
            }
            case 3:
                return new Color((this.customColor.getValue() & 0xFFFFFF) | (alphaByte << 24), true);
            default:
                return new Color(255, 255, 255, alphaByte);
        }
    }

    private int resolveHealthBarFillColor(float percent) {
        if (this.healthBarColorMode.getValue() == 1) {
            return 0xFF000000 | (this.healthBarStaticColor.getValue() & 0xFFFFFF);
        }
        return osirisHealthColor(percent);
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.theWorld == null || mc.getRenderViewEntity() == null) {
            return;
        }
        boolean draw2D = this.mode.getValue() == 1;
        boolean drawArrows = this.tracers.getValue() && this.tracerArrows.getValue();
        if (!draw2D && !drawArrows) {
            return;
        }

        ScaledResolution sr = new ScaledResolution(mc);
        double scaleFactor = sr.getScaleFactor();

        if (draw2D) {
            List<EntityPlayer> visiblePlayers = this.collectPlayers(true, true);
            if (!visiblePlayers.isEmpty()) {
                int black = 0xFF000000;
                int background = 0x78000000;
                int accentOutline = 0xFF000000 | (myau.ui.impl.clickgui.minimal.MinimalTheme.resolveTargetAccent() & 0xFFFFFF);
                RenderUtil.enableRenderState();
                try {
                    for (EntityPlayer player : visiblePlayers) {
                        ((IAccessorEntityRenderer) mc.entityRenderer).callSetupCameraTransform(event.getPartialTicks(), 0);
                        Vector4d pos;
                        try {
                            pos = RenderUtil.projectToScreen(player, scaleFactor);
                        } finally {
                            mc.entityRenderer.setupOverlayRendering();
                        }
                        if (pos == null) {
                            continue;
                        }
                        float x1 = (float) pos.x;
                        float y1 = (float) pos.y;
                        float x2 = (float) pos.z;
                        float y2 = (float) pos.w;
                        if (Math.abs(x1) > 16000.0F || Math.abs(y1) > 16000.0F
                                || Math.abs(x2) > 16000.0F || Math.abs(y2) > 16000.0F) {
                            continue;
                        }
                        if (x2 <= x1 || y2 <= y1) {
                            continue;
                        }

                        int color = this.getEntityColor(player, 1.0F).getRGB();
                        if (this.style2D.getValue() == 0) {
                            // Box
                            RenderUtil.drawRect(x1 - 1.0F, y1, x1 + 0.5F, y2 + 0.5F, black);
                            RenderUtil.drawRect(x1 - 1.0F, y1 - 0.5F, x2 + 0.5F, y1 + 1.0F, black);
                            RenderUtil.drawRect(x2 - 1.0F, y1, x2 + 0.5F, y2 + 0.5F, black);
                            RenderUtil.drawRect(x1 - 1.0F, y2 - 1.0F, x2 + 0.5F, y2 + 0.5F, black);

                            RenderUtil.drawRect(x1 - 0.5F, y1, x1, y2, color);
                            RenderUtil.drawRect(x1, y2 - 0.5F, x2, y2, color);
                            RenderUtil.drawRect(x1 - 0.5F, y1, x2, y1 + 0.5F, color);
                            RenderUtil.drawRect(x2 - 0.5F, y1, x2, y2, color);
                        } else {
                            // Corners
                            float lineW = (x2 - x1) / 3.0F;
                            float lineH = (y2 - y1) / 4.0F;
                            RenderUtil.drawRect(x1 - 1.0F, y1, x1 + 0.5F, y1 + lineH + 0.5F, black);
                            RenderUtil.drawRect(x1 - 1.0F, y2 - lineH - 0.5F, x1 + 0.5F, y2, black);
                            RenderUtil.drawRect(x1 - 1.0F, y1 - 0.5F, x1 + lineW + 0.5F, y1 + 1.0F, black);
                            RenderUtil.drawRect(x2 - lineW - 0.5F, y1 - 0.5F, x2 + 0.5F, y1 + 1.0F, black);
                            RenderUtil.drawRect(x2 - 1.0F, y1, x2 + 0.5F, y1 + lineH + 0.5F, black);
                            RenderUtil.drawRect(x2 - 1.0F, y2 - lineH - 0.5F, x2 + 0.5F, y2, black);
                            RenderUtil.drawRect(x1 - 1.0F, y2 - 1.0F, x1 + lineW + 0.5F, y2 + 0.5F, black);
                            RenderUtil.drawRect(x2 - lineW - 0.5F, y2 - 1.0F, x2 + 0.5F, y2 + 0.5F, black);

                            RenderUtil.drawRect(x1 - 0.5F, y1, x1, y1 + lineH, color);
                            RenderUtil.drawRect(x1 - 0.5F, y2 - lineH, x1, y2, color);
                            RenderUtil.drawRect(x1 - 0.5F, y1, x1 + lineW, y1 + 0.5F, color);
                            RenderUtil.drawRect(x2 - lineW, y1, x2, y1 + 0.5F, color);
                            RenderUtil.drawRect(x2 - 0.5F, y1, x2, y1 + lineH, color);
                            RenderUtil.drawRect(x2 - 0.5F, y2 - lineH, x2, y2, color);
                            RenderUtil.drawRect(x1 - 0.5F, y2 - 0.5F, x1 + lineW, y2, color);
                            RenderUtil.drawRect(x2 - lineW, y2 - 0.5F, x2, y2, color);
                        }

                        if (this.healthBar.getValue()) {
                            float maxHp = Math.max(1.0F, player.getMaxHealth());
                            float hp = Math.max(0.0F, Math.min(player.getHealth(), maxHp));
                            float percent = hp / maxHp;
                            float height = y2 - y1;
                            float barW = 4.2F;
                            float barX = x1 - 6.8F;
                            float rad = Math.min(2.1F, barW * 0.5F);
                            float innerPad = 1.0F;
                            float innerW = Math.max(1.0F, barW - innerPad * 2.0F);
                            float innerMaxH = Math.max(0.0F, height - innerPad * 2.0F);
                            float hpHeight = innerMaxH * percent;
                            int hpColor = this.resolveHealthBarFillColor(percent);

                            // Osiris dark black pill with accent-colored outline.
                            myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRectBorder(
                                    barX, y1, barW, height,
                                    rad, 0.9F, 0xEB07070A, accentOutline
                            );
                            if (hpHeight > 0.5F) {
                                myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRect(
                                        barX + innerPad, y2 - innerPad - hpHeight, innerW, hpHeight,
                                        Math.min(innerW * 0.5F, hpHeight * 0.5F), hpColor
                                );
                            }
                            float absorption = player.getAbsorptionAmount();
                            if (absorption > 0.0F) {
                                float absHeight = Math.min(innerMaxH, innerMaxH * (absorption / maxHp));
                                myau.ui.impl.clickgui.minimal.MinimalRenderer.drawRoundedRect(
                                        barX + innerPad + 0.35F, y2 - innerPad - absHeight,
                                        Math.max(0.6F, innerW - 0.7F), absHeight,
                                        Math.min(0.8F, absHeight * 0.5F), 0xE6FFD54F
                                );
                            }
                        }

                        if (this.armorBar.getValue()) {
                            int armorValue = player.getTotalArmorValue();
                            if (armorValue > 0) {
                                float height = y2 - y1;
                                float armorHeight = height * Math.min(1.0F, armorValue / 20.0F);
                                RenderUtil.drawRect(x2 + 1.5F, y1 - 0.5F, x2 + 3.5F, y2 + 0.5F, background);
                                RenderUtil.drawRect(x2 + 2.0F, y2 - armorHeight, x2 + 3.0F, y2, 0xFF00FFFF);
                            }
                        }
                    }
                } finally {
                    RenderUtil.disableRenderState();
                    GlStateManager.resetColor();
                }
            }
        }

        if (drawArrows) {
            List<EntityPlayer> arrowPlayers = this.collectPlayers(false, false);
            if (!arrowPlayers.isEmpty()) {
                float uiScale = HUD.getUiScale();
                if (uiScale <= 0.01F) {
                    return;
                }
                float centerX = (float) sr.getScaledWidth() / 2.0F / uiScale;
                float centerY = (float) sr.getScaledHeight() / 2.0F / uiScale;
                double playerX = RenderUtil.lerpDouble(mc.thePlayer.posX, mc.thePlayer.prevPosX, event.getPartialTicks());
                double playerZ = RenderUtil.lerpDouble(mc.thePlayer.posZ, mc.thePlayer.prevPosZ, event.getPartialTicks());
                float baseOpacity = this.tracerOpacity.getValue().floatValue() / 100.0F;

                for (EntityPlayer player : arrowPlayers) {
                    float yawBetween = RotationUtil.getYawBetween(
                            playerX,
                            playerZ,
                            RenderUtil.lerpDouble(player.posX, player.prevPosX, event.getPartialTicks()),
                            RenderUtil.lerpDouble(player.posZ, player.prevPosZ, event.getPartialTicks())
                    );
                    if (mc.gameSettings.thirdPersonView == 2) {
                        yawBetween += 180.0F;
                    }
                    float arrowDirX = (float) Math.sin(Math.toRadians(yawBetween));
                    float arrowDirY = (float) Math.cos(Math.toRadians(yawBetween)) * -1.0F;
                    float absYaw = Math.abs(MathHelper.wrapAngleTo180_float(yawBetween));
                    float opacity = baseOpacity;
                    if (absYaw < 30.0F) {
                        opacity = 0.0F;
                    } else if (absYaw < 60.0F) {
                        opacity *= (absYaw - 30.0F) / 30.0F;
                    }
                    if (opacity <= 0.01F) {
                        continue;
                    }

                    GlStateManager.pushMatrix();
                    try {
                        GlStateManager.scale(uiScale, uiScale, 1.0F);
                        GlStateManager.translate(centerX, centerY, 0.0F);
                        GlStateManager.translate(55.0F * arrowDirX + 1.0F, 55.0F * arrowDirY + 1.0F, -100.0F);
                        RenderUtil.enableRenderState();
                        try {
                            RenderUtil.drawTriangle(
                                    0.0F,
                                    0.0F,
                                    (float) (Math.atan2(arrowDirY, arrowDirX) + Math.PI),
                                    10.0F,
                                    this.getEntityColor(player, opacity).getRGB()
                            );
                        } finally {
                            RenderUtil.disableRenderState();
                        }
                    } finally {
                        GlStateManager.resetColor();
                        GlStateManager.popMatrix();
                    }
                }
            }
        }
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.theWorld == null || mc.getRenderViewEntity() == null) {
            return;
        }
        boolean draw3D = this.mode.getValue() == 0;
        boolean drawLines = this.tracers.getValue();
        if (!draw3D && !drawLines) {
            return;
        }

        RenderUtil.enableRenderState();
        try {
            if (draw3D) {
                double renderPosX = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
                double renderPosY = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
                double renderPosZ = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
                int accentOutline = 0xFF000000 | (myau.ui.impl.clickgui.minimal.MinimalTheme.resolveTargetAccent() & 0xFFFFFF);
                for (EntityPlayer player : this.collectPlayers(true, true)) {
                    Color color = this.getEntityColor(player, 1.0F);
                    RenderUtil.drawEntityBoundingBox(player, color.getRed(), color.getGreen(), color.getBlue(), 255, 1.5F, 0.1F);
                    GlStateManager.resetColor();

                    if (this.healthBar.getValue()) {
                        double x = RenderUtil.lerpDouble(player.posX, player.lastTickPosX, event.getPartialTicks()) - renderPosX;
                        double y = RenderUtil.lerpDouble(player.posY, player.lastTickPosY, event.getPartialTicks()) - renderPosY;
                        double z = RenderUtil.lerpDouble(player.posZ, player.lastTickPosZ, event.getPartialTicks()) - renderPosZ;
                        GlStateManager.pushMatrix();
                        try {
                            GlStateManager.translate(x, y, z);
                            GlStateManager.rotate(mc.getRenderManager().playerViewY * -1.0F, 0.0F, 1.0F, 0.0F);
                            float maxHp = Math.max(1.0F, player.getMaxHealth());
                            float hp = Math.max(0.0F, Math.min(player.getHealth(), maxHp));
                            float percent = hp / maxHp;
                            float absorption = Math.max(0.0F, player.getAbsorptionAmount());
                            float absPct = Math.min(1.0F, absorption / maxHp);
                            int healthColor = this.resolveHealthBarFillColor(percent);

                            // Crisp geometry pill (avoids pixel-space SDF feathering in 3D world units).
                            float barW = 0.088F;
                            float barX = 0.56F;
                            float height = Math.max(0.2F, player.height);
                            float pad = 0.015F;
                            float innerW = barW - pad * 2.0F;
                            float innerMaxH = Math.max(0.0F, height - pad * 2.0F);

                            drawPill3D(barX, 0.0F, barW, height, 0xEB07070A, false, 0.0F);
                            drawPill3D(barX, 0.0F, barW, height, accentOutline, true, 1.6F);
                            if (percent > 0.005F && innerW > 0.005F) {
                                float fillH = innerMaxH * percent;
                                drawPill3D(barX + pad, pad, innerW, fillH, healthColor, false, 0.0F);
                            }
                            if (absPct > 0.01F && innerW > 0.02F) {
                                float absW = innerW * 0.55F;
                                float absH = innerMaxH * absPct;
                                drawPill3D(barX + pad + (innerW - absW) * 0.5F, pad, absW, absH, 0xE6FFD54F, false, 0.0F);
                            }
                        } finally {
                            GlStateManager.resetColor();
                            GlStateManager.popMatrix();
                        }
                    }
                }
            }

            if (drawLines) {
                Entity viewEntity = mc.getRenderViewEntity();
                float partialTicks = ((IAccessorMinecraft) mc).getTimer().renderPartialTicks;
                Vec3 position;
                if (mc.gameSettings.thirdPersonView == 0) {
                    position = new Vec3(0.0, 0.0, 1.0)
                            .rotatePitch((float) -Math.toRadians(RenderUtil.lerpFloat(viewEntity.rotationPitch, viewEntity.prevRotationPitch, partialTicks)))
                            .rotateYaw((float) -Math.toRadians(RenderUtil.lerpFloat(viewEntity.rotationYaw, viewEntity.prevRotationYaw, partialTicks)));
                } else {
                    position = new Vec3(0.0, 0.0, 0.0)
                            .rotatePitch((float) -Math.toRadians(RenderUtil.lerpFloat(mc.thePlayer.cameraPitch, mc.thePlayer.prevCameraPitch, partialTicks)))
                            .rotateYaw((float) -Math.toRadians(RenderUtil.lerpFloat(mc.thePlayer.cameraYaw, mc.thePlayer.prevCameraYaw, partialTicks)));
                }
                position = new Vec3(position.xCoord, position.yCoord + (double) viewEntity.getEyeHeight(), position.zCoord);
                float alpha = this.tracerOpacity.getValue() / 100.0F;
                for (EntityPlayer player : this.collectPlayers(false, false)) {
                    Color color = this.getEntityColor(player, alpha);
                    double x = RenderUtil.lerpDouble(player.posX, player.lastTickPosX, event.getPartialTicks());
                    double y = RenderUtil.lerpDouble(player.posY, player.lastTickPosY, event.getPartialTicks()) - (player.isSneaking() ? 0.125 : 0.0);
                    double z = RenderUtil.lerpDouble(player.posZ, player.lastTickPosZ, event.getPartialTicks());
                    RenderUtil.drawLine3D(
                            position,
                            x,
                            y + (double) player.getEyeHeight(),
                            z,
                            color.getRed() / 255.0F,
                            color.getGreen() / 255.0F,
                            color.getBlue() / 255.0F,
                            color.getAlpha() / 255.0F,
                            1.5F
                    );
                }
            }
        } finally {
            RenderUtil.disableRenderState();
            GlStateManager.resetColor();
        }
    }

    private static void drawPill3D(float x, float y, float w, float h, int argb, boolean outline, float lineWidth) {
        if (w <= 0.0F || h <= 0.0F) {
            return;
        }
        float r = Math.min(w * 0.5F, h * 0.5F);
        float cx = x + w * 0.5F;
        float topCy = y + h - r;
        float botCy = y + r;
        final int segs = 10;

        float a = ((argb >>> 24) & 0xFF) / 255.0F;
        float red = ((argb >> 16) & 0xFF) / 255.0F;
        float green = ((argb >> 8) & 0xFF) / 255.0F;
        float blue = (argb & 0xFF) / 255.0F;

        GlStateManager.color(red, green, blue, a);
        if (outline) {
            org.lwjgl.opengl.GL11.glLineWidth(lineWidth);
            org.lwjgl.opengl.GL11.glBegin(org.lwjgl.opengl.GL11.GL_LINE_LOOP);
        } else {
            org.lwjgl.opengl.GL11.glBegin(org.lwjgl.opengl.GL11.GL_TRIANGLE_FAN);
            org.lwjgl.opengl.GL11.glVertex3f(cx, y + h * 0.5F, 0.0F);
        }
        // Top semicircle: 0 -> PI
        for (int i = 0; i <= segs; i++) {
            double ang = (Math.PI * i) / segs;
            org.lwjgl.opengl.GL11.glVertex3f(cx + (float) Math.cos(ang) * r, topCy + (float) Math.sin(ang) * r, 0.0F);
        }
        // Bottom semicircle: PI -> 2*PI
        for (int i = 0; i <= segs; i++) {
            double ang = Math.PI + (Math.PI * i) / segs;
            org.lwjgl.opengl.GL11.glVertex3f(cx + (float) Math.cos(ang) * r, botCy + (float) Math.sin(ang) * r, 0.0F);
        }
        if (!outline) {
            // Close fan cleanly back to first vertex.
            org.lwjgl.opengl.GL11.glVertex3f(cx + r, topCy, 0.0F);
        }
        org.lwjgl.opengl.GL11.glEnd();
    }

    private static int osirisHealthColor(float percent) {
        float p = Math.max(0.0F, Math.min(1.0F, percent));
        if (p >= 0.5F) {
            return myau.ui.impl.clickgui.minimal.MinimalTheme.blend(0xFFFBBF24, 0xFF4ADE80, (p - 0.5F) * 2.0F);
        }
        return myau.ui.impl.clickgui.minimal.MinimalTheme.blend(0xFFF87171, 0xFFFBBF24, p * 2.0F);
    }
}
