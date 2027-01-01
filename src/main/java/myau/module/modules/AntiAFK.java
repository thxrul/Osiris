package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.UpdateEvent;
import myau.mixin.IAccessorKeyBinding;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import myau.util.TimerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.MathHelper;

import java.util.Random;

/**
 * Upgraded AntiAFK incorporating keep-close anchoring, randomized head rotation,
 * and configurable start delay/frequency adapted from osiris_bestof/anti_afk.
 */
public class AntiAFK extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private final Random random = new Random();
    private final TimerUtil inactivityTimer = new TimerUtil();
    private final TimerUtil moveTimer = new TimerUtil();
    private final TimerUtil moveHoldTimer = new TimerUtil();
    private final TimerUtil rotateTimer = new TimerUtil();

    public final IntProperty startDelay = new IntProperty("Start Delay", 15, 5, 120);
    public final FloatProperty frequency = new FloatProperty("Frequency", 0.3f, 0.1f, 5.0f);
    public final BooleanProperty keepClose = new BooleanProperty("Keep Close", true);
    public final BooleanProperty rotation = new BooleanProperty("Rotation", true);
    public final FloatProperty maxYaw = new FloatProperty("Max Yaw", 12.0f, 1.0f, 90.0f);
    public final FloatProperty maxPitch = new FloatProperty("Max Pitch", 6.0f, 1.0f, 45.0f);

    private double refX;
    private double refZ;
    private float refYaw;
    private float refPitch;
    private boolean hasRef = false;
    private boolean moving = false;
    private long nextMoveDelay = 1500L;
    private long nextRotateDelay = 1500L;

    public AntiAFK() {
        super("AntiAFK", false, false, "Prevents AFK kicks with natural movement and optional camera drift.");
    }

    @Override
    public void onEnabled() {
        resetState();
    }

    @Override
    public void onDisabled() {
        releaseMovementKeys();
        resetState();
    }

    private void resetState() {
        inactivityTimer.reset();
        moveTimer.reset();
        moveHoldTimer.reset();
        rotateTimer.reset();
        hasRef = false;
        moving = false;
        nextMoveDelay = 1000L;
        nextRotateDelay = 1000L;
    }

    private void releaseMovementKeys() {
        if (mc.gameSettings == null) return;
        ((IAccessorKeyBinding) mc.gameSettings.keyBindForward).setPressed(false);
        ((IAccessorKeyBinding) mc.gameSettings.keyBindBack).setPressed(false);
        ((IAccessorKeyBinding) mc.gameSettings.keyBindLeft).setPressed(false);
        ((IAccessorKeyBinding) mc.gameSettings.keyBindRight).setPressed(false);
        ((IAccessorKeyBinding) mc.gameSettings.keyBindJump).setPressed(false);
    }

    private boolean isPhysicalInputActive() {
        GameSettings gs = mc.gameSettings;
        return gs.keyBindForward.isPressed()
                || gs.keyBindBack.isPressed()
                || gs.keyBindLeft.isPressed()
                || gs.keyBindRight.isPressed()
                || gs.keyBindJump.isPressed();
    }

    @EventTarget
    public void onUpdate(UpdateEvent event) {
        if (event.getType() != EventType.PRE || !this.isEnabled() || mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }

        if (!moving && isPhysicalInputActive()) {
            resetState();
            return;
        }

        if (!inactivityTimer.hasTimeElapsed(startDelay.getValue() * 1000L)) {
            return;
        }

        if (!hasRef) {
            refX = mc.thePlayer.posX;
            refZ = mc.thePlayer.posZ;
            refYaw = mc.thePlayer.rotationYaw;
            refPitch = mc.thePlayer.rotationPitch;
            hasRef = true;
        }

        int intervalRange = Math.max(250, (int) (1000.0f / Math.max(0.1f, frequency.getValue())));

        if (rotation.getValue() && rotateTimer.hasTimeElapsed(nextRotateDelay)) {
            float yawOffset = MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw - refYaw);
            float pitchOffset = MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationPitch - refPitch);
            double dist = Math.hypot(yawOffset, pitchOffset);
            double maxDist = Math.hypot(maxYaw.getValue(), maxPitch.getValue());
            if (keepClose.getValue() && dist >= maxDist) {
                mc.thePlayer.rotationYaw = refYaw;
                mc.thePlayer.rotationPitch = MathHelper.clamp_float(refPitch, -90.0f, 90.0f);
            } else {
                float dy = (float) (random.nextDouble() * maxYaw.getValue()) * (random.nextDouble() > 0.5 ? 1f : -1f);
                float dp = (float) (random.nextDouble() * maxPitch.getValue()) * (random.nextDouble() > 0.5 ? 1f : -1f);
                mc.thePlayer.rotationYaw += dy;
                mc.thePlayer.rotationPitch = MathHelper.clamp_float(mc.thePlayer.rotationPitch + dp, -89.0f, 89.0f);
            }
            nextRotateDelay = 800L + random.nextInt(intervalRange);
            rotateTimer.reset();
        }

        if (!moving) {
            if (moveTimer.hasTimeElapsed(nextMoveDelay)) {
                double dx = refX - mc.thePlayer.posX;
                double dz = refZ - mc.thePlayer.posZ;
                if (keepClose.getValue() && Math.hypot(dx, dz) >= 0.75) {
                    float angleToRef = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                    mc.thePlayer.rotationYaw = angleToRef;
                    ((IAccessorKeyBinding) mc.gameSettings.keyBindForward).setPressed(true);
                } else {
                    int choice = random.nextInt(5);
                    if (choice == 0) ((IAccessorKeyBinding) mc.gameSettings.keyBindForward).setPressed(true);
                    else if (choice == 1) ((IAccessorKeyBinding) mc.gameSettings.keyBindBack).setPressed(true);
                    else if (choice == 2) ((IAccessorKeyBinding) mc.gameSettings.keyBindLeft).setPressed(true);
                    else if (choice == 3) ((IAccessorKeyBinding) mc.gameSettings.keyBindRight).setPressed(true);
                    else ((IAccessorKeyBinding) mc.gameSettings.keyBindJump).setPressed(true);
                }
                moving = true;
                moveHoldTimer.reset();
                moveTimer.reset();
                nextMoveDelay = 1000L + random.nextInt(intervalRange);
            }
        } else if (moveHoldTimer.hasTimeElapsed(120L + random.nextInt(120))) {
            releaseMovementKeys();
            moving = false;
        }
    }
}
