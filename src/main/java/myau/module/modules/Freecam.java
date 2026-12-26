package myau.module.modules;

import com.mojang.authlib.GameProfile;
import myau.Myau;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.event.types.Priority;
import myau.events.LoadWorldEvent;
import myau.events.MoveInputEvent;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.util.ChatUtil;
import myau.util.TeamUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

public class Freecam extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final int CAMERA_ENTITY_ID = -133701;

    public final FloatProperty speed = new FloatProperty("Speed", 1.0F, 0.1F, 5.0F);
    public final BooleanProperty autoToggle = new BooleanProperty("Auto Toggle", true);

    private EntityOtherPlayerMP camera;
    private int savedThirdPerson;
    private float moveForward;
    private float moveStrafe;
    private boolean moveUp;
    private boolean moveDown;

    public Freecam() {
        super("Freecam", false, false, "Detaches your camera to spectate freely with nearby-player auto-toggle.");
    }

    public static boolean isPlayerWithinAutoToggleRange(double distance) {
        return distance >= 0.0 && distance <= 15.0;
    }

    public boolean isActive() {
        return this.isEnabled()
                && this.camera != null
                && mc.thePlayer != null
                && mc.theWorld != null
                && mc.getRenderViewEntity() == this.camera;
    }

    public void updateCameraAngles(float yawDelta, float pitchDelta) {
        if (this.camera == null) {
            return;
        }
        this.camera.rotationYaw += yawDelta * 0.15F;
        this.camera.rotationPitch = MathHelper.clamp_float(this.camera.rotationPitch - pitchDelta * 0.15F, -90.0F, 90.0F);
        this.camera.rotationYawHead = this.camera.rotationYaw;
    }

    private void clearMovement() {
        this.moveForward = 0.0F;
        this.moveStrafe = 0.0F;
        this.moveUp = false;
        this.moveDown = false;
    }

    private void restoreCamera() {
        if (this.camera != null) {
            if (mc.thePlayer != null) {
                mc.setRenderViewEntity(mc.thePlayer);
            }
            if (mc.gameSettings != null) {
                mc.gameSettings.thirdPersonView = this.savedThirdPerson;
            }
            this.camera = null;
        }
        this.clearMovement();
    }

    @Override
    public void onEnabled() {
        if (mc.thePlayer == null || mc.theWorld == null) {
            this.setEnabled(false);
            return;
        }
        EntityOtherPlayerMP cam = new EntityOtherPlayerMP(
                mc.theWorld,
                new GameProfile(mc.thePlayer.getUniqueID(), mc.thePlayer.getName())
        );
        cam.setPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
        cam.prevPosX = cam.lastTickPosX = mc.thePlayer.posX;
        cam.prevPosY = cam.lastTickPosY = mc.thePlayer.posY;
        cam.prevPosZ = cam.lastTickPosZ = mc.thePlayer.posZ;
        cam.rotationYaw = cam.prevRotationYaw = mc.thePlayer.rotationYaw;
        cam.rotationPitch = cam.prevRotationPitch = mc.thePlayer.rotationPitch;
        cam.rotationYawHead = cam.prevRotationYawHead = mc.thePlayer.rotationYawHead;
        cam.noClip = true;
        cam.setInvisible(true);
        cam.setEntityId(CAMERA_ENTITY_ID);

        this.camera = cam;
        this.savedThirdPerson = mc.gameSettings.thirdPersonView;
        mc.gameSettings.thirdPersonView = 0;
        mc.setRenderViewEntity(this.camera);
        this.clearMovement();
    }

    @Override
    public void onDisabled() {
        this.restoreCamera();
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        this.restoreCamera();
        if (this.isEnabled()) {
            this.setEnabled(false);
        }
    }

    @EventTarget(Priority.HIGHEST)
    public void onMoveInput(MoveInputEvent event) {
        if (!this.isActive()) {
            return;
        }
        if (mc.currentScreen == null && mc.gameSettings != null) {
            float forward = 0.0F;
            float strafe = 0.0F;
            if (mc.gameSettings.keyBindForward.isKeyDown()) {
                forward += 1.0F;
            }
            if (mc.gameSettings.keyBindBack.isKeyDown()) {
                forward -= 1.0F;
            }
            if (mc.gameSettings.keyBindLeft.isKeyDown()) {
                strafe += 1.0F;
            }
            if (mc.gameSettings.keyBindRight.isKeyDown()) {
                strafe -= 1.0F;
            }
            this.moveForward = forward;
            this.moveStrafe = strafe;
            this.moveUp = mc.gameSettings.keyBindJump.isKeyDown();
            this.moveDown = mc.gameSettings.keyBindSneak.isKeyDown();
        } else {
            this.clearMovement();
        }

        if (mc.thePlayer != null && mc.thePlayer.movementInput != null) {
            mc.thePlayer.movementInput.moveForward = 0.0F;
            mc.thePlayer.movementInput.moveStrafe = 0.0F;
            mc.thePlayer.movementInput.jump = false;
            mc.thePlayer.movementInput.sneak = false;
        }
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled()) {
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null || mc.thePlayer.isDead) {
            this.setEnabled(false);
            return;
        }
        if (!this.isActive()) {
            return;
        }

        if (event.getType() == EventType.PRE) {
            this.camera.prevPosX = this.camera.lastTickPosX = this.camera.posX;
            this.camera.prevPosY = this.camera.lastTickPosY = this.camera.posY;
            this.camera.prevPosZ = this.camera.lastTickPosZ = this.camera.posZ;
            this.camera.prevRotationYaw = this.camera.rotationYaw;
            this.camera.prevRotationPitch = this.camera.rotationPitch;
            this.camera.prevRotationYawHead = this.camera.rotationYawHead;

            float forward = this.moveForward;
            float strafe = this.moveStrafe;
            float len = MathHelper.sqrt_float(forward * forward + strafe * strafe);
            double dx = 0.0;
            double dz = 0.0;
            if (len > 0.0F) {
                forward /= len;
                strafe /= len;
                double horizSpeed = this.speed.getValue() * 0.45;
                double yawRad = Math.toRadians(this.camera.rotationYaw);
                double sin = Math.sin(yawRad);
                double cos = Math.cos(yawRad);
                dx = (strafe * cos - forward * sin) * horizSpeed;
                dz = (forward * cos + strafe * sin) * horizSpeed;
            }

            double vertSpeed = this.speed.getValue() * 0.40;
            double dy = 0.0;
            if (this.moveUp) {
                dy += vertSpeed;
            }
            if (this.moveDown) {
                dy -= vertSpeed;
            }

            this.camera.setPosition(this.camera.posX + dx, this.camera.posY + dy, this.camera.posZ + dz);
        } else if (event.getType() == EventType.POST && this.autoToggle.getValue()) {
            for (EntityPlayer other : mc.theWorld.playerEntities) {
                if (other != null
                        && other != mc.thePlayer
                        && other != this.camera
                        && !other.isDead
                        && !TeamUtil.isBot(other)
                        && isPlayerWithinAutoToggleRange(mc.thePlayer.getDistanceToEntity(other))) {
                    this.setEnabled(false);
                    if (Myau.notificationManager != null) {
                        Myau.notificationManager.add("Player nearby", 0xFFFF5555);
                    }
                    Module notifications = Myau.moduleManager != null
                            ? Myau.moduleManager.modules.get(Notifications.class)
                            : null;
                    if (notifications == null || !notifications.isEnabled()) {
                        ChatUtil.sendFormatted(Myau.clientName + "&cPlayer nearby");
                    }
                    return;
                }
            }
        }
    }
}
