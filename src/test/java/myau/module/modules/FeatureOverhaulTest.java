package myau.module.modules;

import com.google.gson.JsonObject;
import myau.Myau;
import myau.module.Module;
import myau.module.ModuleCatalog;
import myau.module.ModuleManager;
import myau.property.Property;
import myau.property.PropertyDescriptions;
import myau.property.PropertyManager;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ItemSelectorProperty;
import myau.property.properties.ModeProperty;
import myau.test.MinecraftTestEnvironment;
import myau.ui.impl.clickgui.minimal.MinimalClickGui;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import org.junit.BeforeClass;
import org.junit.Test;

import java.awt.Color;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Headless JUnit tests verifying feature overhaul invariants and legacy config compatibility. */
public class FeatureOverhaulTest {
    @BeforeClass
    public static void initMinecraft() throws Exception {
        MinecraftTestEnvironment.minecraft();
    }

    @Test
    public void renderFixesIsAlwaysEnabledAndHidden() {
        RenderFixes renderFixes = new RenderFixes();
        assertTrue(renderFixes.isEnabled());
        assertTrue(renderFixes.isHidden());
        assertTrue(renderFixes.isHiddenFromGui());

        renderFixes.setEnabled(false);
        assertTrue(renderFixes.isEnabled());
        assertFalse(renderFixes.toggle());
        assertTrue(renderFixes.isEnabled());

        renderFixes.setHidden(false);
        assertTrue(renderFixes.isHidden());
        assertTrue(renderFixes.isHiddenFromGui());
    }

    @Test
    public void hudUiScaleSupportsAutoAndManualModes() {
        Myau.moduleManager = new ModuleManager();
        HUD hud = new HUD();
        Myau.moduleManager.modules.put(HUD.class, hud);

        hud.uiScaleMode.setValue(0);
        hud.manualScale.setValue(1.5F);
        assertEquals(1.0F, HUD.getUiScale(null), 0.001F);

        hud.uiScaleMode.setValue(1);
        assertEquals(1.5F, HUD.getUiScale(null), 0.001F);

        hud.manualScale.setValue(0.75F);
        assertEquals(0.75F, HUD.getUiScale(null), 0.001F);
    }

    @Test
    public void indicatorsResolveStaticAndDynamicDistanceColors() {
        Indicators indicators = new Indicators();

        indicators.colorMode.setValue(0);
        indicators.staticColor.setValue(0x123456);
        assertEquals(new Color(0x123456), indicators.resolveColor(5.0));
        assertEquals(new Color(0x123456), indicators.resolveColor(50.0));

        indicators.colorMode.setValue(1);
        assertEquals(new Color(0xFF4B4B), indicators.resolveColor(15.0));
        assertEquals(new Color(0xFF4B4B), indicators.resolveColor(5.0));
        assertEquals(new Color(0xFFD84D), indicators.resolveColor(15.1));
        assertEquals(new Color(0xFFD84D), indicators.resolveColor(30.0));
        assertEquals(new Color(0x52E06B), indicators.resolveColor(30.1));
        assertEquals(new Color(0x52E06B), indicators.resolveColor(60.0));
    }

    @Test
    public void damageTagsRespectTargetTogglesAndFormatDeltas() {
        assertTrue(DamageTags.shouldTrack(true, true, false));
        assertFalse(DamageTags.shouldTrack(false, true, false));
        assertTrue(DamageTags.shouldTrack(false, false, true));
        assertFalse(DamageTags.shouldTrack(true, false, true));

        assertEquals("0", DamageTags.formatDamageDelta(0.01F));
        assertEquals("-4", DamageTags.formatDamageDelta(-4.0F));
        assertEquals("+2", DamageTags.formatDamageDelta(2.0F));
        assertEquals("-3.5", DamageTags.formatDamageDelta(-3.5F));
        assertEquals("+1.5", DamageTags.formatDamageDelta(1.5F));
    }

