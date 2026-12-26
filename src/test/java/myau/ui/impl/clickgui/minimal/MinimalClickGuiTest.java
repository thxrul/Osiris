package myau.ui.impl.clickgui.minimal;

import myau.Myau;
import myau.module.Module;
import myau.module.ModuleCatalog;
import myau.module.ModuleManager;
import myau.module.modules.ClickGUIModule;
import myau.module.modules.HUD;
import myau.module.modules.RenderFixes;
import myau.property.Property;
import myau.property.PropertyDescriptions;
import myau.property.PropertyManager;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ItemSelectorProperty;
import myau.property.properties.ModeProperty;
import myau.test.MinecraftTestEnvironment;
import org.junit.Before;
import org.junit.Test;
import org.lwjgl.input.Keyboard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Headless JUnit tests verifying MinimalClickGui layout math, routing, popover isolation, and theme helpers. */
public class MinimalClickGuiTest {
    private Screen screen;
    private ClickGUIModule clickGui;
    private Module aimAssist;
    private Module autoClicker;
    private Module wTap;
    private Module noSlow;

    @Before
    public void setUp() throws Exception {
        MinecraftTestEnvironment.minecraft();
        Myau.moduleManager = mock(ModuleManager.class);
        Myau.propertyManager = new PropertyManager();

        clickGui = spy(new ClickGUIModule());
        when(Myau.moduleManager.getModule("ClickGUI")).thenReturn(clickGui);

        aimAssist = module("AimAssist");
        autoClicker = module("AutoClicker");
        wTap = module("WTap");
        noSlow = module("NoSlow");

        // Deliberately unsorted input order to verify alphabetical grid ordering.
        when(Myau.moduleManager.allModules()).thenReturn(Arrays.asList(wTap, noSlow, autoClicker, aimAssist));

        Myau.propertyManager.properties.put(aimAssist, new ArrayList<Property<?>>(Arrays.asList(
                new BooleanProperty("Check Invisible", true),
                new ModeProperty("Mode", 0, new String[]{"Vanilla", "Watchdog", "NCP"})
        )));
        Myau.propertyManager.properties.put(autoClicker, new ArrayList<Property<?>>(Collections.singletonList(
                new BooleanProperty("Break Blocks", false)
        )));
        Myau.propertyManager.properties.put(noSlow, new ArrayList<Property<?>>(Collections.singletonList(
                new ModeProperty("Mode", 0, new String[]{"Vanilla", "NCP"})
        )));

        screen = new Screen();
        screen.width = 640;
        screen.height = 360;
        set("windowX", 0f);
        set("windowY", 0f);
        set("scale", 0.5f);
        set("visualScale", 1f);
        set("closing", false);
        invoke("rebuildCards");
    }

