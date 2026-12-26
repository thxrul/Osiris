package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ItemSelectorProperty;
import myau.property.properties.ItemSelectorProperty.ItemEntry;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.util.RenderUtil;
import myau.util.TeamUtil;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;

public class ItemESP extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private final Map<Long, Color> dominantColorCache = new HashMap<>();

    public final PercentProperty opacity = new PercentProperty("Opacity", 25);
    public final BooleanProperty outline = new BooleanProperty("Outline", false);
    public final BooleanProperty itemCount = new BooleanProperty("Item Count", true);
    public final BooleanProperty autoScale = new BooleanProperty("Auto Scale", true);
    public final BooleanProperty allItems = new BooleanProperty("All Items", false);
    public final ModeProperty colorMode = new ModeProperty("Color Mode", 0, new String[]{"Auto", "Custom"});
    public final ItemSelectorProperty items = new ItemSelectorProperty("Items");

    public ItemESP() {
        super("ItemESP", false, false, "Highlights dropped items with auto texture or custom per-item colors.");
    }

    private boolean isEmeraldItem(int itemId) {
        Item item = Item.getItemById(itemId);
        Block block = Block.getBlockFromItem(item);
        return item == Items.emerald || block == Blocks.emerald_block || block == Blocks.emerald_ore;
    }

    private boolean isDiamondItem(int itemId) {
        Item item = Item.getItemById(itemId);
        Block block = Block.getBlockFromItem(item);
        return item == Items.diamond
                || item == Items.diamond_sword
                || item == Items.diamond_pickaxe
                || item == Items.diamond_shovel
                || item == Items.diamond_axe
                || item == Items.diamond_hoe
                || item == Items.diamond_helmet
                || item == Items.diamond_chestplate
                || item == Items.diamond_leggings
                || item == Items.diamond_boots
                || block == Blocks.diamond_block
                || block == Blocks.diamond_ore;
    }

    private boolean isGoldItem(int itemId) {
        Item item = Item.getItemById(itemId);
        Block block = Block.getBlockFromItem(item);
        return item == Items.gold_ingot
                || item == Items.gold_nugget
                || item == Items.golden_apple
                || item == Items.golden_carrot
                || block == Blocks.gold_block
                || block == Blocks.gold_ore;
    }

    private boolean isIronItem(int itemId) {
        Item item = Item.getItemById(itemId);
        Block block = Block.getBlockFromItem(item);
        return item == Items.iron_ingot
                || item == Items.iron_sword
                || block == Blocks.iron_block
                || block == Blocks.iron_ore;
    }

    private int getItemPriority(int itemId) {
        if (this.isEmeraldItem(itemId)) {
            return 4;
        } else if (this.isDiamondItem(itemId)) {
            return 3;
        } else if (this.isGoldItem(itemId)) {
            return 2;
        } else {
            return this.isIronItem(itemId) ? 1 : 0;
        }
    }

    public static Color computeDominantColor(int[] argbPixels) {
        if (argbPixels == null || argbPixels.length == 0) {
            return Color.LIGHT_GRAY;
        }

        double satR = 0.0;
        double satG = 0.0;
        double satB = 0.0;
        double satWeight = 0.0;

        double brightR = 0.0;
        double brightG = 0.0;
        double brightB = 0.0;
        double brightWeight = 0.0;

        double allR = 0.0;
        double allG = 0.0;
        double allB = 0.0;
        int allCount = 0;

        for (int argb : argbPixels) {
            int alpha = (argb >>> 24) & 0xFF;
            if (alpha < 128) {
                continue;
            }
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;

            allR += r;
            allG += g;
            allB += b;
            allCount++;

            int max = Math.max(r, Math.max(g, b));
            int min = Math.min(r, Math.min(g, b));
            float brightness = max / 255.0F;
            float saturation = max == 0 ? 0.0F : (max - min) / (float) max;

            if (brightness >= 0.25F) {
                double bw = 0.2 + brightness;
                brightR += r * bw;
                brightG += g * bw;
                brightB += b * bw;
                brightWeight += bw;
            }

            if (saturation >= 0.15F && brightness >= 0.2F) {
                double sw = (0.35 + saturation * 2.5) * (0.25 + brightness);
                satR += r * sw;
                satG += g * sw;
                satB += b * sw;
                satWeight += sw;
            }
        }

        if (satWeight > 0.0) {
            return new Color(
                    clampChannel(satR / satWeight),
                    clampChannel(satG / satWeight),
                    clampChannel(satB / satWeight)
            );
        }
        if (brightWeight > 0.0) {
            return new Color(
                    clampChannel(brightR / brightWeight),
                    clampChannel(brightG / brightWeight),
                    clampChannel(brightB / brightWeight)
            );
        }
        if (allCount > 0) {
            return new Color(
                    clampChannel(allR / allCount),
                    clampChannel(allG / allCount),
                    clampChannel(allB / allCount)
            );
        }
        return Color.LIGHT_GRAY;
    }

    private static int clampChannel(double value) {
        return Math.max(0, Math.min(255, (int) Math.round(value)));
    }

    private Color resolveItemColor(ItemData data) {
        if (this.colorMode.getValue() == 1 && data.entry != null && !data.entry.autoColor) {
            return new Color(data.entry.customColor & 0xFFFFFF);
        }
        long key = ((long) data.itemId << 16) | (data.meta & 0xFFFFL);
        Color cached = this.dominantColorCache.get(key);
        if (cached != null) {
            return cached;
        }
        Color extracted = extractTextureColor(data.sampleStack);
        if (extracted != null) {
            if (this.dominantColorCache.size() > 512) {
                this.dominantColorCache.clear();
            }
            this.dominantColorCache.put(key, extracted);
            return extracted;
        }
        return data.entry != null ? new Color(data.entry.customColor & 0xFFFFFF) : Color.LIGHT_GRAY;
    }

    private Color extractTextureColor(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        try {
            if (mc.getRenderItem() == null || mc.getRenderItem().getItemModelMesher() == null) {
                return null;
            }
            IBakedModel model = mc.getRenderItem().getItemModelMesher().getItemModel(stack);
            TextureAtlasSprite sprite = model != null ? model.getParticleTexture() : null;
            if (sprite == null) {
                sprite = mc.getRenderItem().getItemModelMesher().getParticleIcon(stack.getItem(), stack.getMetadata());
            }
            if (sprite == null || sprite.getFrameCount() <= 0) {
                return null;
            }
            int[][] frameData = sprite.getFrameTextureData(0);
            if (frameData == null || frameData.length == 0 || frameData[0] == null) {
                return null;
            }
            Color dominant = computeDominantColor(frameData[0]);
            int tint = stack.getItem().getColorFromItemStack(stack, 0) & 0xFFFFFF;
            if (tint != 0xFFFFFF) {
                int tr = (tint >>> 16) & 0xFF;
                int tg = (tint >>> 8) & 0xFF;
                int tb = tint & 0xFF;
                dominant = new Color(
                        clampChannel(dominant.getRed() * (tr / 255.0)),
                        clampChannel(dominant.getGreen() * (tg / 255.0)),
                        clampChannel(dominant.getBlue() * (tb / 255.0))
                );
            }
            return dominant;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void drawFilledBox(AxisAlignedBB aabb, int red, int green, int blue, int alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        wr.pos(aabb.minX, aabb.minY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.minY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.minY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.minY, aabb.minZ).color(red, green, blue, alpha).endVertex();

        wr.pos(aabb.minX, aabb.maxY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.maxY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.maxY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.maxY, aabb.minZ).color(red, green, blue, alpha).endVertex();

        wr.pos(aabb.minX, aabb.minY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.maxY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.maxY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.minY, aabb.minZ).color(red, green, blue, alpha).endVertex();

        wr.pos(aabb.minX, aabb.minY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.maxY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.maxY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.minY, aabb.maxZ).color(red, green, blue, alpha).endVertex();

        wr.pos(aabb.minX, aabb.minY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.maxY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.maxY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.minX, aabb.minY, aabb.maxZ).color(red, green, blue, alpha).endVertex();

        wr.pos(aabb.maxX, aabb.minY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.maxY, aabb.minZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.maxY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        wr.pos(aabb.maxX, aabb.minY, aabb.maxZ).color(red, green, blue, alpha).endVertex();
        tessellator.draw();
    }

    @EventTarget
    public void onRender(Render3DEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null || mc.theWorld == null || mc.getRenderViewEntity() == null) {
            return;
        }
        LinkedHashMap<ItemData, Integer> itemMap = new LinkedHashMap<>();
        for (Entity entity : TeamUtil.getLoadedEntitiesSorted()) {
            if (entity.ticksExisted >= 3
                    && (entity.ignoreFrustumCheck || RenderUtil.isInViewFrustum(entity.getEntityBoundingBox(), 0.125))
                    && entity instanceof EntityItem) {
                EntityItem entityItem = (EntityItem) entity;
                ItemStack stack = entityItem.getEntityItem();
                if (stack != null && stack.getItem() != null && stack.stackSize > 0) {
                    ItemEntry entry = this.items.matchItem(stack.getItem());
                    if (this.allItems.getValue() || (entry != null && entry.enabled)) {
                        int itemId = Item.getIdFromItem(stack.getItem());
                        double x = RenderUtil.lerpDouble(entityItem.posX, entityItem.lastTickPosX, event.getPartialTicks());
                        double y = RenderUtil.lerpDouble(entityItem.posY, entityItem.lastTickPosY, event.getPartialTicks());
                        double z = RenderUtil.lerpDouble(entityItem.posZ, entityItem.lastTickPosZ, event.getPartialTicks());
                        ItemData data = new ItemData(itemId, stack.getMetadata(), stack, entry, x, y, z);
                        Integer existing = itemMap.get(data);
                        itemMap.put(data, stack.stackSize + (existing == null ? 0 : existing));
                    }
                }
            }
        }
        if (itemMap.isEmpty()) {
            return;
        }
        List<Entry<ItemData, Integer>> sorted = itemMap.entrySet().stream()
                .sorted(Comparator.comparingInt(e -> this.getItemPriority(e.getKey().itemId)))
                .collect(Collectors.toList());

        double renderPosX = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
        double renderPosY = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
        double renderPosZ = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
        int fillAlpha = Math.max(0, Math.min(255, Math.round(this.opacity.getValue() * 2.55F)));

        for (Entry<ItemData, Integer> itemEntry : sorted) {
            ItemData key = itemEntry.getKey();
            Color itemColor = this.resolveItemColor(key);
            double x = key.x - renderPosX;
            double y = key.y - renderPosY;
            double z = key.z - renderPosZ;
            double distance = mc.getRenderViewEntity().getDistance(key.x, key.y, key.z);
            double scale = 0.5 + 0.375 * ((Math.max(6.0, this.autoScale.getValue() ? distance : 6.0) - 6.0) / 28.0);
            AxisAlignedBB axisAlignedBB = new AxisAlignedBB(x - scale * 0.5, y, z - scale * 0.5, x + scale * 0.5, y + scale, z + scale * 0.5);

            RenderUtil.enableRenderState();
            try {
                if (fillAlpha > 0) {
                    this.drawFilledBox(axisAlignedBB, itemColor.getRed(), itemColor.getGreen(), itemColor.getBlue(), fillAlpha);
                    GlStateManager.resetColor();
                }
                if (this.outline.getValue()) {
                    RenderUtil.drawBoundingBox(axisAlignedBB, itemColor.getRed(), itemColor.getGreen(), itemColor.getBlue(), 255, 1.5F);
                    GlStateManager.resetColor();
                }
            } finally {
                RenderUtil.disableRenderState();
                GlStateManager.resetColor();
            }

            if (this.itemCount.getValue()) {
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(x, y + scale * 0.5, z);
                    GlStateManager.rotate(mc.getRenderManager().playerViewY * -1.0F, 0.0F, 1.0F, 0.0F);
                    float flip = mc.gameSettings.thirdPersonView == 2 ? -1.0F : 1.0F;
                    GlStateManager.rotate(mc.getRenderManager().playerViewX, flip, 0.0F, 0.0F);
                    double fontScale = -0.04375 - 0.0328125 * ((Math.max(6.0, this.autoScale.getValue() ? distance : 6.0) - 6.0) / 28.0);
                    GlStateManager.scale(fontScale, fontScale, 1.0);
                    GlStateManager.disableDepth();
                    String countText = String.format("%d", itemEntry.getValue());
                    RenderUtil.drawOutlinedString(
                            countText,
                            ((float) mc.fontRendererObj.getStringWidth(countText) / 2.0F - 0.5F) * -1.0F,
                            ((float) (mc.fontRendererObj.FONT_HEIGHT / 2) - 0.5F) * -1.0F
                    );
                } finally {
                    GlStateManager.enableDepth();
                    GlStateManager.resetColor();
                    GlStateManager.popMatrix();
                }
            }
        }
    }

    public static class ItemData {
        private final int hashCode;
        public final int itemId;
        public final int meta;
        public final ItemStack sampleStack;
        public final ItemEntry entry;
        public final double x;
        public final double y;
        public final double z;

        public ItemData(int id, double x, double y, double z) {
            this(id, 0, null, null, x, y, z);
        }

        public ItemData(int id, int meta, ItemStack sampleStack, ItemEntry entry, double x, double y, double z) {
            this.itemId = id;
            this.meta = meta;
            this.sampleStack = sampleStack;
            this.entry = entry;
            this.x = x;
            this.y = y;
            this.z = z;
            this.hashCode = Objects.hash(id, meta, (int) x, (int) y, (int) z);
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) {
                return true;
            } else if (object != null && this.getClass() == object.getClass()) {
                ItemData itemData = (ItemData) object;
                return this.itemId == itemData.itemId
                        && this.meta == itemData.meta
                        && (int) this.x == (int) itemData.x
                        && (int) this.y == (int) itemData.y
                        && (int) this.z == (int) itemData.z;
            } else {
                return false;
            }
        }

        @Override
        public int hashCode() {
            return this.hashCode;
        }
    }
}