    @Test
    public void saturationComputesShankFillsAndFoodPreviews() {
        assertEquals(1.0F, Saturation.computeShankFill(5.0F, 0), 0.001F);
        assertEquals(1.0F, Saturation.computeShankFill(5.0F, 1), 0.001F);
        assertEquals(0.5F, Saturation.computeShankFill(5.0F, 2), 0.001F);
        assertEquals(0.0F, Saturation.computeShankFill(5.0F, 3), 0.001F);
        assertEquals(0.0F, Saturation.computeShankFill(5.0F, -1), 0.001F);
        assertEquals(0.0F, Saturation.computeShankFill(5.0F, 10), 0.001F);

        // Steak-like food: +8 hunger, 0.8 modifier => +12.8 saturation, capped by new food level.
        assertEquals(18.0F, Saturation.computePreviewSaturation(10, 6.0F, 8, 0.8F), 0.001F);
        // Full bar capped at 20.0.
        assertEquals(20.0F, Saturation.computePreviewSaturation(18, 12.0F, 8, 0.8F), 0.001F);
    }

    @Test
    public void itemEspExtractsVibrantColorAndItemSelectorRoundTripsJson() {
        int transparent = 0x00FF0000;
        int darkOutline = 0xFF101010;
        int vibrantEmerald = 0xFF20E060;
        Color dominant = ItemESP.computeDominantColor(new int[]{transparent, darkOutline, vibrantEmerald, vibrantEmerald});
        assertTrue("Expected green channel to dominate: " + dominant, dominant.getGreen() > dominant.getRed() + 80);
        assertTrue("Expected green channel to dominate blue: " + dominant, dominant.getGreen() > dominant.getBlue() + 80);

        ItemSelectorProperty original = new ItemSelectorProperty("Items");
        original.setItemEnabled("emerald", false);
        original.setItemEnabled("golden_apple", true);
        original.setItemCustomColor("diamond", 0xAA33CC);

        JsonObject json = new JsonObject();
        original.write(json);

        ItemSelectorProperty loaded = new ItemSelectorProperty("Items");
        assertTrue(loaded.read(json));
        assertFalse(loaded.matchRegistryName("emerald").enabled);
        assertTrue(loaded.matchRegistryName("golden_apple").enabled);
        ItemSelectorProperty.ItemEntry diamond = loaded.matchRegistryName("diamond");
        assertFalse(diamond.autoColor);
        assertEquals(0xAA33CC, diamond.customColor);
    }

    @Test
    public void playerEspExposesMergedModesTracersAndHealthBar() {
        PlayerESP esp = new PlayerESP();
        assertArrayEquals(new String[]{"3D", "2D"}, esp.mode.getModes());
        assertNotNull(esp.tracers);
        assertNotNull(esp.healthBar);
        assertTrue(esp.mode.parseString("2D"));
        assertEquals("2D", esp.mode.getModeString());
        assertTrue(esp.mode.parseString("3D"));
        assertEquals("3D", esp.mode.getModeString());
    }

    @Test
    public void propertyAndModeNormalizationAcceptLegacyAndTitleCaseStrings() {
        Module dummy = mock(Module.class);
        PropertyManager pm = new PropertyManager();
        ModeProperty mode = new ModeProperty("Horizontal Mode", 0, new String[]{"Legit Fast", "W-Tap"});
        pm.properties.put(dummy, new ArrayList<>(Collections.singletonList(mode)));

        assertSame(mode, pm.getProperty(dummy, "Horizontal Mode"));
        assertSame(mode, pm.getProperty(dummy, "horizontal-mode"));
        assertSame(mode, pm.getProperty(dummy, "horizontal_mode"));
        assertSame(mode, pm.getProperty(dummy, "HORIZONTALMODE"));

        assertTrue(mode.parseString("LEGIT_FAST"));
        assertEquals("Legit Fast", mode.getModeString());
        assertTrue(mode.parseString("w_tap"));
        assertEquals("W-Tap", mode.getModeString());
        assertTrue(mode.parseString("Legit Fast"));
        assertEquals("Legit Fast", mode.getModeString());
        assertFalse(mode.parseString("Nonexistent"));
    }

