package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.module.Module;
import myau.ui.hud.HudLayoutManager;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

/**
 * Sleek 9x3 InventoryHUD ported from AstolfoVisuals' InventoryHudManager.
 */
public class InventoryHUD extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public InventoryHUD() {
        super("InventoryHUD", false, false, "Displays your 9x3 main inventory grid in a sleek glass card.");
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc == null || mc.thePlayer == null || mc.gameSettings.showDebugInfo) {
            return;
        }
        renderAtLayout(false);
    }

    public void renderAtLayout(boolean previewMode) {
        float slot = 18f;
        float pad = 4f;
        float w = slot * 9f + pad * 2f;
        float h = slot * 3f + pad * 2f;

        HudLayoutManager.ElementState state = HudLayoutManager.get(this.getName(), 10f, 220f);
        float scale = HUD.getUiScale() * state.scale;
        state.recordBounds(state.x, state.y, w * scale, h * scale);

        int accent = MinimalTheme.isAstolfo()
                ? MinimalTheme.astolfoGradient(MinimalTheme.resolveTargetAccent(), System.currentTimeMillis(), 0)
                : MinimalTheme.resolveTargetAccent();

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(state.x, state.y, 0f);
            GlStateManager.scale(scale, scale, 1f);

            int bg = MinimalTheme.isAstolfo() ? 0xDC0A0A0E : 0xCC101017;
            int border = MinimalTheme.isAstolfo() ? MinimalTheme.withAlpha(accent, 0.35f) : MinimalTheme.WINDOW_BORDER;
            MinimalRenderer.drawRoundedRectBorder(0f, 0f, w, h, 6f, 0.85f, bg, border);

            // Subtle slot grid dividers.
            for (int r = 1; r < 3; r++) {
                MinimalRenderer.drawRoundedRect(pad, pad + r * slot, slot * 9f, 0.6f, 0.3f, 0x16FFFFFF);
            }
            for (int c = 1; c < 9; c++) {
                MinimalRenderer.drawRoundedRect(pad + c * slot, pad, 0.6f, slot * 3f, 0.3f, 0x16FFFFFF);
            }

            if (mc != null && mc.thePlayer != null && mc.getRenderItem() != null) {
                GlStateManager.enableTexture2D();
                GlStateManager.enableAlpha();
                GlStateManager.enableDepth();
                GlStateManager.color(1f, 1f, 1f, 1f);
                RenderHelper.enableGUIStandardItemLighting();
                GlStateManager.enableRescaleNormal();
                for (int i = 9; i < 36; i++) {
                    ItemStack stack = mc.thePlayer.inventory.mainInventory[i];
                    if (stack == null) continue;
                    int idx = i - 9;
                    int cx = (int) (pad + (idx % 9) * slot + 1f);
                    int cy = (int) (pad + (idx / 9) * slot + 1f);
                    mc.getRenderItem().renderItemAndEffectIntoGUI(stack, cx, cy);
                    mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, cx, cy);
                }
                GlStateManager.disableRescaleNormal();
                RenderHelper.disableStandardItemLighting();
            }
        } finally {
            GlStateManager.disableDepth();
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();
        }
    }
}
