package myau.module.modules;

import myau.Myau;
import myau.event.EventTarget;
import myau.events.LoadWorldEvent;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ColorProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import myau.util.RenderUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockBed.EnumPartType;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockDeadBush;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockGlass;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockObsidian;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public class BedESP extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final long DEFENSE_CACHE_TTL_MS = 250L;
    private static final double MAX_BED_RADIUS = 30.0;
    private static final double MAX_BED_RADIUS_SQ = MAX_BED_RADIUS * MAX_BED_RADIUS;
    private static final int MAX_RAY_STEPS = 6;
    private static final int AIR_BREAK_THRESHOLD = 3;
    private static final EnumFacing[] DEFENSE_FACINGS = {
            EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST
    };

    public final CopyOnWriteArraySet<BlockPos> beds = new CopyOnWriteArraySet<>();
    private final Map<BlockPos, CachedDefense> defenseCache = new ConcurrentHashMap<>();

    public final ModeProperty mode = new ModeProperty("Mode", 0, new String[]{"Default", "Full"});
    public final ModeProperty color = new ModeProperty("Color", 0, new String[]{"Custom", "HUD"});
    public final ColorProperty customColor;
    public final PercentProperty opacity;
    public final BooleanProperty outline;
    public final BooleanProperty defenseBlocks = new BooleanProperty("Defense Blocks", true);
    public final BooleanProperty highlightWeakSide = new BooleanProperty("Highlight Weak Side", true, this.defenseBlocks::getValue);

    public interface BlockSampler {
        BlockInfo sample(int x, int y, int z);
    }

    /** Captures the player's best break-speed capabilities from their current inventory. */
    public static final class ToolProfile {
        public final int pickaxeHarvestLevel;
        public final float pickaxeSpeed;
        public final float axeSpeed;
        public final float shearsSpeed;
        public final float hasteMultiplier;
        public final float obsidianPickSpeed;

        public ToolProfile(int pickaxeHarvestLevel, float pickaxeSpeed, float axeSpeed, float shearsSpeed, float hasteMultiplier) {
            this(pickaxeHarvestLevel, pickaxeSpeed, pickaxeSpeed, axeSpeed, shearsSpeed, hasteMultiplier);
        }

        public ToolProfile(int pickaxeHarvestLevel, float pickaxeSpeed, float obsidianPickSpeed, float axeSpeed, float shearsSpeed, float hasteMultiplier) {
            this.pickaxeHarvestLevel = pickaxeHarvestLevel;
            this.pickaxeSpeed = Math.max(1.0F, pickaxeSpeed);
            this.obsidianPickSpeed = Math.max(1.0F, obsidianPickSpeed);
            this.axeSpeed = Math.max(1.0F, axeSpeed);
            this.shearsSpeed = Math.max(1.0F, shearsSpeed);
            this.hasteMultiplier = Math.max(1.0F, hasteMultiplier);
        }

        public static ToolProfile defaultHand() {
            return new ToolProfile(-1, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
        }

        public static ToolProfile fromPlayer() {
            if (mc == null || mc.thePlayer == null || mc.thePlayer.inventory == null) {
                return defaultHand();
            }
            int bestPickLevel = -1;
            float bestPickSpeed = 1.0F;
            float bestObsidianPickSpeed = 1.0F;
            float bestAxeSpeed = 1.0F;
            float bestShearsSpeed = 1.0F;

            ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
            if (inv != null) {
                for (ItemStack stack : inv) {
                    if (stack == null || stack.getItem() == null) {
                        continue;
                    }
                    Item item = stack.getItem();
                    int eff = EnchantmentHelper.getEnchantmentLevel(Enchantment.efficiency.effectId, stack);
                    float effBonus = eff > 0 ? (eff * eff + 1.0F) : 0.0F;

                    if (item instanceof ItemPickaxe) {
                        ItemPickaxe pick = (ItemPickaxe) item;
                        int level = pick.getToolMaterial().getHarvestLevel();
                        float speed = pick.getToolMaterial().getEfficiencyOnProperMaterial() + effBonus;
                        if (level > bestPickLevel) {
                            bestPickLevel = level;
                        }
                        if (speed > bestPickSpeed) {
                            bestPickSpeed = speed;
                        }
                        if (level >= 3 && speed > bestObsidianPickSpeed) {
                            bestObsidianPickSpeed = speed;
                        }
                    } else if (item instanceof ItemAxe) {
                        float speed = ((ItemTool) item).getToolMaterial().getEfficiencyOnProperMaterial() + effBonus;
                        if (speed > bestAxeSpeed) {
                            bestAxeSpeed = speed;
                        }
                    } else if (item instanceof ItemShears) {
                        float speed = 5.0F + effBonus;
                        if (speed > bestShearsSpeed) {
                            bestShearsSpeed = speed;
                        }
                    }
                }
            }

            if (bestPickLevel < 3) {
                bestObsidianPickSpeed = bestPickSpeed;
            }

            float haste = 1.0F;
            PotionEffect hasteEffect = mc.thePlayer.getActivePotionEffect(Potion.digSpeed);
            if (hasteEffect != null) {
                haste = 1.0F + (hasteEffect.getAmplifier() + 1) * 0.2F;
            }
            return new ToolProfile(bestPickLevel, bestPickSpeed, bestObsidianPickSpeed, bestAxeSpeed, bestShearsSpeed, haste);
        }

        public float estimateBreakSeconds(BlockInfo info) {
            if (info == null || info.air || info.hardness <= 0.0F) {
                return 0.0F;
            }
            float speed = 1.0F;
            boolean canHarvest = true;
            String key = info.name.toLowerCase(Locale.ROOT);

            if (key.contains("obsidian")) {
                canHarvest = this.pickaxeHarvestLevel >= 3;
                speed = canHarvest ? this.obsidianPickSpeed : this.pickaxeSpeed;
            } else if (key.contains("end stone") || key.contains("stone") || key.contains("clay") || key.contains("brick") || key.contains("terracotta")) {
                canHarvest = this.pickaxeHarvestLevel >= 0;
                speed = this.pickaxeSpeed;
            } else if (key.contains("wood") || key.contains("plank") || key.contains("log")) {
                speed = this.axeSpeed;
            } else if (key.contains("wool")) {
                speed = this.shearsSpeed;
            } else if (info.preferredTool == ToolType.PICKAXE) {
                speed = this.pickaxeSpeed;
            } else if (info.preferredTool == ToolType.AXE) {
                speed = this.axeSpeed;
            } else if (info.preferredTool == ToolType.SHEARS) {
                speed = this.shearsSpeed;
            }

            speed *= this.hasteMultiplier;
            float divisor = canHarvest ? 30.0F : 100.0F;
            float damagePerTick = speed / (info.hardness * divisor);
            if (damagePerTick <= 0.0F) {
                return 999.0F;
            }
            float ticks = Math.max(1.0F, (float) Math.ceil(1.0F / damagePerTick));
            return ticks / 20.0F;
        }

        int signatureHash() {
            int h = pickaxeHarvestLevel;
            h = 31 * h + Float.floatToIntBits(pickaxeSpeed);
            h = 31 * h + Float.floatToIntBits(obsidianPickSpeed);
            h = 31 * h + Float.floatToIntBits(axeSpeed);
            h = 31 * h + Float.floatToIntBits(shearsSpeed);
            h = 31 * h + Float.floatToIntBits(hasteMultiplier);
            return h;
        }
    }

    public enum ToolType {
        NONE, PICKAXE, AXE, SHEARS
    }

    public static final class BlockInfo {
        private static final BlockInfo AIR = new BlockInfo(true, "Air", 0, 0.0F, 0, ToolType.NONE, null, 0, false);

        public final boolean air;
        public final String name;
        public final int strength;
        public final float hardness;
        public final int colorRgb;
        public final ToolType preferredTool;
        public final Block block;
        public final int meta;
        public final boolean naturalTerrain;

        private BlockInfo(
                boolean air,
                String name,
                int strength,
                float hardness,
                int colorRgb,
                ToolType preferredTool,
                Block block,
                int meta,
                boolean naturalTerrain
        ) {
            this.air = air;
            this.name = name;
            this.strength = strength;
            this.hardness = hardness;
            this.colorRgb = colorRgb;
            this.preferredTool = preferredTool;
            this.block = block;
            this.meta = meta;
            this.naturalTerrain = naturalTerrain;
        }

        public static BlockInfo air() {
            return AIR;
        }

        public static BlockInfo of(String name, int strength, int colorRgb) {
            float inferredHardness = inferHardness(name, strength);
            ToolType inferredTool = inferTool(name);
            return new BlockInfo(false, cleanBlockName(name), strength, inferredHardness, colorRgb & 0xFFFFFF, inferredTool, null, 0, false);
        }

        private static float inferHardness(String name, int strength) {
            String key = name == null ? "" : name.toLowerCase(Locale.ROOT);
            if (key.contains("obsidian")) return 50.0F;
            if (key.contains("end stone")) return 3.0F;
            if (key.contains("wood") || key.contains("plank") || key.contains("log")) return 2.0F;
            if (key.contains("clay")) return 1.25F;
            if (key.contains("wool")) return 0.8F;
            if (key.contains("glass")) return 0.3F;
            return Math.max(0.5F, strength * 1.2F);
        }

        private static ToolType inferTool(String name) {
            String key = name == null ? "" : name.toLowerCase(Locale.ROOT);
            if (key.contains("obsidian") || key.contains("end stone") || key.contains("stone") || key.contains("clay")) {
                return ToolType.PICKAXE;
            }
            if (key.contains("wood") || key.contains("plank") || key.contains("log")) {
                return ToolType.AXE;
            }
            if (key.contains("wool")) {
                return ToolType.SHEARS;
            }
            return ToolType.NONE;
        }

        public static BlockInfo fromState(IBlockState state, World world, BlockPos pos) {
            if (state == null || state.getBlock() == null) {
                return air();
            }
            Block block = state.getBlock();
            int meta = 0;
            try {
                meta = block.getMetaFromState(state);
            } catch (Throwable ignored) {
            }
            if (block == Blocks.air
                    || block == Blocks.fire
                    || block == Blocks.snow_layer
                    || block == Blocks.water
                    || block == Blocks.flowing_water
                    || block == Blocks.lava
                    || block == Blocks.flowing_lava
                    || block == Blocks.carpet
                    || block == Blocks.tallgrass
                    || block == Blocks.deadbush
                    || block == Blocks.red_flower
                    || block == Blocks.yellow_flower
                    || block instanceof BlockAir
                    || block instanceof BlockFire
                    || block instanceof BlockSnow
                    || block instanceof BlockLiquid
                    || block instanceof BlockCarpet
                    || block instanceof BlockTallGrass
                    || block instanceof BlockDeadBush) {
                return air();
            }
            if (block == Blocks.obsidian || block instanceof BlockObsidian) {
                return new BlockInfo(false, "Obsidian", 5, 50.0F, 0xAA00AA, ToolType.PICKAXE, block, 0, false);
            }
            if (block == Blocks.end_stone) {
                return new BlockInfo(false, "End Stone", 3, 3.0F, 0xE6DF9F, ToolType.PICKAXE, block, 0, false);
            }
            if (block == Blocks.planks
                    || block == Blocks.log
                    || block == Blocks.log2
                    || block instanceof BlockPlanks
                    || block instanceof BlockLog
                    || block.getMaterial() == Material.wood) {
                return new BlockInfo(false, "Wood", 2, 2.0F, 0xB8874D, ToolType.AXE, block, meta, false);
            }
            if (block == Blocks.hardened_clay || block == Blocks.stained_hardened_clay) {
                return new BlockInfo(false, "Clay", 2, 1.25F, 0xC77B58, ToolType.PICKAXE, block, meta, false);
            }
            if (block == Blocks.glass
                    || block == Blocks.stained_glass
                    || block instanceof BlockGlass
                    || block instanceof BlockStainedGlass) {
                return new BlockInfo(false, "Glass", 1, 0.3F, 0x9FE3FF, ToolType.NONE, block, meta, false);
            }
            if (block == Blocks.wool) {
                return new BlockInfo(false, "Wool", 1, 0.8F, 0xF0F0F0, ToolType.SHEARS, block, meta, false);
            }

            boolean naturalTerrain = block == Blocks.grass || block == Blocks.dirt || block == Blocks.sand || block == Blocks.gravel
                    || block instanceof BlockGrass || block instanceof BlockDirt;
            float hardness = 1.5F;
            try {
                if (world != null && pos != null) {
                    hardness = Math.max(0.1F, block.getBlockHardness(world, pos));
                }
            } catch (Throwable ignored) {
            }
            String localized = null;
            try {
                localized = block.getLocalizedName();
            } catch (Throwable ignored) {
            }
            ToolType tool = block.getMaterial() == Material.rock ? ToolType.PICKAXE
                    : (block.getMaterial() == Material.wood ? ToolType.AXE : ToolType.NONE);
            int strength = hardness >= 40.0F ? 5 : (hardness >= 2.5F ? 3 : (hardness >= 1.2F ? 2 : 1));
            return new BlockInfo(false, cleanBlockName(localized), strength, hardness, 0xCCCCCC, tool, block, meta, naturalTerrain);
        }

        public static BlockInfo fromBlock(Block block) {
            if (block == null) {
                return air();
            }
            return fromState(block.getDefaultState(), null, null);
        }

        private static String cleanBlockName(String raw) {
            if (raw == null) {
                return "Block";
            }
            String cleaned = raw.replaceAll("(?i)\u00A7[0-9a-fk-or]", "").trim();
            return cleaned.isEmpty() ? "Block" : cleaned;
        }
    }

    public static final class BlockCountEntry {
        public final String name;
        public final Block block;
        public final int meta;
        public final int colorRgb;
        public int count;

        BlockCountEntry(String name, Block block, int meta, int colorRgb) {
            this.name = name;
            this.block = block;
            this.meta = meta;
            this.colorRgb = colorRgb;
            this.count = 1;
        }
    }

    public static final class SideDefense {
        public final EnumFacing facing;
        public final List<BlockPos> positions;
        public final List<BlockPos> openSlots;
        public final List<String> blockNames;
        public final int layers;
        public final int totalStrength;
        public final float breakSeconds;
        public final boolean exposed;
        public final boolean weak;

        public SideDefense(
                EnumFacing facing,
                List<BlockPos> positions,
                List<BlockPos> openSlots,
                List<String> blockNames,
                int layers,
                int totalStrength,
                float breakSeconds,
                boolean exposed,
                boolean weak
        ) {
            this.facing = facing;
            this.positions = Collections.unmodifiableList(new ArrayList<>(positions));
            this.openSlots = Collections.unmodifiableList(new ArrayList<>(openSlots));
            this.blockNames = Collections.unmodifiableList(new ArrayList<>(blockNames));
            this.layers = layers;
            this.totalStrength = totalStrength;
            this.breakSeconds = breakSeconds;
            this.exposed = exposed;
            this.weak = weak;
        }
    }

    public static final class DefenseSummary {
        public final List<String> uniqueBlocks;
        public final List<BlockCountEntry> iconEntries;
        public final Map<EnumFacing, SideDefense> sides;
        public final List<EnumFacing> exposedSides;
        public final List<EnumFacing> weakSides;
        public final float minBreakSeconds;

        public DefenseSummary(
                List<String> uniqueBlocks,
                List<BlockCountEntry> iconEntries,
                Map<EnumFacing, SideDefense> sides,
                List<EnumFacing> exposedSides,
                List<EnumFacing> weakSides,
                float minBreakSeconds
        ) {
            this.uniqueBlocks = Collections.unmodifiableList(new ArrayList<>(uniqueBlocks));
            this.iconEntries = Collections.unmodifiableList(new ArrayList<>(iconEntries));
            this.sides = Collections.unmodifiableMap(new LinkedHashMap<>(sides));
            this.exposedSides = Collections.unmodifiableList(new ArrayList<>(exposedSides));
            this.weakSides = Collections.unmodifiableList(new ArrayList<>(weakSides));
            this.minBreakSeconds = minBreakSeconds;
        }
    }

    private static final class RawSide {
        final EnumFacing facing;
        final List<BlockPos> weakestPositions = new ArrayList<>();
        final List<BlockPos> allPositions = new ArrayList<>();
        final List<BlockPos> openSlots = new ArrayList<>();
        final Set<String> blockNames = new LinkedHashSet<>();
        int minLayers = Integer.MAX_VALUE;
        int minStrength = Integer.MAX_VALUE;
        float minBreakSeconds = Float.MAX_VALUE;

        RawSide(EnumFacing facing) {
            this.facing = facing;
        }
    }

    private static final class CachedDefense {
        final BlockPos footPos;
        final int toolHash;
        final DefenseSummary summary;
        final long timestamp;

        CachedDefense(BlockPos footPos, int toolHash, DefenseSummary summary, long timestamp) {
            this.footPos = footPos;
            this.toolHash = toolHash;
            this.summary = summary;
            this.timestamp = timestamp;
        }
    }

    private static final class PendingTag {
        final double x;
        final double y;
        final double z;
        final DefenseSummary summary;

        PendingTag(double x, double y, double z, DefenseSummary summary) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.summary = summary;
        }
    }

    public static DefenseSummary analyzeDefense(BlockPos headPos, BlockPos footPos, BlockSampler sampler) {
        return analyzeDefense(headPos, footPos, sampler, ToolProfile.defaultHand());
    }

    public static DefenseSummary analyzeDefense(BlockPos headPos, BlockPos footPos, BlockSampler sampler, ToolProfile tools) {
        if (headPos == null || footPos == null || sampler == null) {
            return new DefenseSummary(
                    Collections.<String>emptyList(),
                    Collections.<BlockCountEntry>emptyList(),
                    Collections.<EnumFacing, SideDefense>emptyMap(),
                    Collections.<EnumFacing>emptyList(),
                    Collections.<EnumFacing>emptyList(),
                    0.0F
            );
        }
        ToolProfile safeTools = tools != null ? tools : ToolProfile.defaultHand();

        Map<String, BlockCountEntry> iconMap = new LinkedHashMap<>();
        List<RawSide> rawSides = new ArrayList<>(DEFENSE_FACINGS.length);
        float maxBreakSeconds = 0.0F;
        float globalMinBreak = Float.MAX_VALUE;

        for (EnumFacing dir : DEFENSE_FACINGS) {
            RawSide raw = new RawSide(dir);
            List<BlockPos> outwardFaces = new ArrayList<>(2);
            if (!headPos.offset(dir).equals(footPos)) {
                outwardFaces.add(headPos);
            }
            if (!footPos.equals(headPos) && !footPos.offset(dir).equals(headPos)) {
                outwardFaces.add(footPos);
            }

            for (BlockPos origin : outwardFaces) {
                int consecutiveAir = 0;
                int faceLayers = 0;
                int faceStrength = 0;
                float faceBreakSec = 0.0F;
                List<BlockPos> rayPositions = new ArrayList<>();

                for (int step = 1; step <= MAX_RAY_STEPS; step++) {
                    BlockPos samplePos = origin.offset(dir, step);
                    BlockInfo info = sampler.sample(samplePos.getX(), samplePos.getY(), samplePos.getZ());
                    if (info == null || info.air) {
                        consecutiveAir++;
                        if (consecutiveAir >= AIR_BREAK_THRESHOLD) {
                            break;
                        }
                    } else {
                        // Ignore flat natural ground extending past the bed horizontally (e.g. grass/dirt floor).
                        if (step >= 2 && dir != EnumFacing.UP && info.naturalTerrain) {
                            BlockInfo above = sampler.sample(samplePos.getX(), samplePos.getY() + 1, samplePos.getZ());
                            if (above == null || above.air) {
                                break;
                            }
                        }
                        consecutiveAir = 0;
                        faceLayers++;
                        faceStrength += info.strength;
                        faceBreakSec += safeTools.estimateBreakSeconds(info);
                        rayPositions.add(samplePos);
                        raw.allPositions.add(samplePos);
                        raw.blockNames.add(info.name);
                        BlockCountEntry entry = iconMap.get(info.name);
                        if (entry == null) {
                            iconMap.put(info.name, new BlockCountEntry(info.name, info.block, info.meta, info.colorRgb));
                        } else {
                            entry.count++;
                        }
                    }
                }

                if (faceLayers == 0) {
                    raw.openSlots.add(origin.offset(dir));
                }
                // Track strongest individual ray so even a single fortified block (e.g. 1 obsidian
                // on one face of a bed side) reveals weaker wood faces/sides as weak entry points.
                maxBreakSeconds = Math.max(maxBreakSeconds, faceBreakSec);
                if (faceBreakSec < raw.minBreakSeconds
                        || (Math.abs(faceBreakSec - raw.minBreakSeconds) < 0.001F && faceLayers < raw.minLayers)) {
                    raw.minBreakSeconds = faceBreakSec;
                    raw.minLayers = faceLayers;
                    raw.minStrength = faceStrength;
                    raw.weakestPositions.clear();
                    raw.weakestPositions.addAll(rayPositions);
                }
            }

            if (raw.minLayers == Integer.MAX_VALUE) {
                raw.minLayers = 0;
                raw.minStrength = 0;
                raw.minBreakSeconds = 0.0F;
            }
            globalMinBreak = Math.min(globalMinBreak, raw.minBreakSeconds);
            rawSides.add(raw);
        }

        Map<EnumFacing, SideDefense> sides = new LinkedHashMap<>();
        List<EnumFacing> exposedSides = new ArrayList<>();
        List<EnumFacing> weakSides = new ArrayList<>();

        for (RawSide raw : rawSides) {
            boolean exposed = raw.minLayers == 0;
            // Weak side factor: actual estimated break time considering layer count, block hardness, AND player tools.
            boolean significantlyFaster = maxBreakSeconds > 0.0F
                    && (maxBreakSeconds - raw.minBreakSeconds >= 0.25F)
                    && (raw.minBreakSeconds <= maxBreakSeconds * 0.65F);
            boolean weak = !exposed && significantlyFaster;

            SideDefense side = new SideDefense(
                    raw.facing,
                    raw.weakestPositions,
                    raw.openSlots,
                    new ArrayList<>(raw.blockNames),
                    raw.minLayers,
                    raw.minStrength,
                    raw.minBreakSeconds,
                    exposed,
                    weak
            );
            sides.put(raw.facing, side);
            if (exposed) {
                exposedSides.add(raw.facing);
            } else if (weak) {
                weakSides.add(raw.facing);
            }
        }

        if (globalMinBreak == Float.MAX_VALUE) {
            globalMinBreak = 0.0F;
        }
        return new DefenseSummary(
                new ArrayList<>(iconMap.keySet()),
                new ArrayList<>(iconMap.values()),
                sides,
                exposedSides,
                weakSides,
                globalMinBreak
        );
    }

    private DefenseSummary getDefenseSummary(BlockPos headPos, BlockPos footPos, ToolProfile tools) {
        long now = System.currentTimeMillis();
        int toolHash = tools.signatureHash();
        CachedDefense cached = this.defenseCache.get(headPos);
        if (cached != null
                && now - cached.timestamp < DEFENSE_CACHE_TTL_MS
                && footPos.equals(cached.footPos)
                && cached.toolHash == toolHash) {
            return cached.summary;
        }
        BlockSampler sampler = (x, y, z) -> {
            if (y < 0 || y > 255 || mc.theWorld == null) {
                return BlockInfo.air();
            }
            BlockPos pos = new BlockPos(x, y, z);
            IBlockState blockState = mc.theWorld.getBlockState(pos);
            return BlockInfo.fromState(blockState, mc.theWorld, pos);
        };
        DefenseSummary summary = analyzeDefense(headPos, footPos, sampler, tools);
        this.defenseCache.put(headPos, new CachedDefense(footPos, toolHash, summary, now));
        return summary;
    }

    private int getColor() {
        switch (this.color.getValue()) {
            case 0:
                return this.customColor.getValue();
            case 1:
                Module hud = Myau.moduleManager != null ? Myau.moduleManager.modules.get(HUD.class) : null;
                return hud instanceof HUD ? ((HUD) hud).getColor(System.currentTimeMillis()) : -1;
            default:
                return -1;
        }
    }

    private static void drawFilledBoxAlpha(AxisAlignedBB aabb, int red, int green, int blue, int alpha) {
        if (alpha <= 0) {
            return;
        }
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

    private static void drawBlockHighlight(
            BlockPos pos,
            double renderPosX,
            double renderPosY,
            double renderPosZ,
            int r,
            int g,
            int b,
            int fillAlpha,
            int outlineAlpha,
            float lineWidth
    ) {
        double inset = 0.005;
        AxisAlignedBB box = new AxisAlignedBB(
                pos.getX() + inset,
                pos.getY() + inset,
                pos.getZ() + inset,
                pos.getX() + 1.0 - inset,
                pos.getY() + 1.0 - inset,
                pos.getZ() + 1.0 - inset
        ).offset(-renderPosX, -renderPosY, -renderPosZ);
        drawFilledBoxAlpha(box, r, g, b, fillAlpha);
        RenderUtil.drawBoundingBox(box, r, g, b, outlineAlpha, lineWidth);
    }

    private static String facingGlyph(EnumFacing facing) {
        switch (facing) {
            case UP:
                return "T";
            case NORTH:
                return "N";
            case SOUTH:
                return "S";
            case EAST:
                return "E";
            case WEST:
                return "W";
            default:
                return "?";
        }
    }

    private static String formatSeconds(float sec) {
        if (sec <= 0.01F) {
            return "0s";
        }
        if (sec >= 99.0F) {
            return "99s+";
        }
        return String.format(Locale.US, "%.1fs", sec);
    }

    private void drawDefenseTag(PendingTag tag, double renderPosX, double renderPosY, double renderPosZ, boolean showSideStatus) {
        if (mc.fontRendererObj == null || mc.getRenderManager() == null) {
            return;
        }
        DefenseSummary summary = tag.summary;
        List<BlockCountEntry> entries = summary.iconEntries;
        boolean exposedAny = showSideStatus && !summary.exposedSides.isEmpty();
        boolean weakAny = showSideStatus && !summary.weakSides.isEmpty();

        float iconSize = 16.0F;
        float iconGap = 3.0F;
        float padX = 6.0F;
        float padY = 4.0F;

        float iconsWidth = entries.isEmpty() ? 18.0F : (entries.size() * iconSize + (entries.size() - 1) * iconGap);

        List<EnumFacing> badges = new ArrayList<>();
        if (showSideStatus) {
            badges.addAll(summary.exposedSides);
            badges.addAll(summary.weakSides);
        }
        float badgeSize = 11.0F;
        float badgeGap = 2.0F;
        float badgesWidth = badges.isEmpty() ? 0.0F : (badges.size() * badgeSize + (badges.size() - 1) * badgeGap);

        String timeLabel = summary.minBreakSeconds <= 0.01F ? "OPEN" : formatSeconds(summary.minBreakSeconds);
        float timeWidth = mc.fontRendererObj.getStringWidth(timeLabel) * 0.78F;

        boolean hasSecondRow = showSideStatus && (!badges.isEmpty() || summary.minBreakSeconds > 0.01F);
        float row2W = badgesWidth + (badgesWidth > 0.0F ? 5.0F : 0.0F) + timeWidth;
        float innerW = Math.max(iconsWidth, hasSecondRow ? row2W : 0.0F);
        float totalW = innerW + padX * 2.0F;
        float totalH = padY * 2.0F + iconSize + (hasSecondRow ? 14.0F : 0.0F);

        int accent = MinimalTheme.resolveTargetAccent();
        int borderCol = exposedAny
                ? 0xE6FF4D4F
                : weakAny ? 0xE6FFB020 : MinimalTheme.withAlpha(accent, 0.75F);

        Entity viewEntity = mc.getRenderViewEntity();
        double distance = viewEntity != null ? viewEntity.getDistance(tag.x, tag.y, tag.z) : 10.0;
        float scale = (float) Math.max(0.022, Math.min(0.068, 0.018 + distance * 0.0014));
        float flip = mc.gameSettings.thirdPersonView == 2 ? -1.0F : 1.0F;

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(tag.x - renderPosX, tag.y - renderPosY, tag.z - renderPosZ);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(mc.getRenderManager().playerViewX * flip, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(-scale, -scale, scale);

            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.disableCull();

            float left = -totalW * 0.5F;
            float top = -totalH * 0.5F;
            MinimalRenderer.drawRoundedRectBorder(left, top, totalW, totalH, 6.0F, 1.0F, 0xCC101017, borderCol);

            // Row 1: real Minecraft block icons with compact count badges.
            float row1X = -iconsWidth * 0.5F;
            float row1Y = top + padY;
            if (entries.isEmpty()) {
                // Exposed shield-break warning icon.
                MinimalRenderer.drawCircle(0.0F, row1Y + iconSize * 0.5F, 6.5F, 0x55FF4D4F);
                MinimalRenderer.drawCircleOutline(0.0F, row1Y + iconSize * 0.5F, 6.5F, 1.2F, 0xFFFF4D4F);
                MinimalRenderer.drawLine(-3.0F, row1Y + 5.0F, 3.0F, row1Y + 11.0F, 1.4F, 0xFFFF4D4F);
                MinimalRenderer.drawLine(3.0F, row1Y + 5.0F, -3.0F, row1Y + 11.0F, 1.4F, 0xFFFF4D4F);
            } else {
                RenderHelper.enableGUIStandardItemLighting();
                GlStateManager.enableTexture2D();
                GlStateManager.enableBlend();
                GlStateManager.enableAlpha();
                GlStateManager.enableRescaleNormal();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                float curX = row1X;
                for (BlockCountEntry entry : entries) {
                    ItemStack stack = resolveIconStack(entry.block, entry.meta);
                    if (stack != null && mc.getRenderItem() != null) {
                        mc.getRenderItem().renderItemIntoGUI(stack, Math.round(curX), Math.round(row1Y));
                    } else {
                        MinimalRenderer.drawRoundedRect(curX + 2.0F, row1Y + 2.0F, 12.0F, 12.0F, 3.0F, 0xFF000000 | entry.colorRgb);
                    }
                    if (entry.count > 1) {
                        String cnt = String.valueOf(entry.count);
                        GlStateManager.pushMatrix();
                        GlStateManager.translate(curX + iconSize - 1.0F, row1Y + iconSize - 5.5F, 200.0F);
                        GlStateManager.scale(0.68F, 0.68F, 1.0F);
                        mc.fontRendererObj.drawStringWithShadow(cnt, -mc.fontRendererObj.getStringWidth(cnt), 0, 0xFFF0F0F5);
                        GlStateManager.popMatrix();
                    }
                    curX += iconSize + iconGap;
                }
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                GlStateManager.depthMask(false);
            }

            // Row 2: compact side threat chips + fastest estimated break time.
            if (hasSecondRow) {
                float curX = -row2W * 0.5F;
                float row2Y = row1Y + iconSize + 3.0F;
                for (EnumFacing f : summary.exposedSides) {
                    MinimalRenderer.drawRoundedRect(curX, row2Y, badgeSize, badgeSize, 3.0F, 0xD9FF4D4F);
                    String g = facingGlyph(f);
                    drawTinyCenteredText(g, curX + badgeSize * 0.5F, row2Y + 2.5F, 0.72F, 0xFFFFFFFF);
                    curX += badgeSize + badgeGap;
                }
                for (EnumFacing f : summary.weakSides) {
                    MinimalRenderer.drawRoundedRect(curX, row2Y, badgeSize, badgeSize, 3.0F, 0xD9FFB020);
                    String g = facingGlyph(f);
                    drawTinyCenteredText(g, curX + badgeSize * 0.5F, row2Y + 2.5F, 0.72F, 0xFF101017);
                    curX += badgeSize + badgeGap;
                }
                if (!badges.isEmpty()) {
                    curX += 3.0F;
                }
                int timeColor = exposedAny ? 0xFFFF6B6B : (weakAny ? 0xFFFFC14D : 0xFFB8B8C8);
                GlStateManager.pushMatrix();
                GlStateManager.translate(curX, row2Y + 2.4F, 0.0F);
                GlStateManager.scale(0.78F, 0.78F, 1.0F);
                GlStateManager.enableTexture2D();
                GlStateManager.enableAlpha();
                mc.fontRendererObj.drawStringWithShadow(timeLabel, 0.0F, 0.0F, timeColor);
                GlStateManager.popMatrix();
            }
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.enableDepth();
            GlStateManager.enableAlpha();
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.resetColor();
            GlStateManager.popMatrix();
        }
    }

    private void drawTinyCenteredText(String text, float cx, float y, float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, y, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        float w = mc.fontRendererObj.getStringWidth(text);
        mc.fontRendererObj.drawString(text, -w * 0.5F, 0.0F, color, false);
        GlStateManager.popMatrix();
    }

    public BedESP() {
        super("BedESP", false, false, "Highlights beds within 30 blocks with icons and tool-aware weak-side analysis.");
        this.customColor = new ColorProperty("Custom Color", (int) 8085714755840333141L, () -> this.color.getValue() == 0);
        this.opacity = new PercentProperty("Opacity", 25);
        this.outline = new BooleanProperty("Outline", false);
    }

    public double getHeight() {
        return this.mode.getValue() == 1 ? 1.0 : 0.5625;
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!this.isEnabled() || mc.theWorld == null || mc.getRenderManager() == null) {
            return;
        }
        Entity viewEntity = mc.getRenderViewEntity();
        double renderPosX = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
        double renderPosY = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
        double renderPosZ = ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
        int bedAlpha = Math.max(0, Math.min(255, Math.round(this.opacity.getValue() * 2.55F)));
        boolean showDefense = this.defenseBlocks.getValue();
        boolean showWeak = showDefense && this.highlightWeakSide.getValue();
        ToolProfile tools = showDefense ? ToolProfile.fromPlayer() : null;
        List<PendingTag> pendingTags = showDefense ? new ArrayList<>() : null;

        RenderUtil.enableRenderState();
        try {
            for (BlockPos blockPos : this.beds) {
                IBlockState state = mc.theWorld.getBlockState(blockPos);
                if (state.getBlock() instanceof BlockBed && state.getValue(BlockBed.PART) == EnumPartType.HEAD) {
                    BlockPos opposite = blockPos.offset(state.getValue(BlockBed.FACING).getOpposite());
                    IBlockState oppositeState = mc.theWorld.getBlockState(opposite);
                    if (oppositeState.getBlock() instanceof BlockBed && oppositeState.getValue(BlockBed.PART) == EnumPartType.FOOT) {
                        double centerX = (blockPos.getX() + opposite.getX()) / 2.0 + 0.5;
                        double centerY = Math.max(blockPos.getY(), opposite.getY()) + this.getHeight() * 0.5;
                        double centerZ = (blockPos.getZ() + opposite.getZ()) / 2.0 + 0.5;

                        // Strictly restrict BedESP rendering to beds within a 30-block radius.
                        if (viewEntity != null && viewEntity.getDistanceSq(centerX, centerY, centerZ) > MAX_BED_RADIUS_SQ) {
                            continue;
                        }

                        AxisAlignedBB aabb = new AxisAlignedBB(
                                Math.min(blockPos.getX(), opposite.getX()),
                                blockPos.getY(),
                                Math.min(blockPos.getZ(), opposite.getZ()),
                                Math.max((double) blockPos.getX() + 1.0, (double) opposite.getX() + 1.0),
                                (double) blockPos.getY() + this.getHeight(),
                                Math.max((double) blockPos.getZ() + 1.0, (double) opposite.getZ() + 1.0)
                        ).offset(-renderPosX, -renderPosY, -renderPosZ);

                        int bedColor = this.getColor();
                        int r = (bedColor >> 16) & 0xFF;
                        int g = (bedColor >> 8) & 0xFF;
                        int b = bedColor & 0xFF;
                        if (this.outline.getValue()) {
                            RenderUtil.drawBoundingBox(aabb, r, g, b, 255, 1.5F);
                        }
                        if (bedAlpha > 0) {
                            drawFilledBoxAlpha(aabb, r, g, b, bedAlpha);
                        }

                        if (showDefense) {
                            DefenseSummary summary = this.getDefenseSummary(blockPos, opposite, tools);
                            if (showWeak) {
                                Set<BlockPos> drawnExposed = new LinkedHashSet<>();
                                Set<BlockPos> drawnWeak = new LinkedHashSet<>();
                                for (SideDefense side : summary.sides.values()) {
                                    if (side.exposed) {
                                        for (BlockPos openPos : side.openSlots) {
                                            if (drawnExposed.add(openPos)) {
                                                drawBlockHighlight(openPos, renderPosX, renderPosY, renderPosZ, 255, 77, 79, 55, 220, 1.8F);
                                            }
                                        }
                                    } else if (side.weak) {
                                        for (BlockPos weakPos : side.positions) {
                                            if (drawnWeak.add(weakPos)) {
                                                drawBlockHighlight(weakPos, renderPosX, renderPosY, renderPosZ, 255, 176, 32, 60, 220, 1.5F);
                                            }
                                        }
                                    }
                                }
                            }
                            pendingTags.add(new PendingTag(centerX, Math.max(blockPos.getY(), opposite.getY()) + this.getHeight() + 0.65, centerZ, summary));
                        }
                    }
                } else {
                    this.beds.remove(blockPos);
                    this.defenseCache.remove(blockPos);
                }
            }
        } finally {
            RenderUtil.disableRenderState();
            GlStateManager.resetColor();
        }

        if (pendingTags != null) {
            for (PendingTag tag : pendingTags) {
                this.drawDefenseTag(tag, renderPosX, renderPosY, renderPosZ, showWeak);
            }
        }
    }

    @Override
    public void onEnabled() {
        this.beds.clear();
        this.defenseCache.clear();
        if (mc.theWorld != null && mc.thePlayer != null && mc.renderGlobal != null) {
            mc.renderGlobal.loadRenderers();
        }
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        this.beds.clear();
        this.defenseCache.clear();
    }

    private static ItemStack resolveIconStack(Block block, int meta) {
        if (block == null) {
            return null;
        }
        int m = Math.max(0, meta);
        if (block == Blocks.obsidian) return new ItemStack(Blocks.obsidian, 1, 0);
        if (block == Blocks.end_stone) return new ItemStack(Blocks.end_stone, 1, 0);
        if (block == Blocks.glass) return new ItemStack(Blocks.glass, 1, 0);
        if (block == Blocks.stained_glass) return new ItemStack(Blocks.stained_glass, 1, m & 15);
        if (block == Blocks.stained_glass_pane) return new ItemStack(Blocks.stained_glass_pane, 1, m & 15);
        if (block == Blocks.glass_pane) return new ItemStack(Blocks.glass_pane, 1, 0);
        if (block == Blocks.log) return new ItemStack(Blocks.log, 1, m & 3);
        if (block == Blocks.log2) return new ItemStack(Blocks.log2, 1, m & 1);
        if (block == Blocks.planks) return new ItemStack(Blocks.planks, 1, Math.min(5, m));
        if (block == Blocks.wool) return new ItemStack(Blocks.wool, 1, m & 15);
        if (block == Blocks.stained_hardened_clay) return new ItemStack(Blocks.stained_hardened_clay, 1, m & 15);
        if (block == Blocks.hardened_clay) return new ItemStack(Blocks.hardened_clay, 1, 0);
        if (block == Blocks.wooden_slab) return new ItemStack(Blocks.wooden_slab, 1, Math.min(5, m & 7));
        if (block == Blocks.stone_slab) return new ItemStack(Blocks.stone_slab, 1, m & 7);
        if (block == Blocks.bed) return new ItemStack(net.minecraft.init.Items.bed, 1, 0);
        if (block == Blocks.cake) return new ItemStack(net.minecraft.init.Items.cake, 1, 0);

        Item item = Item.getItemFromBlock(block);
        if (item == null) {
            return null;
        }
        int safeMeta = 0;
        if (item.getHasSubtypes()) {
            try {
                safeMeta = Math.max(0, block.damageDropped(block.getStateFromMeta(m)));
            } catch (Throwable ignored) {
                safeMeta = 0;
            }
        }
        return new ItemStack(item, 1, safeMeta);
    }

    @Override
    public void onDisabled() {
        this.beds.clear();
        this.defenseCache.clear();
    }
}