    @Test
    public void clickAssistUsesUnifiedNameSeparateSettingsAndEvaluatesChances() {
        ClickAssist clickAssist = new ClickAssist();
        assertEquals("Click Assist", clickAssist.getName());

        assertEquals("Left Click", clickAssist.leftClick.getName());
        assertEquals("Left Chance", clickAssist.chanceLeft.getName());
        assertEquals("Weapon Only", clickAssist.weaponOnly.getName());
        assertEquals("Only While Targeting", clickAssist.onlyWhileTargeting.getName());
        assertEquals("Above 5 CPS Left", clickAssist.aboveCPSLeft.getName());
        assertEquals("Right Click", clickAssist.rightClick.getName());
        assertEquals("Right Chance", clickAssist.chanceRight.getName());
        assertEquals("Blocks Only", clickAssist.blocksOnly.getName());
        assertEquals("Above 5 CPS Right", clickAssist.aboveCPSRight.getName());
        assertEquals("Disable In Creative", clickAssist.disableInCreative.getName());

        assertTrue(ClickAssist.evaluateLeftAssist(true, 100.0F, false, 0, true, true, true, true, 0.99));
        assertTrue(ClickAssist.evaluateLeftAssist(true, 50.0F, true, 6, true, true, false, false, 0.49));
        assertFalse(ClickAssist.evaluateLeftAssist(true, 50.0F, true, 5, true, true, false, false, 0.1));
        assertFalse(ClickAssist.evaluateLeftAssist(true, 100.0F, false, 10, true, false, false, false, 0.0));
        assertFalse(ClickAssist.evaluateLeftAssist(true, 100.0F, false, 10, false, false, true, false, 0.0));
        assertFalse(ClickAssist.evaluateLeftAssist(false, 100.0F, false, 10, false, true, false, true, 0.0));
        assertFalse(ClickAssist.evaluateLeftAssist(true, 0.0F, false, 10, false, true, false, true, 0.0));
        assertFalse(ClickAssist.evaluateLeftAssist(true, 50.0F, false, 10, false, true, false, true, 0.50));

        assertTrue(ClickAssist.evaluateRightAssist(true, 100.0F, false, 0, true, true, 0.99));
        assertTrue(ClickAssist.evaluateRightAssist(true, 60.0F, true, 6, true, true, 0.59));
        assertFalse(ClickAssist.evaluateRightAssist(true, 60.0F, true, 5, true, true, 0.1));
        assertFalse(ClickAssist.evaluateRightAssist(true, 100.0F, false, 10, true, false, 0.0));
        assertFalse(ClickAssist.evaluateRightAssist(false, 100.0F, false, 10, false, true, 0.0));
        assertFalse(ClickAssist.evaluateRightAssist(true, 60.0F, false, 10, false, true, 0.60));
    }

    @Test
    public void jump45EnablesIndicatorByDefaultWithConfigurableSettings() {
        Jump45 jump45 = new Jump45();
        assertTrue(jump45.indicator.getValue());
        assertEquals("[jump45]", jump45.indicatorText.getValue());
        assertNotNull(jump45.yOffset);
        assertNotNull(jump45.colorMode);
        assertArrayEquals(new String[]{"HUD", "Custom"}, jump45.colorMode.getModes());
        assertNotNull(jump45.customColor);
        assertNotNull(jump45.shadow);
    }

    @Test
    public void freecamDefaultsAutoToggleOnAndChecksRange() {
        Freecam freecam = new Freecam();
        assertTrue(freecam.autoToggle.getValue());
        assertTrue(Freecam.isPlayerWithinAutoToggleRange(0.0));
        assertTrue(Freecam.isPlayerWithinAutoToggleRange(15.0));
        assertFalse(Freecam.isPlayerWithinAutoToggleRange(15.1));
        assertFalse(Freecam.isPlayerWithinAutoToggleRange(-0.1));
        assertFalse(freecam.isActive());
    }

    @Test
    public void delayRemoverEnablesLeftAndRightClickTogglesByDefault() {
        DelayRemover delayRemover = new DelayRemover();
        assertNotNull(delayRemover.leftClick);
        assertNotNull(delayRemover.rightClick);
        assertTrue(delayRemover.leftClick.getValue());
        assertTrue(delayRemover.rightClick.getValue());
    }

