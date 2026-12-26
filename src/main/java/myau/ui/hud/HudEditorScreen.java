package myau.ui.hud;

import myau.Myau;
import myau.module.Module;
import myau.module.modules.FPScounter;
import myau.module.modules.HUD;
import myau.module.modules.Keystrokes;
import myau.module.modules.PotionHUD;
import myau.ui.impl.clickgui.minimal.MinimalClickGui;
import myau.ui.impl.clickgui.minimal.MinimalIcons;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive Osiris HUD Editor allowing drag-to-move, corner-drag/wheel resizing,
 * and a hover pen icon that opens the element's module settings card in the ClickGUI.
 */
public class HudEditorScreen extends GuiScreen {
    private static final float PEN_SIZE = 16f;
    private static final float HANDLE_SIZE = 9f;

    private final List<HudElementEntry> elements = new ArrayList<>();
    private HudElementEntry dragging;
    private HudElementEntry resizing;
    private float dragOffsetX;
    private float dragOffsetY;
    private float resizeStartX;
    private float resizeStartScale;

    @Override
    public void initGui() {
        MinimalTheme.markFontsReady();
        elements.clear();
        if (Myau.moduleManager == null) {
            return;
        }
        Module keystrokes = Myau.moduleManager.modules.get(Keystrokes.class);
        if (keystrokes instanceof Keystrokes && keystrokes.isEnabled()) {
            elements.add(new HudElementEntry(keystrokes, () -> ((Keystrokes) keystrokes).renderAtLayout(true)));
        }
        Module potionHud = Myau.moduleManager.modules.get(PotionHUD.class);
        if (potionHud instanceof PotionHUD && potionHud.isEnabled()) {
            elements.add(new HudElementEntry(potionHud, () -> ((PotionHUD) potionHud).renderAtLayout(true)));
        }
        Module fpsCounter = Myau.moduleManager.modules.get(FPScounter.class);
        if (fpsCounter instanceof FPScounter && fpsCounter.isEnabled()) {
            elements.add(new HudElementEntry(fpsCounter, () -> ((FPScounter) fpsCounter).renderAtLayout(true)));
        }
        Module armorHud = Myau.moduleManager.modules.get(myau.module.modules.ArmorHUD.class);
        if (armorHud instanceof myau.module.modules.ArmorHUD && armorHud.isEnabled()) {
            elements.add(new HudElementEntry(armorHud, () -> ((myau.module.modules.ArmorHUD) armorHud).renderAtLayout(true)));
        }
        Module invHud = Myau.moduleManager.modules.get(myau.module.modules.InventoryHUD.class);
        if (invHud instanceof myau.module.modules.InventoryHUD && invHud.isEnabled()) {
            elements.add(new HudElementEntry(invHud, () -> ((myau.module.modules.InventoryHUD) invHud).renderAtLayout(true)));
        }
        // Always include Keystrokes/PotionHUD preview if none are enabled so user can discover the editor cleanly.
        if (elements.isEmpty()) {
            if (keystrokes instanceof Keystrokes) {
                elements.add(new HudElementEntry(keystrokes, () -> ((Keystrokes) keystrokes).renderAtLayout(true)));
            }
            if (potionHud instanceof PotionHUD) {
                elements.add(new HudElementEntry(potionHud, () -> ((PotionHUD) potionHud).renderAtLayout(true)));
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        HudLayoutManager.save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        MinimalTheme.markFontsReady();
        int accent = MinimalTheme.resolveTargetAccent();

        // Soft backdrop so element outlines stand out cleanly.
        drawRect(0, 0, this.width, this.height, 0x52090A0F);

        // Top floating helper pill.
        FontRenderer bodyFont = MinimalTheme.bodyFont();
        FontRenderer smallFont = MinimalTheme.smallFont();
        String hint = "HUD Editor  •  Drag to move  •  Corner / Scroll to resize  •  ESC to finish";
        float hw = MinimalTheme.textWidth(smallFont, hint) + 20f;
        float hx = (this.width - hw) * 0.5f;
        MinimalRenderer.drawRoundedRectBorder(hx, 10f, hw, 20f, 10f, 1f, MinimalTheme.popoverBg(),
                MinimalTheme.withAlpha(accent, 0.45f));
        MinimalTheme.drawText(smallFont, hint, hx + 10f, 16f, MinimalTheme.textSecondary());

        // Back button top-left.
        boolean backHover = over(mouseX, mouseY, 10f, 10f, 54f, 20f);
        MinimalRenderer.drawRoundedRectBorder(10f, 10f, 54f, 20f, 10f, 1f,
                backHover ? MinimalTheme.cardBg(true) : MinimalTheme.popoverBg(),
                backHover ? accent : MinimalTheme.windowBorder());
        float bw = MinimalTheme.textWidth(smallFont, "Done");
        MinimalTheme.drawText(smallFont, "Done", 10f + (54f - bw) * 0.5f, 16f, MinimalTheme.textPrimary());

        // Update active drag/resize.
        ScaledResolution sr = new ScaledResolution(this.mc);
        if (dragging != null) {
            HudLayoutManager.ElementState st = HudLayoutManager.get(dragging.module.getName(), 10f, 10f);
            st.x = Math.max(0f, Math.min(sr.getScaledWidth() - st.lastW, mouseX - dragOffsetX));
            st.y = Math.max(0f, Math.min(sr.getScaledHeight() - st.lastH, mouseY - dragOffsetY));
        } else if (resizing != null) {
            HudLayoutManager.ElementState st = HudLayoutManager.get(resizing.module.getName(), 10f, 10f);
            float delta = (mouseX - resizeStartX) / 90f;
            st.scale = HudLayoutManager.clampScale(resizeStartScale + delta);
        }

        // Draw HUD elements and interactive hover overlays with pen icon + resize handle.
        for (HudElementEntry entry : elements) {
            entry.renderer.run();
            HudLayoutManager.ElementState st = HudLayoutManager.get(entry.module.getName(), 10f, 10f);
            float x = st.x;
            float y = st.y;
            float w = Math.max(24f, st.lastW);
            float h = Math.max(18f, st.lastH);

            float penX = x + w - PEN_SIZE + 4f;
            float penY = y - PEN_SIZE + 4f;
            boolean hovered = over(mouseX, mouseY, x - 3f, y - 3f, w + 6f, h + 6f)
                    || over(mouseX, mouseY, penX, penY, PEN_SIZE, PEN_SIZE)
                    || entry == dragging || entry == resizing;

            int borderCol = hovered ? MinimalTheme.withAlpha(accent, 0.9f) : 0x3AFFFFFF;
            MinimalRenderer.drawRoundedRectBorder(x - 2f, y - 2f, w + 4f, h + 4f, 6f, hovered ? 1.2f : 0.8f,
                    hovered ? MinimalTheme.withAlpha(accent, 0.08f) : 0x00000000, borderCol);

            if (hovered) {
                // Label chip (top-left).
                String tag = entry.module.getName() + String.format(" %.1fx", st.scale);
                float tw = MinimalTheme.textWidth(smallFont, tag) + 8f;
                MinimalRenderer.drawRoundedRect(x - 2f, y - 16f, tw, 12f, 3.5f, MinimalTheme.popoverBg());
                MinimalTheme.drawText(smallFont, tag, x + 2f, y - 13.5f, MinimalTheme.textPrimary());

                // Pen icon button (top-right) -> opens module's settings menu inside ClickGUI.
                boolean penHover = over(mouseX, mouseY, penX, penY, PEN_SIZE, PEN_SIZE);
                MinimalRenderer.drawRoundedRectBorder(penX, penY, PEN_SIZE, PEN_SIZE, 5f, 1f,
                        penHover ? MinimalTheme.withAlpha(accent, 0.85f) : MinimalTheme.popoverBg(),
                        MinimalTheme.withAlpha(accent, 0.85f));
                MinimalIcons.drawPenIcon(penX + PEN_SIZE * 0.5f, penY + PEN_SIZE * 0.5f, 10f,
                        penHover ? 0xFFFFFFFF : MinimalTheme.textPrimary());

                // Bottom-right resize handle.
                float hx0 = x + w - HANDLE_SIZE * 0.5f;
                float hy0 = y + h - HANDLE_SIZE * 0.5f;
                MinimalRenderer.drawCircle(hx0 + HANDLE_SIZE * 0.5f, hy0 + HANDLE_SIZE * 0.5f, 4.2f, accent);
                MinimalRenderer.drawCircleOutline(hx0 + HANDLE_SIZE * 0.5f, hy0 + HANDLE_SIZE * 0.5f, 4.2f, 1f, 0xFFFFFFFF);
            }
        }

        // Prevent unused warning on bodyFont.
        if (bodyFont == null && false) {
            MinimalTheme.drawText(null, "", 0f, 0f, 0);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        if (over(mouseX, mouseY, 10f, 10f, 54f, 20f)) {
            HudLayoutManager.save();
            this.mc.displayGuiScreen(MinimalClickGui.getInstance());
            return;
        }

        for (int i = elements.size() - 1; i >= 0; i--) {
            HudElementEntry entry = elements.get(i);
            HudLayoutManager.ElementState st = HudLayoutManager.get(entry.module.getName(), 10f, 10f);
            float x = st.x;
            float y = st.y;
            float w = Math.max(24f, st.lastW);
            float h = Math.max(18f, st.lastH);

            // Check pen icon click first -> open ClickGUI directly to that module's settings!
            float penX = x + w - PEN_SIZE + 4f;
            float penY = y - PEN_SIZE + 4f;
            if (over(mouseX, mouseY, penX, penY, PEN_SIZE, PEN_SIZE)) {
                HudLayoutManager.save();
                MinimalClickGui gui = MinimalClickGui.getInstance();
                gui.openToModule(entry.module);
                this.mc.displayGuiScreen(gui);
                return;
            }

            // Check resize handle.
            float hx0 = x + w - HANDLE_SIZE * 0.5f;
            float hy0 = y + h - HANDLE_SIZE * 0.5f;
            if (over(mouseX, mouseY, hx0 - 3f, hy0 - 3f, HANDLE_SIZE + 6f, HANDLE_SIZE + 6f)) {
                resizing = entry;
                resizeStartX = mouseX;
                resizeStartScale = st.scale;
                return;
            }

            // Check drag area.
            if (over(mouseX, mouseY, x - 3f, y - 3f, w + 6f, h + 6f)) {
                dragging = entry;
                dragOffsetX = mouseX - x;
                dragOffsetY = mouseY - y;
                return;
            }
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (dragging != null || resizing != null) {
            HudLayoutManager.save();
        }
        dragging = null;
        resizing = null;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int mx = Mouse.getEventX() * this.width / Math.max(1, this.mc.displayWidth);
            int my = this.height - Mouse.getEventY() * this.height / Math.max(1, this.mc.displayHeight) - 1;
            for (HudElementEntry entry : elements) {
                HudLayoutManager.ElementState st = HudLayoutManager.get(entry.module.getName(), 10f, 10f);
                if (over(mx, my, st.x - 3f, st.y - 3f, st.lastW + 6f, st.lastH + 6f)) {
                    st.scale = HudLayoutManager.clampScale(st.scale + (wheel > 0 ? 0.1f : -0.1f));
                    HudLayoutManager.save();
                    return;
                }
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            HudLayoutManager.save();
            this.mc.displayGuiScreen(null);
            myau.module.modules.ClickGUIModule gui = MinimalTheme.guiModule();
            if (gui != null) {
                gui.setEnabled(false);
            }
        }
    }

    private static boolean over(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static final class HudElementEntry {
        final Module module;
        final Runnable renderer;

        HudElementEntry(Module module, Runnable renderer) {
            this.module = module;
            this.renderer = renderer;
        }
    }
}
