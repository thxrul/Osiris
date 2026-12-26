package myau.ui.impl.mainmenu;

import myau.Myau;
import myau.config.MenuConfig;
import myau.ui.impl.clickgui.minimal.MinimalIcons;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import myau.util.font.impl.FontRenderer;
import me.ksyz.accountmanager.gui.GuiAccountManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.client.GuiModList;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal Osiris main menu matching the visual aesthetic and dynamic accent color of the ClickGUI.
 */
public class OsirisMainMenu extends GuiScreen {
    private static final float PANEL_W = 248f;
    private static final float BTN_H = 26f;
    private static final float BTN_GAP = 7f;
    private static final float TOGGLE_W = 92f;
    private static final float TOGGLE_H = 22f;
    private static final float MARGIN = 12f;

    private final List<MenuEntry> entries = new ArrayList<>();
    private float toggleX;
    private float toggleY;
    private float panelX;
    private float panelY;
    private float panelH;
    private float openTime;

    @Override
    public void initGui() {
        MinimalTheme.markFontsReady();
        this.buttonList.clear();
        this.entries.clear();
        this.openTime = System.currentTimeMillis() / 1000f;

        this.entries.add(new MenuEntry("Singleplayer", false, () -> this.mc.displayGuiScreen(new GuiSelectWorld(this))));
        this.entries.add(new MenuEntry("Multiplayer", false, () -> this.mc.displayGuiScreen(new GuiMultiplayer(this))));
        this.entries.add(new MenuEntry("Alt Manager", false, () -> this.mc.displayGuiScreen(new GuiAccountManager(this))));
        this.entries.add(new MenuEntry("Mods", true, () -> this.mc.displayGuiScreen(new GuiModList(this))));
        this.entries.add(new MenuEntry("Options", true, () -> this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings))));
        this.entries.add(new MenuEntry("Quit", false, () -> this.mc.shutdown()));

        // Layout: 3 full rows + 1 split row (Mods | Options) + 1 Quit row.
        float innerH = (BTN_H * 5f) + (BTN_GAP * 4f);
        this.panelH = innerH + 28f;
        this.panelX = (this.width - PANEL_W) * 0.5f;
        this.panelY = (this.height - this.panelH) * 0.5f + 42f;
        this.toggleX = this.width - TOGGLE_W - MARGIN;
        this.toggleY = this.height - TOGGLE_H - MARGIN;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        MinimalTheme.markFontsReady();
        int accent = MinimalTheme.resolveTargetAccent();

        // Dark sleek vertical gradient background matching MinimalClickGui.
        if (MinimalTheme.isAstolfo()) {
            if (!AstolfoMenuShader.render(this.width, this.height, mouseX, mouseY, accent)) {
                drawVerticalGradient(this.width, this.height, 0xFF060608, 0xFF121218);
            }
        } else {
            drawVerticalGradient(this.width, this.height, 0xFF090A0F, 0xFF12131C);
        }

        // Subtle animated radial accent wash behind the emblem and panel.
        float pulse = 0.88f + 0.12f * (float) Math.sin((System.currentTimeMillis() / 1000.0) * 1.4);
        float iconSize = Math.min(82f, Math.max(54f, this.height * 0.16f));
        float iconCx = this.width * 0.5f;
        float iconCy = this.panelY - iconSize * 0.62f - 22f;
        MinimalRenderer.drawRadialGlow(iconCx, iconCy, iconSize * 1.9f, accent, 0.16f * pulse);
        MinimalIcons.drawOsirisIcon(iconCx, iconCy, iconSize, accent, 0.58f * pulse);

        // Brand title & subtitle.
        FontRenderer titleFont = MinimalTheme.titleFont();
        FontRenderer bodyFont = MinimalTheme.bodyFont();
        FontRenderer smallFont = MinimalTheme.smallFont();

        String title = "Osiris";
        float titleW = MinimalTheme.textWidth(titleFont, title);
        float titleY = this.panelY - 26f;
        MinimalTheme.drawText(titleFont, title, (this.width - titleW) * 0.5f, titleY, MinimalTheme.textPrimary());

        // Glassy dark rounded container matching MinimalClickGui.
        MinimalRenderer.drawShadow(this.panelX, this.panelY, PANEL_W, this.panelH, 12f, 20f, 0.52f);
        MinimalRenderer.drawRoundedRectBorder(this.panelX, this.panelY, PANEL_W, this.panelH, MinimalTheme.panelRadius(), 1f,
                MinimalTheme.windowBg(MinimalTheme.isAstolfo()), MinimalTheme.windowBorder());

        float pad = 14f;
        float fullW = PANEL_W - pad * 2f;
        float halfW = (fullW - BTN_GAP) * 0.5f;
        float bx = this.panelX + pad;
        float by = this.panelY + pad;

        drawMenuButton(this.entries.get(0), bx, by, fullW, BTN_H, mouseX, mouseY, accent, bodyFont);
        by += BTN_H + BTN_GAP;
        drawMenuButton(this.entries.get(1), bx, by, fullW, BTN_H, mouseX, mouseY, accent, bodyFont);
        by += BTN_H + BTN_GAP;
        drawMenuButton(this.entries.get(2), bx, by, fullW, BTN_H, mouseX, mouseY, accent, bodyFont);
        by += BTN_H + BTN_GAP;
        drawMenuButton(this.entries.get(3), bx, by, halfW, BTN_H, mouseX, mouseY, accent, bodyFont);
        drawMenuButton(this.entries.get(4), bx + halfW + BTN_GAP, by, halfW, BTN_H, mouseX, mouseY, accent, bodyFont);
        by += BTN_H + BTN_GAP;
        drawMenuButton(this.entries.get(5), bx, by, fullW, BTN_H, mouseX, mouseY, accent, bodyFont);

        // Subtle version footer on bottom-left.
        String versionText = Myau.version == null || Myau.version.isEmpty() ? "dev" : Myau.version;
        String footer = "Osiris " + versionText + "  |  MC 1.8.9";
        MinimalTheme.drawText(smallFont, footer, MARGIN, this.height - 16f, MinimalTheme.textDisabled());

        // Bottom-right toggle pill: Osiris -> Vanilla.
        drawModeTogglePill(this.toggleX, this.toggleY, TOGGLE_W, TOGGLE_H, true,
                over(mouseX, mouseY, this.toggleX, this.toggleY, TOGGLE_W, TOGGLE_H), accent);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            if (over(mouseX, mouseY, this.toggleX, this.toggleY, TOGGLE_W, TOGGLE_H)) {
                MenuConfig.setOsirisMenu(false);
                MenuConfig.save();
                this.mc.displayGuiScreen(new GuiMainMenu());
                return;
            }
            for (MenuEntry entry : this.entries) {
                if (over(mouseX, mouseY, entry.x, entry.y, entry.w, entry.h)) {
                    entry.action.run();
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private void drawMenuButton(MenuEntry entry, float x, float y, float w, float h,
                                int mouseX, int mouseY, int accent, FontRenderer font) {
        entry.x = x;
        entry.y = y;
        entry.w = w;
        entry.h = h;
        boolean hovered = over(mouseX, mouseY, x, y, w, h);
        if (hovered) {
            MinimalRenderer.drawGlowCard(x, y, w, h, 7f, MinimalTheme.cardBg(true), accent, 0.85f,
                    mouseX - x, mouseY - y);
        } else {
            MinimalRenderer.drawRoundedRectBorder(x, y, w, h, 7f, 1f,
                    MinimalTheme.cardBg(false), MinimalTheme.CARD_BORDER_DISABLED);
        }
        float tw = MinimalTheme.textWidth(font, entry.label);
        float th = MinimalTheme.textHeight(font);
        int textCol = hovered ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary();
        MinimalTheme.drawText(font, entry.label, x + (w - tw) * 0.5f, y + (h - th) * 0.5f + 1f, textCol);
    }

    static void drawModeTogglePill(float x, float y, float w, float h, boolean osirisActive,
                                   boolean hovered, int accent) {
        int bg = hovered ? MinimalTheme.cardBg(true) : MinimalTheme.popoverBg();
        int border = (osirisActive || hovered)
                ? MinimalTheme.withAlpha(accent, hovered ? 0.82f : 0.48f)
                : MinimalTheme.windowBorder();
        MinimalRenderer.drawRoundedRectBorder(x, y, w, h, h * 0.5f, 1f, bg, border);

        // Status dot.
        int dotColor = osirisActive ? accent : 0xFF6E6E82;
        float dotCx = x + 11f;
        float dotCy = y + h * 0.5f;
        if (osirisActive) {
            MinimalRenderer.drawRadialGlow(dotCx, dotCy, 7f, accent, 0.45f);
        }
        MinimalRenderer.drawCircle(dotCx, dotCy, 2.8f, dotColor);

        FontRenderer font = MinimalTheme.smallFont();
        String label = "Menu: " + (osirisActive ? "Osiris" : "Vanilla");
        float th = MinimalTheme.textHeight(font);
        int textCol = hovered ? MinimalTheme.textPrimary() : MinimalTheme.textSecondary();
        MinimalTheme.drawText(font, label, x + 20f, y + (h - th) * 0.5f + 0.5f, textCol);
    }

    private static void drawVerticalGradient(int width, int height, int topColor, int bottomColor) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(7425);
        org.lwjgl.opengl.GL11.glBegin(org.lwjgl.opengl.GL11.GL_QUADS);
        glColor(topColor);
        org.lwjgl.opengl.GL11.glVertex2f(0f, 0f);
        glColor(bottomColor);
        org.lwjgl.opengl.GL11.glVertex2f(0f, height);
        glColor(bottomColor);
        org.lwjgl.opengl.GL11.glVertex2f(width, height);
        glColor(topColor);
        org.lwjgl.opengl.GL11.glVertex2f(width, 0f);
        org.lwjgl.opengl.GL11.glEnd();
        GlStateManager.shadeModel(7424);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        // Keep Gui import used for fallback safety.
        if (width < 0) {
            Gui.drawRect(0, 0, 0, 0, topColor);
        }
    }

    private static void glColor(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        GlStateManager.color(r, g, b, a);
    }

    private static boolean over(int mx, int my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static final class MenuEntry {
        final String label;
        final boolean splitRow;
        final Runnable action;
        float x, y, w, h;

        MenuEntry(String label, boolean splitRow, Runnable action) {
            this.label = label;
            this.splitRow = splitRow;
            this.action = action;
        }
    }
}