    @Test
    public void bedEspReplacesObsidianAndAnalyzesDefenseLayersCorrectly() throws Exception {
        BedESP bedEsp = new BedESP();
        for (Field field : BedESP.class.getDeclaredFields()) {
            assertNotEquals("obsidian", field.getName().toLowerCase());
            if (Property.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                Property<?> prop = (Property<?>) field.get(bedEsp);
                if (prop != null && prop.getName() != null) {
                    assertFalse("Unexpected obsidian property: " + prop.getName(),
                            prop.getName().toLowerCase().contains("obsidian"));
                }
            }
        }
        assertNotNull(bedEsp.defenseBlocks);
        assertTrue(bedEsp.defenseBlocks.getValue());
        assertNotNull(bedEsp.highlightWeakSide);
        assertTrue(bedEsp.highlightWeakSide.getValue());

        BlockPos head = new BlockPos(0, 64, 0);
        BlockPos foot = new BlockPos(0, 64, 1);

        // 1. Stop scanning after 3 continuous air blocks (ignore distant block at step 5).
        Map<BlockPos, BedESP.BlockInfo> gap3 = new HashMap<>();
        gap3.put(new BlockPos(0, 65, 0), BedESP.BlockInfo.of("End Stone", 3, 0xE6DF9F));
        gap3.put(new BlockPos(0, 65, 1), BedESP.BlockInfo.of("End Stone", 3, 0xE6DF9F));
        gap3.put(new BlockPos(0, 69, 0), BedESP.BlockInfo.of("Obsidian", 5, 0xAA00AA));
        gap3.put(new BlockPos(0, 69, 1), BedESP.BlockInfo.of("Obsidian", 5, 0xAA00AA));
        BedESP.DefenseSummary gap3Summary = BedESP.analyzeDefense(
                head, foot, (x, y, z) -> gap3.getOrDefault(new BlockPos(x, y, z), BedESP.BlockInfo.air()));
        assertTrue(gap3Summary.uniqueBlocks.contains("End Stone"));
        assertFalse(gap3Summary.uniqueBlocks.contains("Obsidian"));
        assertEquals(1, gap3Summary.sides.get(EnumFacing.UP).layers);

        // 2. Include hollow-shell blocks separated by 1-2 air blocks.
        Map<BlockPos, BedESP.BlockInfo> hollow = new HashMap<>();
        hollow.put(new BlockPos(0, 65, 0), BedESP.BlockInfo.of("Wool", 1, 0xF0F0F0));
        hollow.put(new BlockPos(0, 65, 1), BedESP.BlockInfo.of("Wool", 1, 0xF0F0F0));
        hollow.put(new BlockPos(0, 68, 0), BedESP.BlockInfo.of("Glass", 1, 0x9FE3FF)); // 2 air blocks at y=66,67
        hollow.put(new BlockPos(0, 68, 1), BedESP.BlockInfo.of("Glass", 1, 0x9FE3FF));
        BedESP.DefenseSummary hollowSummary = BedESP.analyzeDefense(
                head, foot, (x, y, z) -> hollow.getOrDefault(new BlockPos(x, y, z), BedESP.BlockInfo.air()));
        assertTrue(hollowSummary.uniqueBlocks.contains("Wool"));
        assertTrue(hollowSummary.uniqueBlocks.contains("Glass"));
        assertEquals(2, hollowSummary.sides.get(EnumFacing.UP).layers);

        // 3. Unique covering blocks, exposed side (0 blocks), and weak side (1 Wool vs 2 End Stone).
        Map<BlockPos, BedESP.BlockInfo> mixed = new HashMap<>();
        BedESP.BlockInfo endStone = BedESP.BlockInfo.of("End Stone", 3, 0xE6DF9F);
        BedESP.BlockInfo wool = BedESP.BlockInfo.of("Wool", 1, 0xF0F0F0);
        // UP: 2 layers End Stone above both head and foot
        mixed.put(new BlockPos(0, 65, 0), endStone);
        mixed.put(new BlockPos(0, 66, 0), endStone);
        mixed.put(new BlockPos(0, 65, 1), endStone);
        mixed.put(new BlockPos(0, 66, 1), endStone);
        // NORTH: 2 layers End Stone from head
        mixed.put(new BlockPos(0, 64, -1), endStone);
        mixed.put(new BlockPos(0, 64, -2), endStone);
        // SOUTH: 2 layers End Stone from foot
        mixed.put(new BlockPos(0, 64, 2), endStone);
        mixed.put(new BlockPos(0, 64, 3), endStone);
        // EAST: 1 layer Wool (weak)
        mixed.put(new BlockPos(1, 64, 0), wool);
        mixed.put(new BlockPos(1, 64, 1), wool);
        // WEST: 0 blocks (exposed)

        BedESP.DefenseSummary mixedSummary = BedESP.analyzeDefense(
                head, foot, (x, y, z) -> mixed.getOrDefault(new BlockPos(x, y, z), BedESP.BlockInfo.air()));
        assertEquals(Arrays.asList("End Stone", "Wool"), mixedSummary.uniqueBlocks);
        assertEquals(Collections.singletonList(EnumFacing.WEST), mixedSummary.exposedSides);
        assertEquals(Collections.singletonList(EnumFacing.EAST), mixedSummary.weakSides);
        assertTrue(mixedSummary.sides.get(EnumFacing.WEST).exposed);
        assertFalse(mixedSummary.sides.get(EnumFacing.WEST).weak);
        assertTrue(mixedSummary.sides.get(EnumFacing.EAST).weak);
        assertFalse(mixedSummary.sides.get(EnumFacing.EAST).exposed);
        assertFalse(mixedSummary.sides.get(EnumFacing.UP).exposed);
        assertFalse(mixedSummary.sides.get(EnumFacing.UP).weak);
        assertFalse(mixedSummary.sides.get(EnumFacing.NORTH).weak);
        assertFalse(mixedSummary.sides.get(EnumFacing.SOUTH).weak);
    }

