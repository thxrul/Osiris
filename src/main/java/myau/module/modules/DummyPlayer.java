package myau.module.modules;

import com.mojang.authlib.GameProfile;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.LoadWorldEvent;
import myau.events.PacketEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.FloatProperty;
import myau.property.properties.TextProperty;
import myau.util.ItemUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.util.MathHelper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class DummyPlayer extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    public static final int DUMMY_ENTITY_ID = -133702;

    public final FloatProperty distance = new FloatProperty("Distance", 3.0F, 1.0F, 8.0F);
    public final BooleanProperty copyArmor = new BooleanProperty("Copy Armor", true);
    public final BooleanProperty damageable = new BooleanProperty("Damageable", true);
    public final TextProperty dummyName = new TextProperty("Name", "Dummy");

    private EntityOtherPlayerMP dummy;

    public DummyPlayer() {
        super("DummyPlayer", false, false, "Spawns a client-side dummy player for testing modules.");
    }

    public static boolean isDummy(Entity entity) {
        return entity != null && entity.getEntityId() == DUMMY_ENTITY_ID;
    }

    private String getSanitizedName() {
        String raw = this.dummyName.getValue();
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty()) {
            name = "Dummy";
        }
        if (name.length() > 16) {
            name = name.substring(0, 16);
        }
        return name;
    }

    private float estimateHeldDamage() {
        if (mc.thePlayer == null) {
            return 2.0F;
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null) {
            return 2.0F;
        }
        double bonus = ItemUtil.getAttackBonus(held);
        return bonus > 0.0 ? (float) (1.0 + bonus) : 2.0F;
    }

    private void removeDummy() {
        if (mc.theWorld != null) {
            mc.theWorld.removeEntityFromWorld(DUMMY_ENTITY_ID);
        }
        this.dummy = null;
    }

    @Override
    public void onEnabled() {
        if (mc.thePlayer == null || mc.theWorld == null) {
            this.setEnabled(false);
            return;
        }

        String name = this.getSanitizedName();
        double yawRad = Math.toRadians(mc.thePlayer.rotationYaw);
        double offsetX = -Math.sin(yawRad) * this.distance.getValue();
        double offsetZ = Math.cos(yawRad) * this.distance.getValue();
        double spawnX = mc.thePlayer.posX + offsetX;
        double spawnY = mc.thePlayer.posY;
        double spawnZ = mc.thePlayer.posZ + offsetZ;
        float facingYaw = MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw + 180.0F);

        UUID uuid = UUID.nameUUIDFromBytes(("DummyPlayer:" + name).getBytes(StandardCharsets.UTF_8));
        EntityOtherPlayerMP entity = new EntityOtherPlayerMP(mc.theWorld, new GameProfile(uuid, name));
        entity.setEntityId(DUMMY_ENTITY_ID);
        entity.setPositionAndRotation(spawnX, spawnY, spawnZ, facingYaw, 0.0F);
        entity.prevPosX = entity.lastTickPosX = spawnX;
        entity.prevPosY = entity.lastTickPosY = spawnY;
        entity.prevPosZ = entity.lastTickPosZ = spawnZ;
        entity.prevRotationYaw = facingYaw;
        entity.rotationYawHead = entity.prevRotationYawHead = facingYaw;
        entity.renderYawOffset = entity.prevRenderYawOffset = facingYaw;
        entity.setHealth(20.0F);

        if (this.copyArmor.getValue() && mc.thePlayer.inventory != null) {
            for (int i = 0; i < mc.thePlayer.inventory.armorInventory.length && i < entity.inventory.armorInventory.length; i++) {
                ItemStack armor = mc.thePlayer.inventory.armorInventory[i];
                entity.inventory.armorInventory[i] = armor != null ? armor.copy() : null;
            }
            ItemStack held = mc.thePlayer.getHeldItem();
            entity.inventory.mainInventory[entity.inventory.currentItem] = held != null ? held.copy() : null;
        }

        mc.theWorld.removeEntityFromWorld(DUMMY_ENTITY_ID);
        mc.theWorld.addEntityToWorld(DUMMY_ENTITY_ID, entity);
        this.dummy = entity;
    }

    @Override
    public void onDisabled() {
        this.removeDummy();
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        this.removeDummy();
        if (this.isEnabled()) {
            this.setEnabled(false);
        }
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (!this.isEnabled() || event.getType() != EventType.SEND || mc.theWorld == null) {
            return;
        }
        if (!(event.getPacket() instanceof C02PacketUseEntity)) {
            return;
        }

        C02PacketUseEntity packet = (C02PacketUseEntity) event.getPacket();
        Entity target = packet.getEntityFromWorld(mc.theWorld);
        if (!isDummy(target)) {
            return;
        }

        event.setCancelled(true);
        if (this.damageable.getValue() && packet.getAction() == C02PacketUseEntity.Action.ATTACK && this.dummy != null) {
            this.dummy.performHurtAnimation();
            float newHealth = this.dummy.getHealth() - this.estimateHeldDamage();
            this.dummy.setHealth(newHealth <= 0.0F ? 20.0F : newHealth);
            mc.theWorld.playSoundAtEntity(this.dummy, "game.player.hurt", 1.0F, 1.0F);
        }
    }
}
