package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.UpdateEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.IntProperty;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * Upgraded WaterBucket (MLG) using a state machine (IDLE -> ROTATING -> PLACED -> PICKUP)
 * adapted from AutoMLG in osiris_bestof.
 */
public class WaterBucket extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    private enum State {
        IDLE,
        ROTATING,
        PLACED,
        PICKUP
    }

    public final FloatProperty minFallDist = new FloatProperty("Fall Distance", 4.0f, 2.0f, 20.0f);
    public final BooleanProperty autoPickup = new BooleanProperty("Auto Pickup", true);
    public final IntProperty pickupDelay = new IntProperty("Pickup Delay", 4, 1, 20);
    public final BooleanProperty autoDisable = new BooleanProperty("Auto Disable", false);

    private State state = State.IDLE;
    private int bucketSlot = -1;
    private int previousSlot = -1;
    private int stateTicks = 0;
    private BlockPos waterPos = null;

    public WaterBucket() {
        super("WaterBucket", false, false, "Automatically places a water bucket to break falls and optionally picks it back up.");
    }

    @Override
    public void onEnabled() {
        reset();
    }

    @Override
    public void onDisabled() {
        reset();
    }

    private void reset() {
        state = State.IDLE;
        bucketSlot = -1;
        previousSlot = -1;
        stateTicks = 0;
        waterPos = null;
    }

    @EventTarget
    public void onUpdate(UpdateEvent event) {
        if (!this.isEnabled() || event.getType() != EventType.PRE) {
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null || mc.thePlayer.isDead) {
            reset();
            return;
        }

        switch (state) {
            case IDLE:
                handleIdle();
                break;
            case ROTATING:
                handleRotating();
                break;
            case PLACED:
                handlePlaced();
                break;
            case PICKUP:
                handlePickup();
                break;
        }
    }

    private void handleIdle() {
        if (mc.thePlayer.fallDistance < minFallDist.getValue()
                || mc.thePlayer.motionY >= 0.0
                || mc.thePlayer.isInWater()
                || mc.thePlayer.isInLava()
                || mc.thePlayer.onGround
                || mc.thePlayer.capabilities.isFlying) {
            return;
        }
        int slot = findHotbarItem(Items.water_bucket);
        if (slot != -1) {
            previousSlot = mc.thePlayer.inventory.currentItem;
            bucketSlot = slot;
            state = State.ROTATING;
            stateTicks = 0;
        }
    }

    private void handleRotating() {
        stateTicks++;
        if (mc.thePlayer.onGround || mc.thePlayer.isInWater() || stateTicks > 100 || mc.thePlayer.motionY > 0.5) {
            reset();
            return;
        }
        ItemStack stack = mc.thePlayer.inventory.getStackInSlot(bucketSlot);
        if (stack == null || stack.getItem() != Items.water_bucket) {
            reset();
            return;
        }

        mc.thePlayer.inventory.currentItem = bucketSlot;
        double lookAhead = Math.max(mc.thePlayer.motionY * 2.0, -4.5);
        if (collidesAtOffset(lookAhead)) {
            Vec3 eye = new Vec3(mc.thePlayer.posX, mc.thePlayer.posY + mc.thePlayer.getEyeHeight(), mc.thePlayer.posZ);
            Vec3 down = new Vec3(mc.thePlayer.posX, mc.thePlayer.posY - 5.0, mc.thePlayer.posZ);
            MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(eye, down, false, true, false);
            if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                    && hit.getBlockPos() != null && hit.getBlockPos().getY() < mc.thePlayer.posY) {
                float savedPitch = mc.thePlayer.rotationPitch;
                mc.thePlayer.rotationPitch = 90.0f;
                boolean placed = mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, stack);
                mc.thePlayer.rotationPitch = savedPitch;
                if (placed) {
                    waterPos = resolvePlacedWaterPos(hit);
                    state = State.PLACED;
                    stateTicks = 0;
                }
            }
        }
    }

    private void handlePlaced() {
        stateTicks++;
        if (!mc.thePlayer.onGround && !mc.thePlayer.isInWater()) {
            if (stateTicks > 60) {
                reset();
            }
            return;
        }
        if (autoPickup.getValue()) {
            state = State.PICKUP;
            stateTicks = 0;
        } else {
            finish();
        }
    }

    private void handlePickup() {
        stateTicks++;
        ItemStack stack = mc.thePlayer.inventory.getStackInSlot(bucketSlot);
        if (stack != null && stack.getItem() == Items.water_bucket) {
            finish();
            return;
        }
        if (stateTicks >= pickupDelay.getValue()) {
            BlockPos pos = isWaterSource(waterPos) ? waterPos : findNearestWater();
            if (pos != null && stack != null && stack.getItem() == Items.bucket) {
                waterPos = pos;
                mc.thePlayer.inventory.currentItem = bucketSlot;
                float savedYaw = mc.thePlayer.rotationYaw;
                float savedPitch = mc.thePlayer.rotationPitch;
                lookAt(pos);
                boolean picked = mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, stack);
                mc.thePlayer.rotationYaw = savedYaw;
                mc.thePlayer.rotationPitch = savedPitch;
                if (picked) {
                    finish();
                    return;
                }
            }
        }
        if (stateTicks > pickupDelay.getValue() + 40) {
            finish();
        }
    }

    private void finish() {
        if (previousSlot >= 0 && previousSlot < 9) {
            mc.thePlayer.inventory.currentItem = previousSlot;
        }
        boolean disable = autoDisable.getValue();
        reset();
        if (disable) {
            this.setEnabled(false);
        }
    }

    private boolean collidesAtOffset(double dy) {
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox().offset(0.0, dy, 0.0);
        return !mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, box).isEmpty();
    }

    private BlockPos resolvePlacedWaterPos(MovingObjectPosition hit) {
        BlockPos pos = hit.getBlockPos();
        if (pos == null || hit.sideHit == null) {
            return null;
        }
        BlockPos offset = pos.offset(hit.sideHit);
        Block block = mc.theWorld.getBlockState(offset).getBlock();
        return (!block.isReplaceable(mc.theWorld, offset) && !block.getMaterial().isLiquid()) ? pos : offset;
    }

    private boolean isWaterSource(BlockPos pos) {
        if (pos == null) {
            return false;
        }
        IBlockState st = mc.theWorld.getBlockState(pos);
        Block b = st.getBlock();
        return (b == Blocks.water || b == Blocks.flowing_water)
                && b instanceof BlockLiquid
                && st.getValue(BlockLiquid.LEVEL) == 0;
    }

    private BlockPos findNearestWater() {
        BlockPos base = new BlockPos(mc.thePlayer);
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos p = base.add(dx, dy, dz);
                    if (isWaterSource(p)) {
                        double d = mc.thePlayer.getDistanceSq(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
                        if (d < bestDist) {
                            bestDist = d;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }

    private void lookAt(BlockPos pos) {
        double dx = (pos.getX() + 0.5) - mc.thePlayer.posX;
        double dy = (pos.getY() + 0.5) - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight());
        double dz = (pos.getZ() + 0.5) - mc.thePlayer.posZ;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        mc.thePlayer.rotationYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        mc.thePlayer.rotationPitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
    }

    private int findHotbarItem(net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == item) {
                return i;
            }
        }
        return -1;
    }
}