    @Test
    public void bedEspDetectsWeakSidesWhenOneFaceHasObsidianOverTwoWoodLayers() {
        BlockPos head = new BlockPos(0, 64, 0);
        BlockPos foot = new BlockPos(0, 64, 1);
        BedESP.BlockInfo wood = BedESP.BlockInfo.of("Wood", 2, 0xB8874D);
        BedESP.BlockInfo obsidian = BedESP.BlockInfo.of("Obsidian", 5, 0xAA00AA);

        Map<BlockPos, BedESP.BlockInfo> blocks = new HashMap<>();
        for (EnumFacing dir : new EnumFacing[]{EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST}) {
            for (BlockPos origin : new BlockPos[]{head, foot}) {
                if (origin.offset(dir).equals(origin.equals(head) ? foot : head)) continue;
                blocks.put(origin.offset(dir, 1), wood);
                blocks.put(origin.offset(dir, 2), wood);
            }
        }
        // Replace ONE face's outer wood block on EAST with obsidian
        blocks.put(head.offset(EnumFacing.EAST, 2), obsidian);

        // Multi-tool profile (diamond pick + gold eff pick + diamond axe + shears)
        BedESP.ToolProfile multiTool = new BedESP.ToolProfile(3, 38.0F, 8.0F, 8.0F, 5.0F, 1.0F);
        BedESP.DefenseSummary summary = BedESP.analyzeDefense(
                head, foot, (x, y, z) -> blocks.getOrDefault(new BlockPos(x, y, z), BedESP.BlockInfo.air()), multiTool);

        assertTrue(summary.uniqueBlocks.contains("Wood"));
        assertTrue(summary.uniqueBlocks.contains("Obsidian"));
        assertTrue("Weaker wood sides should be detected when one face has obsidian", !summary.weakSides.isEmpty());
        assertTrue(summary.sides.get(EnumFacing.WEST).weak);
        assertTrue(summary.sides.get(EnumFacing.UP).weak);

        // Single tool profile (iron axe only)
        BedESP.ToolProfile singleTool = new BedESP.ToolProfile(-1, 1.0F, 6.0F, 1.0F, 1.0F);
        BedESP.DefenseSummary singleSummary = BedESP.analyzeDefense(
                head, foot, (x, y, z) -> blocks.getOrDefault(new BlockPos(x, y, z), BedESP.BlockInfo.air()), singleTool);
        assertTrue("Weaker wood sides should also be detected with a single tool", !singleSummary.weakSides.isEmpty());
    }