    @Test
    public void mapCategoryToTabAggregatesAllCategories() {
        assertEquals("Combat", MinimalClickGui.mapCategoryToTab("Combat"));
        assertEquals("Combat", MinimalClickGui.mapCategoryToTab("combat"));
        assertEquals("Movement", MinimalClickGui.mapCategoryToTab("Movement"));
        assertEquals("Player", MinimalClickGui.mapCategoryToTab("Player"));
        assertEquals("Render", MinimalClickGui.mapCategoryToTab("Render"));

        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("World"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("Minemen"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("BedWars"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("Duels"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("SkyWars"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("Settings"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("Configs"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab("Unknown"));
        assertEquals("Misc", MinimalClickGui.mapCategoryToTab(null));
    }

    @Test
    public void scaledLeftClickTogglesModuleCard() throws Exception {
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> cards = (List<MinimalModuleCard>) get("visibleCards");
        assertEquals(3, cards.size());
        assertSame(aimAssist, cards.get(0).getModule());
        assertSame(autoClicker, cards.get(1).getModule());
        assertSame(wTap, cards.get(2).getModule());

        // Left column card 0 header (local x=68..393, y=48..84 -> screen 75, 33 at scale 0.5).
        screen.click(75, 33, 0);
        verify(aimAssist).toggle();

        // Right column card 1 header (local x=403..728, y=48..84 -> screen 242, 33 at scale 0.5).
        screen.click(242, 33, 0);
        verify(autoClicker).toggle();
        verify(wTap, never()).toggle();
    }

    @Test
    public void rightClickExpandsAndCollapsesModuleSettings() throws Exception {
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> cards = (List<MinimalModuleCard>) get("visibleCards");
        MinimalModuleCard aimCard = cards.get(0);
        assertFalse("Modules should start collapsed on launch", aimCard.isExpanded());
        assertEquals(MinimalModuleCard.HEADER_H, aimCard.getHeight(), 0.01f);

        screen.click(75, 33, 1);
        assertTrue(aimCard.isExpanded());

        aimCard.setExpandedImmediate(true);
        assertTrue(aimCard.getHeight() > MinimalModuleCard.HEADER_H);

        screen.click(75, 33, 1);
        assertFalse(aimCard.isExpanded());
        verify(aimAssist, never()).toggle();
    }

    @Test
    public void keybindBadgeAndMiddleClickBindDeleteAndEscape() throws Exception {
        // Unbound badge for card 0 sits at local x=333..349, y=58..74 -> screen (170, 33) at scale 0.5.
        screen.click(170, 33, 0);
        assertSame(aimAssist, get("binding"));
        verify(aimAssist, never()).toggle();

        screen.key('k', Keyboard.KEY_K);
        verify(aimAssist).setKey(Keyboard.KEY_K);
        assertNull(get("binding"));

        // Middle-click header starts binding; Delete clears bind to 0.
        screen.click(75, 33, 2);
        assertSame(aimAssist, get("binding"));
        screen.key('\0', Keyboard.KEY_DELETE);
        verify(aimAssist).setKey(0);
        assertNull(get("binding"));

        // Middle-click then Escape cancels bind without modifying key or closing GUI.
        screen.click(75, 33, 2);
        assertSame(aimAssist, get("binding"));
        screen.key('\0', Keyboard.KEY_ESCAPE);
        assertNull(get("binding"));
        assertEquals(false, get("closing"));
        verify(aimAssist, times(1)).setKey(0);
    }

    @Test
    public void tabSwitchingRebuildsGridAndPreservesExpansion() throws Exception {
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> combatCards = new ArrayList<MinimalModuleCard>((List<MinimalModuleCard>) get("visibleCards"));
        MinimalModuleCard aimCard = combatCards.get(0);
        MinimalModuleCard clickerCard = combatCards.get(1);
        assertFalse(aimCard.isExpanded());
        assertFalse(clickerCard.isExpanded());

        // Manually expand AutoClicker on Combat tab.
        clickerCard.setExpandedImmediate(true);
        assertTrue(clickerCard.isExpanded());

        // Switch to Movement tab (index 1: local center 33, 116 -> screen 16, 58).
        screen.click(16, 58, 0);
        assertEquals("Movement", get("activeTab"));
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> moveCards = (List<MinimalModuleCard>) get("visibleCards");
        assertEquals(1, moveCards.size());
        assertSame(noSlow, moveCards.get(0).getModule());
        assertFalse("Movement module should also start collapsed", moveCards.get(0).isExpanded());

        // Switch back to Combat tab (index 0: local center 33, 82 -> screen 16, 41).
        screen.click(16, 41, 0);
        assertEquals("Combat", get("activeTab"));
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> reloaded = (List<MinimalModuleCard>) get("visibleCards");
        assertEquals(3, reloaded.size());
        assertSame(aimCard, reloaded.get(0));
        assertSame(clickerCard, reloaded.get(1));
        assertFalse("Collapsed card must stay collapsed across tab switch", reloaded.get(0).isExpanded());
        assertTrue("Expanded card must stay expanded across tab switch", reloaded.get(1).isExpanded());
    }

    @Test
    public void clippedCardsOutsideViewportIgnoreClicks() throws Exception {
        set("scroll", 200f);

        // Above viewport (local y=2, y=30 in unified top bar, and y=44 in gap; all < viewportY=48).
        screen.click(75, 1, 0);
        screen.click(75, 15, 0);
        screen.click(75, 22, 0);
        verify(aimAssist, never()).toggle();

        // Below viewport (local y=480 > viewportBottom=460).
        screen.click(75, 240, 0);
        verify(aimAssist, never()).toggle();
    }

    @Test
    public void openingVisualScaleKeepsClicksAligned() throws Exception {
        screen.width = 640;
        screen.height = 360;
        set("visualScale", 0.96f);

        // Screen y=29 maps to local y~45.4 at visualScale=0.96, above viewportY=48.
        screen.click(85, 29, 0);
        verify(aimAssist, never()).toggle();

        // Screen (85, 32) maps to local (~150.4, ~51.7), cleanly inside header [48..84].
        screen.click(85, 32, 0);
        verify(aimAssist).toggle();
    }

    @Test
    public void accentChangerPopoverOpensBlocksClickThroughAndSelectsPreset() throws Exception {
        AccentChangerPopover popover = (AccentChangerPopover) get("accentPopover");
        assertFalse(popover.isOpen());

        // Accent orb center: local (33, 372) -> screen (16, 186) at scale 0.5.
        screen.click(16, 186, 0);
        assertTrue(popover.isOpen());
        assertEquals(64f, popover.getX(), 0.01f);
        assertEquals(162f, popover.getY(), 0.01f);

        // Click outside popover over AimAssist header: closes popover and consumes click (no leak).
        screen.click(75, 33, 0);
        assertFalse(popover.isOpen());
        verify(aimAssist, never()).toggle();

        // Re-open popover and pick Sky Blue preset (screen 52, 100).
        screen.click(16, 186, 0);
        assertTrue(popover.isOpen());
        screen.click(52, 100, 0);
        assertEquals(Integer.valueOf(1), clickGui.accentColor.getValue());
        assertEquals(0xFF4FC3F7, clickGui.getAccentRgb());
        assertTrue("Selecting a preset keeps popover open", popover.isOpen());

        // Toggle Chroma rainbow pill (screen 116, 89).
        screen.click(116, 89, 0);
        assertTrue(clickGui.isRainbowAccent());
    }

    @Test
    public void accentChangerHexAndCustomColorHelpers() throws Exception {
        assertEquals(Integer.valueOf(0x4FC3F7), MinimalTheme.parseHex("#4FC3F7"));
        assertEquals(Integer.valueOf(0xE87454), MinimalTheme.parseHex("e87454"));
        assertEquals(Integer.valueOf(0x11AAEE), MinimalTheme.parseHex(" #11aaee "));
        assertNull(MinimalTheme.parseHex("123"));
        assertNull(MinimalTheme.parseHex("GGGGGG"));
        assertNull(MinimalTheme.parseHex(null));

        assertEquals("#E87454", MinimalTheme.formatHex(0xFFE87454));
        assertEquals("#00FF80", MinimalTheme.formatHex(0x5500FF80));

        float[] hsv = MinimalTheme.rgbToHsv(0xFF4FC3F7);
        int roundTrip = MinimalTheme.hsvToRgb(hsv[0], hsv[1], hsv[2]);
        assertEquals(0xFF000000, roundTrip & 0xFF000000);
        assertEquals(0xFF4FC3F7, roundTrip);

        clickGui.setCustomAccentRgb(0xFF12AB34);
        assertTrue(clickGui.isCustomAccent());
        assertEquals(Integer.valueOf(0x12AB34), clickGui.customAccent.getValue());
        assertEquals(0xFF12AB34, clickGui.getAccentRgb());

        // Edit hex inside popover via clicks + keys, commit with Enter, then Reset to Coral.
        AccentChangerPopover popover = (AccentChangerPopover) get("accentPopover");
        screen.click(16, 186, 0);
        assertTrue(popover.isOpen());

        // Hex input box: screen (52, 178).
        screen.click(52, 178, 0);
        assertTrue(popover.isTyping());
        for (int i = 0; i < 8; i++) {
            screen.key('\0', Keyboard.KEY_BACK);
        }
        String custom = "#11AAEE";
        for (int i = 0; i < custom.length(); i++) {
            screen.key(custom.charAt(i), Keyboard.KEY_NONE);
        }
        screen.key('\0', Keyboard.KEY_RETURN);
        assertFalse(popover.isTyping());
        assertTrue(clickGui.isCustomAccent());
        assertEquals(0xFF11AAEE, clickGui.getAccentRgb());

        // Reset button: screen (114, 178).
        screen.click(114, 178, 0);
        assertEquals(0xFFE87454, clickGui.getAccentRgb());
        assertFalse(clickGui.isCustomAccent());
        assertFalse(clickGui.isRainbowAccent());
    }

    @Test
    public void escapePriorityClosesPopoverBeforeGui() throws Exception {
        AccentChangerPopover popover = (AccentChangerPopover) get("accentPopover");
        screen.click(16, 186, 0);
        assertTrue(popover.isOpen());

        // Focus hex input inside popover.
        screen.click(52, 178, 0);
        assertTrue(popover.isTyping());

        // 1st Escape: unfocuses hex input, popover stays open, GUI stays open.
        screen.key('\0', Keyboard.KEY_ESCAPE);
        assertFalse(popover.isTyping());
        assertTrue(popover.isOpen());
        assertEquals(false, get("closing"));

        // 2nd Escape: closes popover, GUI stays open.
        screen.key('\0', Keyboard.KEY_ESCAPE);
        assertFalse(popover.isOpen());
        assertEquals(false, get("closing"));

        // 3rd Escape: initiates GUI close.
        screen.key('\0', Keyboard.KEY_ESCAPE);
        assertEquals(true, get("closing"));
    }

    @Test
    public void closingGuiIgnoresClicksAndRespectsStyleSwitch() throws Exception {
        set("closing", true);
        screen.click(75, 33, 0);
        verify(aimAssist, never()).toggle();

        doNothing().when(clickGui).onEnabled();
        clickGui.setEnabled(true);
        when(clickGui.isSwitchingGuiStyle()).thenReturn(true);
        screen.onGuiClosed();
        assertTrue("Switching GUI style must leave ClickGUIModule enabled", clickGui.isEnabled());

        doNothing().when(clickGui).onDisabled();
        when(clickGui.isSwitchingGuiStyle()).thenReturn(false);
        screen.onGuiClosed();
        assertFalse("Closing GUI normally must disable ClickGUIModule", clickGui.isEnabled());
    }

    @Test
    public void hiddenFromGuiModulesAreFilteredFromTabsAndSearch() throws Exception {
        Module renderFixes = new RenderFixes();
        Module hud = module("HUD");
        when(Myau.moduleManager.allModules()).thenReturn(Arrays.asList(renderFixes, hud, aimAssist));

        set("activeTab", "Render");
        set("searchText", "");
        invoke("rebuildCards");
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> renderCards = (List<MinimalModuleCard>) get("visibleCards");
        assertEquals(1, renderCards.size());
        assertSame(hud, renderCards.get(0).getModule());

        set("searchText", "render");
        invoke("rebuildCards");
        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> searchCards = (List<MinimalModuleCard>) get("visibleCards");
        assertTrue("RenderFixes must stay hidden from search results", searchCards.isEmpty());
    }

    @Test
    public void headerHoverAndTooltipDescriptionResolveFromCatalog() {
        MinimalModuleCard card = new MinimalModuleCard(aimAssist);
        assertTrue(card.isHeaderHovered(100f, 50f, 68f, 48f, 325f));
        assertFalse(card.isHeaderHovered(100f, 44f, 68f, 48f, 325f));
        assertFalse(card.isHeaderHovered(100f, 86f, 68f, 48f, 325f));

        String desc = aimAssist.getDescription();
        if (desc == null || desc.trim().isEmpty()) {
            desc = ModuleCatalog.description(aimAssist.getName());
        }
        assertFalse(desc.isEmpty());
        assertTrue(desc.toLowerCase().contains("aim"));
    }

    @Test
    public void alwaysVisibleSearchBarClickTypeAndClearWithoutCtrlF() throws Exception {
        assertEquals(false, get("searchFocused"));
        assertEquals("", get("searchText"));

        // Unified top bar search field: local x=508..728, y=12..40 -> screen (300, 13) at scale 0.5.
        screen.click(300, 13, 0);
        assertEquals(true, get("searchFocused"));

        String query = "noslow";
        for (int i = 0; i < query.length(); i++) {
            screen.key(query.charAt(i), Keyboard.KEY_NONE);
        }
        assertEquals("noslow", get("searchText"));

        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> filtered = (List<MinimalModuleCard>) get("visibleCards");
        assertEquals(1, filtered.size());
        assertSame(noSlow, filtered.get(0).getModule());

        // Clear 'x' button: local x=704..728, y=12..40 -> screen (358, 13) at scale 0.5.
        screen.click(358, 13, 0);
        assertEquals("", get("searchText"));

        @SuppressWarnings("unchecked")
        List<MinimalModuleCard> restored = (List<MinimalModuleCard>) get("visibleCards");
        assertEquals(3, restored.size());
        assertSame(aimAssist, restored.get(0).getModule());
        assertSame(autoClicker, restored.get(1).getModule());
        assertSame(wTap, restored.get(2).getModule());
    }

    @Test
    public void hoveredPropertyAndPropertyDescriptionWorkWhenExpanded() {
        MinimalModuleCard card = new MinimalModuleCard(aimAssist);
        List<MinimalSettingControl> controls = card.getControls();
        assertEquals(2, controls.size());

        // Collapsed cards return no hovered property even over body coordinates.
        card.setExpandedImmediate(false);
        assertNull(card.getHoveredProperty(100f, 95f, 68f, 48f, 325f));

        // Expanded card exposes each visible control along y = 48 + HEADER_H (84).
        card.setExpandedImmediate(true);
        assertNull(card.getHoveredProperty(100f, 66f, 68f, 48f, 325f));

        float firstY = 48f + MinimalModuleCard.HEADER_H + controls.get(0).getHeight() * 0.5f;
        Property<?> hoveredFirst = card.getHoveredProperty(100f, firstY, 68f, 48f, 325f);
        assertNotNull(hoveredFirst);
        assertEquals("Check Invisible", hoveredFirst.getName());

        String firstDesc = PropertyDescriptions.describe(aimAssist, hoveredFirst);
        assertNotNull(firstDesc);
        assertFalse(firstDesc.trim().isEmpty());
        assertTrue("Expected concise description, got: " + firstDesc, firstDesc.length() <= 140);

        float secondY = 48f + MinimalModuleCard.HEADER_H + controls.get(0).getHeight() + 5f + controls.get(1).getHeight() * 0.5f;
        Property<?> hoveredSecond = card.getHoveredProperty(100f, secondY, 68f, 48f, 325f);
        assertNotNull(hoveredSecond);
        assertEquals("Mode", hoveredSecond.getName());

        String secondDesc = PropertyDescriptions.describe(aimAssist, hoveredSecond);
        assertNotNull(secondDesc);
        assertFalse(secondDesc.trim().isEmpty());
        assertTrue("Expected concise description, got: " + secondDesc, secondDesc.length() <= 140);
    }

    @Test
    public void liveUiScalingUpdatesScaleMonotonicallyWithoutDoubleShrinking() throws Exception {
        ModuleManager realManager = new ModuleManager();
        HUD hud = new HUD();
        realManager.modules.put(HUD.class, hud);
        Myau.moduleManager = realManager;

        Method computeScale = MinimalClickGui.class.getDeclaredMethod("computeScale");
        computeScale.setAccessible(true);

        // Large screen so maxFit (> 2.09) does not clamp manual scales 0.5..2.0.
        screen.width = 1600;
        screen.height = 1000;

        hud.uiScaleMode.setValue(0);
        hud.manualScale.setValue(1.5f);
        float autoScale = ((Number) computeScale.invoke(screen)).floatValue();
        assertEquals(0.85f, autoScale, 0.001f);

        hud.uiScaleMode.setValue(1);
        hud.manualScale.setValue(0.5f);
        float s05 = ((Number) computeScale.invoke(screen)).floatValue();
        hud.manualScale.setValue(1.0f);
        float s10 = ((Number) computeScale.invoke(screen)).floatValue();
        hud.manualScale.setValue(1.5f);
        float s15 = ((Number) computeScale.invoke(screen)).floatValue();
        hud.manualScale.setValue(2.0f);
        float s20 = ((Number) computeScale.invoke(screen)).floatValue();

        assertEquals(0.425f, s05, 0.001f);
        assertEquals(0.85f, s10, 0.001f);
        assertEquals(1.275f, s15, 0.001f);
        assertEquals(1.70f, s20, 0.001f);
        assertTrue(s05 < s10 && s10 < s15 && s15 < s20);
        assertEquals(1.5f, s15 / s10, 0.001f);
        assertEquals(0.5f, s05 / s10, 0.001f);

        // Small screen clamps safely to maxFit without double-shrinking below viewport bounds.
        screen.width = 640;
        screen.height = 360;
        hud.manualScale.setValue(2.0f);
        float clamped = ((Number) computeScale.invoke(screen)).floatValue();
        float expectedMaxFit = Math.min((640f - 12f) / 740f, (360f - 12f) / 472f);
        assertEquals(expectedMaxFit, clamped, 0.001f);
    }

    @Test
    public void itemSelectorControlExpandsNestedDropdownAndUpdatesItemState() {
        ItemSelectorProperty selector = new ItemSelectorProperty("Items");
        MinimalSettingControl control = MinimalSettingControl.create(selector);
        assertTrue(control instanceof MinimalSettingControl.ItemSelectorControl);

        final float x = 10f;
        final float y = 0f;
        final float w = 280f;

        ItemSelectorProperty.ItemEntry emerald = selector.getEntries().get(0);
        ItemSelectorProperty.ItemEntry diamond = selector.getEntries().get(1);
        int initialEnabled = selector.getEnabledCount();
        assertTrue(emerald.enabled);
        assertTrue(diamond.enabled);
        assertTrue(diamond.autoColor);

        // Expand main dropdown (summary box y=16..40).
        assertTrue(control.mouseClicked(100f, 28f, 0, x, y, w));
        // Expand nested item sub-dropdown (y=64..86).
        assertTrue(control.mouseClicked(100f, 75f, 0, x, y, w));
        // Toggle emerald checkbox on row 0 (y=89..108, checkbox x<=37).
        assertTrue(control.mouseClicked(25f, 98f, 0, x, y, w));
        assertFalse(emerald.enabled);
        assertEquals(initialEnabled - 1, selector.getEnabledCount());

        // Select diamond on row 1 (y=108..127, label x>37); closes nested sub-dropdown.
        assertTrue(control.mouseClicked(100f, 117f, 0, x, y, w));
        assertEquals(1, selector.getSelectedEntryIndex());

        // Toggle Highlight row (y=91..111) for selected diamond.
        assertTrue(control.mouseClicked(100f, 101f, 0, x, y, w));
        assertFalse(diamond.enabled);
        assertEquals(initialEnabled - 2, selector.getEnabledCount());

        // Toggle Auto Color row (y=111..131) to reveal custom HSV picker.
        assertTrue(control.mouseClicked(100f, 121f, 0, x, y, w));
        assertFalse(diamond.autoColor);

        // Click inside inline HSV square (svY=153..209) to apply custom color.
        int previousColor = diamond.customColor;
        assertTrue(control.mouseClicked(200f, 165f, 0, x, y, w));
        assertTrue(control.isDragging());
        assertNotEquals(previousColor, diamond.customColor);
        assertFalse(diamond.autoColor);
        control.mouseReleased();
        assertFalse(control.isDragging());
    }

    private Module module(String name) {
        Module module = mock(Module.class);
        when(module.getName()).thenReturn(name);
        return module;
    }

    private void set(String name, Object value) throws Exception {
        Field field = MinimalClickGui.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(screen, value);
    }

    private Object get(String name) throws Exception {
        Field field = MinimalClickGui.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(screen);
    }

    private void invoke(String name) throws Exception {
        Method method = MinimalClickGui.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(screen);
    }

    private static class Screen extends MinimalClickGui {
        void click(int x, int y, int button) throws Exception {
            mouseClicked(x, y, button);
        }

        void key(char character, int code) throws Exception {
            keyTyped(character, code);
        }
    }
}
