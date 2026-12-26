package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ModeProperty;
import myau.ui.hud.HudLayoutManager;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/**
 * Sleek rounded ArmorHUD ported from AstolfoVisuals' ArmorHudManager.
 */
public class ArmorHUD extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final ModeProperty layout = new ModeProperty("Layout", 0, new String[]{"Horizontal", "Vertical"});
    public final BooleanProperty warningGlow = new BooleanProperty("Warning Glow", true);

    public ArmorHUD() {
        super("ArmorHUD", false, false, "Displays equipped armor slots and durability in a sleek card.");
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc == null || mc.thePlayer == null || mc.gameSettings.showDebugInfo) {
            return;
        }
        renderAtLayout(false);
    }

    public void renderAtLayout(boolean previewMode) {
        boolean vertical = this.layout.getValue() == 1;
        ItemStack[] slots = new ItemStack[4];
        boolean hasAny = false;
        if (mc != null && mc.thePlayer != null) {
            for (int i = 0; i < 4; i++) {
                // Helmet -> Boots order
                slots[i] = mc.thePlayer.inventory.armorInventory[3 - i];
                if (slots[i] != null) hasAny = true;
            }
        }
        if (!hasAny) {
            if (!previewMode) return;
            slots[0] = new ItemStack(Items.diamond_helmet);
            slots[1] = new ItemStack(Items.diamond_chestplate);
            slots[2] = new ItemStack(Items.diamond_leggings);
            slots[3] = new ItemStack(Items.diamond_boots);
        }

        float slotSize = 18f;
        float gap = 2f;
        float pad = 4f;
        float w = vertical ? (slotSize + pad * 2f) : (slotSize * 4f + gap * 3f + pad * 2f);
        float h = vertical ? (slotSize * 4f + gap * 3f + pad * 2f) : (slotSize + pad * 2f);

        HudLayoutManager.ElementState state = HudLayoutManager.get(this.getName(), 10f, 180f);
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

            for (int i = 0; i < 4; i++) {
                float sx = pad + (vertical ? 0f : i * (slotSize + gap));
                float sy = pad + (vertical ? i * (slotSize + gap) : 0f);
                ItemStack stack = slots[i];
                if (stack != null && stack.isItemStackDamageable() && this.warningGlow.getValue()) {
                    float pct = 1f - (stack.getItemDamage() / (float) Math.max(1, stack.getMaxDamage()));
                    if (pct <= 0.25f) {
                        MinimalRenderer.drawRoundedRect(sx - 1f, sy - 1f, slotSize + 2f, slotSize + 2f, 4f, 0x55FF3B30);
                    }
                }
                if (stack != null && mc != null && mc.getRenderItem() != null) {
                    GlStateManager.enableTexture2D();
                    GlStateManager.enableAlpha();
                    GlStateManager.enableDepth();
                    GlStateManager.color(1f, 1f, 1f, 1f);
                    RenderHelper.enableGUIStandardItemLighting();
                    GlStateManager.enableRescaleNormal();
                    mc.getRenderItem().renderItemAndEffectIntoGUI(stack, (int) sx + 1, (int) sy + 1);
                    mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, (int) sx + 1, (int) sy + 1);
                    GlStateManager.disableRescaleNormal();
                    RenderHelper.disableStandardItemLighting();
                }
            }
        } finally {
            GlStateManager.disableDepth();
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();
        }
    }
}