    @Test
    public void dummyPlayerRecognizesOnlyItsEntityIdAndMapsToMiscTab() {
        DummyPlayer dummyPlayer = new DummyPlayer();
        assertEquals("DummyPlayer", dummyPlayer.getName());

        Entity matching = mock(Entity.class);
        when(matching.getEntityId()).thenReturn(DummyPlayer.DUMMY_ENTITY_ID);
        Entity other = mock(Entity.class);
        when(other.getEntityId()).thenReturn(42);

        assertTrue(DummyPlayer.isDummy(matching));
        assertFalse(DummyPlayer.isDummy(other));
        assertFalse(DummyPlayer.isDummy(null));

        assertEquals("Settings", ModuleCatalog.category(dummyPlayer));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab(ModuleCatalog.category(dummyPlayer)));
    }

    @Test
    public void clientSpooferExposesOnlyThreeModesWithoutCustomBrand() throws Exception {
        ClientSpoofer spoofer = new ClientSpoofer();
        assertArrayEquals(new String[]{"Vanilla", "Lunar", "Badlion"}, spoofer.mode.getModes());

        for (Field field : ClientSpoofer.class.getDeclaredFields()) {
            assertNotEquals("custombrand", field.getName().toLowerCase());
            if (Property.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                Property<?> prop = (Property<?>) field.get(spoofer);
                if (prop != null && prop.getName() != null) {
                    assertFalse("Unexpected custom brand property: " + prop.getName(),
                            prop.getName().equalsIgnoreCase("Custom Brand"));
                }
            }
        }
    }

    @Test
    public void propertyDescriptionsDescribeKnownAndFallbackProperties() {
        ClickAssist clickAssist = new ClickAssist();
        BedESP bedEsp = new BedESP();
        Freecam freecam = new Freecam();
        Jump45 jump45 = new Jump45();
        DelayRemover delayRemover = new DelayRemover();
        DummyPlayer dummyPlayer = new DummyPlayer();
        ClientSpoofer clientSpoofer = new ClientSpoofer();

        List<String> known = Arrays.asList(
                PropertyDescriptions.describe(clickAssist, clickAssist.chanceLeft),
                PropertyDescriptions.describe(clickAssist, clickAssist.blocksOnly),
                PropertyDescriptions.describe(bedEsp, bedEsp.defenseBlocks),
                PropertyDescriptions.describe(bedEsp, bedEsp.highlightWeakSide),
                PropertyDescriptions.describe(freecam, freecam.autoToggle),
                PropertyDescriptions.describe(jump45, jump45.indicatorText),
                PropertyDescriptions.describe(delayRemover, delayRemover.leftClick),
                PropertyDescriptions.describe(dummyPlayer, dummyPlayer.distance),
                PropertyDescriptions.describe(clientSpoofer, clientSpoofer.mode)
        );
        for (String desc : known) {
            assertNotNull(desc);
            assertFalse("Expected non-empty known property description", desc.trim().isEmpty());
            assertTrue("Expected concise description, got: " + desc, desc.length() <= 140);
        }

        Module unknown = new Module("TestUnknownMod", false) { };
        List<String> fallbacks = Arrays.asList(
                PropertyDescriptions.describe(unknown, new BooleanProperty("Mystery Toggle", false)),
                PropertyDescriptions.describe(unknown, new IntProperty("Mystery Count", 5, 0, 10)),
                PropertyDescriptions.describe(unknown, new ModeProperty("Mystery Mode", 0, new String[]{"A", "B"}))
        );
        for (String desc : fallbacks) {
            assertNotNull(desc);
            assertFalse("Expected non-empty fallback property description", desc.trim().isEmpty());
            assertTrue("Expected concise fallback description, got: " + desc, desc.length() <= 140);
        }
    }
}
