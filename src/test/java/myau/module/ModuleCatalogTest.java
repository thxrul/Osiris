package myau.module;

import myau.Myau;
import myau.module.modules.RenderFixes;
import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ModuleCatalogTest {
    private Module module(String name) {
        return new Module(name, false) { };
    }

    @Test
    public void categoriesFollowFunctionRatherThanOldGuiLists() {
        assertEquals("Render", ModuleCatalog.category(module("AntiObfuscate")));
        assertEquals("Render", ModuleCatalog.category(module("Hotbar")));
        assertEquals("Render", ModuleCatalog.category(module("FPSCounter")));
        assertEquals("Combat", ModuleCatalog.category(module("BackTrack")));
        assertEquals("Combat", ModuleCatalog.category(module("HitFlick")));
        assertEquals("Combat", ModuleCatalog.category(module("AimAssist")));
        assertEquals("Combat", ModuleCatalog.category(module("Click Assist")));
        assertEquals("Combat", ModuleCatalog.category(module("AntiBot")));
        assertEquals("Combat", ModuleCatalog.category(module("FakeLag")));
        assertEquals("Combat", ModuleCatalog.category(module("LagRange")));
        assertEquals("Combat", ModuleCatalog.category(module("ServerLag")));
        assertEquals("Movement", ModuleCatalog.category(module("InvWalk")));
        assertEquals("Movement", ModuleCatalog.category(module("Freeze")));
        assertEquals("Player", ModuleCatalog.category(module("BedNuker")));
        assertEquals("Minemen", ModuleCatalog.category(module("AutoWho")));
        assertEquals("BedWars", ModuleCatalog.category(module("BedwarUtils")));
        assertEquals("Settings", ModuleCatalog.category(module("DummyPlayer")));
    }

    @Test
    public void containsAllExpectedCategories() {
        List<String> categories = Arrays.asList(ModuleCatalog.CATEGORIES);
        assertTrue(categories.contains("Combat"));
        assertTrue(categories.contains("Movement"));
        assertTrue(categories.contains("Render"));
        assertTrue(categories.contains("Player"));
        assertTrue(categories.contains("Minemen"));
        assertTrue(categories.contains("BedWars"));
        assertTrue(categories.contains("Settings"));
        assertTrue(categories.contains("Configs"));
        assertEquals(8, ModuleCatalog.CATEGORIES.length);
    }

    @Test
    public void descriptionsExplainBehaviorAndPreserveExternalDescriptions() {
        assertTrue(module("NoSlow").getDescription().contains("slowdown"));
        assertTrue(module("Saturation").getDescription().toLowerCase().contains("saturation"));
        assertFalse(ModuleCatalog.description("BedwarUtils").isEmpty());
        assertFalse(ModuleCatalog.description("RenderFixes").isEmpty());
        assertFalse(ModuleCatalog.description("Click Assist").isEmpty());
        assertFalse(ModuleCatalog.description("DummyPlayer").isEmpty());
        assertTrue(ModuleCatalog.description("Capes").isEmpty());
        assertTrue(ModuleCatalog.description("TargetHUD").isEmpty());
        assertTrue(ModuleCatalog.description("AutoHeadHitter").isEmpty());
        assertTrue(ModuleCatalog.description("AutoLadder").isEmpty());
        assertTrue(ModuleCatalog.description("InstantStop").isEmpty());
        assertTrue(ModuleCatalog.description("StopMotion").isEmpty());
        assertTrue(ModuleCatalog.description("VClip").isEmpty());
        assertTrue(ModuleCatalog.description("ClickAssits").isEmpty());
        assertTrue(ModuleCatalog.description("ClickAssist").isEmpty());
        assertTrue(ModuleCatalog.description("HitBox").isEmpty());
        assertTrue(ModuleCatalog.description("Stasis").isEmpty());
        assertTrue(ModuleCatalog.description("TargetStrafe").isEmpty());
        assertTrue(ModuleCatalog.description("AntiObbyTrap").isEmpty());
        assertTrue(ModuleCatalog.description("ChestAura").isEmpty());
        assertTrue(ModuleCatalog.description("Clutch").isEmpty());
        assertTrue(ModuleCatalog.description("Disabler").isEmpty());
        assertTrue(ModuleCatalog.description("Weather").isEmpty());
        assertTrue(ModuleCatalog.description("WoolWars").isEmpty());
        assertTrue(ModuleCatalog.description("SumoFences").isEmpty());
        assertTrue(ModuleCatalog.description("SpeedBuilders").isEmpty());
        // Removed duplicates and empty stubs
        assertTrue(ModuleCatalog.description("AutoRequeue").isEmpty());
        assertTrue(ModuleCatalog.description("BedTracker").isEmpty());
        assertTrue(ModuleCatalog.description("BedWars").isEmpty());
        assertTrue(ModuleCatalog.description("BlockESP").isEmpty());
        assertTrue(ModuleCatalog.description("BridgeAssist").isEmpty());
        assertTrue(ModuleCatalog.description("BridgeInfo").isEmpty());
        assertTrue(ModuleCatalog.description("DuelsStats").isEmpty());
        assertTrue(ModuleCatalog.description("ExtendCamera").isEmpty());
        assertTrue(ModuleCatalog.description("ExtraBobbing").isEmpty());
        assertTrue(ModuleCatalog.description("MovementFix").isEmpty());
        assertTrue(ModuleCatalog.description("MurderMystery").isEmpty());
        assertTrue(ModuleCatalog.description("NameHider").isEmpty());
        assertTrue(ModuleCatalog.description("NoHitDelay").isEmpty());
        assertTrue(ModuleCatalog.description("NullMove").isEmpty());
        assertTrue(ModuleCatalog.description("RawInput").isEmpty());
        assertTrue(ModuleCatalog.description("SkyWars").isEmpty());
        assertTrue(ModuleCatalog.description("TNTTimer").isEmpty());
        Module external = new Module("CustomScript", false, false, "A custom script.") { };
        assertEquals("A custom script.", external.getDescription());
    }

    @Test
    public void groupsContainEveryVisibleMatchingModuleExactlyOnceAndAreSorted() {
        Module spoofer = module("ClientSpoofer");
        Module spammer = module("Spammer");
        Module dummy = module("DummyPlayer");
        Module hud = module("HUD");
        Module renderFixes = new RenderFixes();
        Module antiBot = module("AntiBot");
        Module serverLag = module("ServerLag");
        Myau.moduleManager = mock(ModuleManager.class);
        when(Myau.moduleManager.allModules()).thenReturn(Arrays.asList(spammer, renderFixes, hud, dummy, spoofer, serverLag, antiBot));
        assertEquals(Arrays.asList(spoofer, dummy, spammer), ModuleCatalog.modules("Settings"));
        assertEquals(Arrays.asList(antiBot, serverLag), ModuleCatalog.modules("Combat"));
        assertEquals(Arrays.asList(hud), ModuleCatalog.modules("Render"));
    }
}
