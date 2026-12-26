package myau.init;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class FMLLoadingPluginTest {
    @Test
    public void discoversNestedMixinClassesWithoutTreatingDirectoriesAsClasses() {
        FMLLoadingPlugin plugin = new FMLLoadingPlugin();
        plugin.onLoad("myau.mixin");
        List<String> mixins = plugin.getMixins();
        assertFalse(mixins.isEmpty());
        for (String mixin : mixins) {
            assertFalse(mixin.endsWith("/"));
            assertFalse(mixin.equals("viaversion"));
        }
        int count = mixins.size();
        plugin.tryAddMixinClass("myau/mixin/nested/");
        plugin.tryAddMixinClass("myau/mixin/notes.txt");
        assertEquals(count, mixins.size());
    }
}
