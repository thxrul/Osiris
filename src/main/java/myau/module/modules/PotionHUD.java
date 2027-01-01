package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render2DEvent;
import myau.module.Module;
import myau.ui.hud.HudLayoutManager;
import myau.ui.impl.clickgui.minimal.MinimalRenderer;
import myau.ui.impl.clickgui.minimal.MinimalTheme;
import myau.util.font.impl.FontRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Osiris-styled PotionHUD displaying active potion effects as sleek rounded glass cards.
 */
public class PotionHUD extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final ResourceLocation INVENTORY_TEX = new ResourceLocation("textures/gui/container/inventory.png");

    public PotionHUD() {
        super("PotionHUD", false, false, "Displays active potion effects in sleek Osiris cards.");
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!this.isEnabled() || mc == null || mc.thePlayer == null || mc.gameSettings.showDebugInfo) {
            return;
        }
        renderAtLayout(false);
    }

    public void renderAtLayout(boolean previewMode) {
        MinimalTheme.markFontsReady();
        Collection<PotionEffect> raw = (mc != null && mc.thePlayer != null) ? mc.thePlayer.getActivePotionEffects() : null;
        List<PotionEffect> effects = new ArrayList<>();
        if (raw != null) {
            effects.addAll(raw);
        }
        if (effects.isEmpty() && !previewMode) {
            return;
        }
        effects.sort(Comparator.comparingInt(PotionEffect::getDuration).reversed());

        FontRenderer bodyFont = MinimalTheme.bodyFont();
        FontRenderer smallFont = MinimalTheme.smallFont();
        int accent = MinimalTheme.resolveTargetAccent();

        float rowH = 22f;
        float rowGap = 4f;
        float padX = 7f;
        float iconArea = 16f;

        List<String> labels = new ArrayList<>();
        List<String> times = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        List<Potion> potions = new ArrayList<>();

        if (effects.isEmpty()) {
            // Preview card when editing HUD layout without active potions.
            labels.add("Speed II");
            times.add("1:24");
            colors.add(0xFF7CAFC6);
            potions.add(Potion.moveSpeed);
        } else {
            for (PotionEffect effect : effects) {
                Potion potion = Potion.potionTypes[effect.getPotionID()];
                if (potion == null) {
                    continue;
                }
                String name = I18n.format(potion.getName());
                if (effect.getAmplifier() > 0) {
                    name += " " + toRoman(effect.getAmplifier() + 1);
                }
                labels.add(name);
                times.add(Potion.getDurationString(effect));
                colors.add(0xFF000000 | (potion.getLiquidColor() & 0xFFFFFF));
                potions.add(potion);
            }
        }
        if (labels.isEmpty()) {
            return;
        }

        float maxW = 92f;
        for (int i = 0; i < labels.size(); i++) {
            float w = padX * 2f + iconArea + MinimalTheme.textWidth(bodyFont, labels.get(i)) + 10f
                    + MinimalTheme.textWidth(smallFont, times.get(i)) + 4f;
            if (w > maxW) {
                maxW = w;
            }
        }
        int style = this.getResolvedVisualStyle();
        boolean unifiedCard = (style != 0);
        float headerH = unifiedCard ? 18f : 0f;
        float totalH = headerH + labels.size() * rowH + (labels.size() - 1) * rowGap + (unifiedCard ? 8f : 0f);

        HudLayoutManager.ElementState state = HudLayoutManager.get(this.getName(), 10f, 118f);
        float scale = HUD.getUiScale() * state.scale;
        state.recordBounds(state.x, state.y, maxW * scale, totalH * scale);

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(state.x, state.y, 0f);
            GlStateManager.scale(scale, scale, 1f);

            long ms = System.currentTimeMillis();
            float y = 0f;
            float rad = MinimalTheme.styleRadius(style);
            if (unifiedCard) {
                int headCol = style == 1 ? MinimalTheme.astolfoGradient(accent, ms, 0) : accent;
                int cardBg = MinimalTheme.styleCardBg(style, false);
                int cardBorder = MinimalTheme.styleBorder(style, headCol, style != 3);
                MinimalRenderer.drawRoundedRectBorder(0f, 0f, maxW, totalH, rad, 0.85f, cardBg, cardBorder);
                MinimalRenderer.drawCircle(9.5f, 9f, 2.8f, headCol);
                MinimalTheme.drawText(smallFont, "Potions", 16f, 9f - MinimalTheme.textHeight(smallFont) * 0.5f + 0.5f, MinimalTheme.styleTextPrimary(style));
                MinimalRenderer.drawRoundedRect(6f, 17f, maxW - 12f, 0.75f, 0.35f, 0x24FFFFFF);
                y = headerH + 4f;
            }
            for (int i = 0; i < labels.size(); i++) {
                String label = labels.get(i);
                String duration = times.get(i);
                int potColor = colors.get(i);
                Potion potion = potions.get(i);
                boolean lowTime = i < effects.size() && effects.get(i).getDuration() <= 200;
                int borderCol = lowTime
                        ? MinimalTheme.withAlpha(0xFFFF5555, 0.45f + 0.35f * (float) (0.5 + 0.5 * Math.sin(ms / 180.0)))
                        : MinimalTheme.withAlpha(MinimalTheme.blend(MinimalTheme.WINDOW_BORDER, potColor, 0.4f), 0.65f);

                if (!unifiedCard) {
                    MinimalRenderer.drawRoundedRectBorder(0f, y, maxW, rowH, 6.5f, 1f, 0xCC101017, borderCol);
                    // Left colored status strip matching potion color.
                    MinimalRenderer.drawRoundedRect(2.5f, y + 4.5f, 2.5f, rowH - 9f, 1.25f, potColor);
                }

                // Authentic Minecraft potion status icon from inventory.png.
                if (potion != null && potion.hasStatusIcon() && mc != null && mc.getTextureManager() != null) {
                    int iconIdx = potion.getStatusIconIndex();
                    GlStateManager.pushMatrix();
                    GlStateManager.enableTexture2D();
                    GlStateManager.enableBlend();
                    GlStateManager.color(1f, 1f, 1f, 1f);
                    mc.getTextureManager().bindTexture(INVENTORY_TEX);
                    GlStateManager.translate(padX + 1.5f, y + 4f, 0f);
                    GlStateManager.scale(14f / 18f, 14f / 18f, 1f);
                    Gui.drawScaledCustomSizeModalRect(0, 0, (iconIdx % 8) * 18, 198 + (iconIdx / 8) * 18, 18, 18, 18, 18, 256f, 256f);
                    GlStateManager.popMatrix();
                } else {
                    MinimalRenderer.drawCircle(padX + 8f, y + rowH * 0.5f, 4f, potColor);
                }

                float tx = padX + iconArea + 2f;
                float th = MinimalTheme.textHeight(bodyFont);
                MinimalTheme.drawText(bodyFont, label, tx, y + (rowH - th) * 0.5f + 0.5f, MinimalTheme.textPrimary());

                float dw = MinimalTheme.textWidth(smallFont, duration);
                float dh = MinimalTheme.textHeight(smallFont);
                float pillW = dw + 8f;
                float pillH = 13f;
                float pillX = maxW - pillW - 5f;
                float pillY = y + (rowH - pillH) * 0.5f;
                if (unifiedCard) {
                    int timeCol = lowTime ? 0xFFFF7A7A : 0xFFA0A0A5;
                    MinimalTheme.drawText(smallFont, duration, pillX + (pillW - dw) * 0.5f, pillY + (pillH - dh) * 0.5f + 0.5f, timeCol);
                } else {
                    int pillBg = lowTime ? 0x44FF4D4F : MinimalTheme.withAlpha(accent, 0.16f);
                    int timeCol = lowTime ? 0xFFFF8A80 : MinimalTheme.textSecondary();
                    MinimalRenderer.drawRoundedRect(pillX, pillY, pillW, pillH, 3.5f, pillBg);
                    MinimalTheme.drawText(smallFont, duration, pillX + (pillW - dw) * 0.5f, pillY + (pillH - dh) * 0.5f + 0.5f, timeCol);
                }

                y += rowH + rowGap;
            }
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.enableTexture2D();
            GlStateManager.enableAlpha();
            GlStateManager.disableBlend();
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    private static String toRoman(int number) {
        switch (number) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            case 6: return "VI";
            case 7: return "VII";
            case 8: return "VIII";
            case 9: return "IX";
            case 10: return "X";
            default: return String.valueOf(number);
        }
    }
}
