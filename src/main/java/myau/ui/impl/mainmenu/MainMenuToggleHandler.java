package myau.ui.impl.mainmenu;

import myau.config.MenuConfig;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Adds a compact Vanilla / Osiris main-menu toggle pill to the bottom-right corner
 * of the vanilla {@link GuiMainMenu}.
 */
public class MainMenuToggleHandler {
    private static final int TOGGLE_BUTTON_ID = 42069;
    private static final int TOGGLE_W = 92;
    private static final int TOGGLE_H = 22;
    private static final int MARGIN = 12;

    @SubscribeEvent
    public void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.gui instanceof GuiMainMenu)) {
            return;
        }
        int x = event.gui.width - TOGGLE_W - MARGIN;
        int y = event.gui.height - TOGGLE_H - MARGIN;
        event.buttonList.add(new ToggleButton(TOGGLE_BUTTON_ID, x, y, TOGGLE_W, TOGGLE_H));
    }

    @SubscribeEvent
    public void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.gui instanceof GuiMainMenu && event.button != null && event.button.id == TOGGLE_BUTTON_ID) {
            MenuConfig.setOsirisMenu(true);
            MenuConfig.save();
            Minecraft.getMinecraft().displayGuiScreen(new OsirisMainMenu());
            event.setCanceled(true);
        }
    }

    private static final class ToggleButton extends GuiButton {
        ToggleButton(int id, int x, int y, int width, int height) {
            super(id, x, y, width, height, "Menu: Vanilla");
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!this.visible) {
                return;
            }
            MinimalTheme.markFontsReady();
            this.hovered = mouseX >= this.xPosition && mouseY >= this.yPosition
                    && mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;
            int accent = MinimalTheme.resolveTargetAccent();
            OsirisMainMenu.drawModeTogglePill(this.xPosition, this.yPosition, this.width, this.height,
                    false, this.hovered, accent);
        }
    }
}
