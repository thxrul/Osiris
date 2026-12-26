package myau.module.modules;

import myau.Myau;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.FoodStats;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Field;

public class Saturation extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static Field exhaustionField;
    private static boolean exhaustionLookupDone;

    public final BooleanProperty heldFoodPreview = new BooleanProperty("Held Food Preview", true);
    public final BooleanProperty exhaustionBar = new BooleanProperty("Exhaustion Bar", false);

    public Saturation() {
        super("Saturation", false, false, "Displays your saturation level over the hunger bar.");
    }

    public static float computeShankFill(float saturation, int shankIndex) {
        if (shankIndex < 0 || shankIndex > 9) {
            return 0.0F;
        }
        float raw = (saturation - shankIndex * 2.0F) / 2.0F;
        return Math.max(0.0F, Math.min(1.0F, raw));
    }

    public static float computePreviewSaturation(int foodLevel, float currentSaturation, int healAmount, float saturationModifier) {
        float safeHeal = Math.max(0, healAmount);
        float safeMod = Math.max(0.0F, saturationModifier);
        float newFood = Math.min(20.0F, (float) foodLevel + safeHeal);
        float newSat = currentSaturation + safeHeal * safeMod * 2.0F;
        return Math.min(20.0F, Math.min(newFood, newSat));
    }

    private static Float readExhaustion(FoodStats stats) {
        if (stats == null) {
            return null;
        }
        if (!exhaustionLookupDone) {
            exhaustionLookupDone = true;
            for (String fieldName : new String[]{"foodExhaustionLevel", "field_75126_c"}) {
                try {
                    Field f = FoodStats.class.getDeclaredField(fieldName);
                    f.setAccessible(true);
                    exhaustionField = f;
                    break;
                } catch (Throwable ignored) {
                }
            }
        }
        if (exhaustionField == null) {
            return null;
        }
        try {
            return exhaustionField.getFloat(stats);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void renderFoodOverlay(int width, int height, int foodBarTop) {
        if (Myau.moduleManager == null) {
            return;
        }
        Module mod = Myau.moduleManager.modules.get(Saturation.class);
        if (!(mod instanceof Saturation) || !mod.isEnabled()) {
            return;
        }
        Saturation saturationModule = (Saturation) mod;
        if (mc == null || mc.thePlayer == null || mc.gameSettings == null || mc.gameSettings.showDebugInfo) {
            return;
        }
        if (mc.playerController == null || !mc.playerController.shouldDrawHUD()) {
            return;
        }

        FoodStats foodStats = mc.thePlayer.getFoodStats();
        if (foodStats == null) {
            return;
        }

        float currentSat = Math.max(0.0F, Math.min(20.0F, foodStats.getSaturationLevel()));
        int foodLevel = Math.max(0, Math.min(20, foodStats.getFoodLevel()));
        int rightEdge = width / 2 + 91;

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

        // Draw current saturation overlay
        for (int i = 0; i < 10; i++) {
            float fill = computeShankFill(currentSat, i);
            if (fill <= 0.0F) {
                continue;
            }
            float x = rightEdge - i * 8 - 9;
            float y = foodBarTop;
            drawShankOverlay(x, y, fill, 0.0F, 0xFFFFD700, 0x55FFE566);
        }

        // Draw gently pulsing preview for held food item
        if (saturationModule.heldFoodPreview.getValue()) {
            ItemStack held = mc.thePlayer.getHeldItem();
            if (held != null && held.getItem() instanceof ItemFood) {
                ItemFood food = (ItemFood) held.getItem();
                float previewSat = computePreviewSaturation(
                        foodLevel,
                        currentSat,
                        food.getHealAmount(held),
                        food.getSaturationModifier(held)
                );
                if (previewSat > currentSat + 0.01F) {
                    float pulse = 0.45F + 0.45F * (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 220.0));
                    int borderAlpha = Math.round(210 * pulse);
                    int fillAlpha = Math.round(85 * pulse);
                    int borderColor = (borderAlpha << 24) | 0xFFD700;
                    int fillColor = (fillAlpha << 24) | 0xFFE566;

                    for (int i = 0; i < 10; i++) {
                        float curFill = computeShankFill(currentSat, i);
                        float prevFill = computeShankFill(previewSat, i);
                        if (prevFill <= curFill) {
                            continue;
                        }
                        float x = rightEdge - i * 8 - 9;
                        float y = foodBarTop;
                        drawShankOverlay(x, y, prevFill, curFill, borderColor, fillColor);
                    }
                }
            }
        }

        // Optional thin exhaustion bar underneath the hunger bar
        if (saturationModule.exhaustionBar.getValue()) {
            Float exhaustion = readExhaustion(foodStats);
            if (exhaustion != null && exhaustion > 0.01F) {
                float progress = Math.max(0.0F, Math.min(1.0F, exhaustion / 4.0F));
                float barWidth = 81.0F;
                float barLeft = rightEdge - barWidth;
                float barTop = foodBarTop + 9.5F;
                float barHeight = 1.5F;
                drawColoredRect(barLeft, barTop, barLeft + barWidth, barTop + barHeight, 0x40000000);
                float filledW = barWidth * progress;
                drawColoredRect(rightEdge - filledW, barTop, rightEdge, barTop + barHeight, 0xB8FFB84D);
            }
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(Gui.icons);
    }

    private static void drawShankOverlay(float x, float y, float outerFill, float innerStartFill, int borderColor, int fillColor) {
        float w = 9.0F;
        float h = 9.0F;
        float xRight = x + w - innerStartFill * w;
        float xLeft = x + w - outerFill * w;
        if (xRight - xLeft <= 0.2F) {
            return;
        }
        // Subtle inner sheen so the vanilla drumstick remains clearly visible
        drawColoredRect(xLeft + 0.5F, y + 0.5F, xRight - 0.5F, y + h - 0.5F, fillColor);
        // Crisp 0.75-1px golden outline framing the filled range
        float t = 0.75F;
        drawColoredRect(xLeft, y, xRight, y + t, borderColor);
        drawColoredRect(xLeft, y + h - t, xRight, y + h, borderColor);
        drawColoredRect(xLeft, y + t, xLeft + t, y + h - t, borderColor);
        if (innerStartFill <= 0.01F) {
            drawColoredRect(xRight - t, y + t, xRight, y + h - t, borderColor);
        }
    }

    private static void drawColoredRect(float left, float top, float right, float bottom, int color) {
        if (right <= left || bottom <= top) {
            return;
        }
        float a = (float) (color >> 24 & 255) / 255.0F;
        float r = (float) (color >> 16 & 255) / 255.0F;
        float g = (float) (color >> 8 & 255) / 255.0F;
        float b = (float) (color & 255) / 255.0F;
        GlStateManager.color(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(left, top);
        GL11.glVertex2f(left, bottom);
        GL11.glVertex2f(right, bottom);
        GL11.glVertex2f(right, top);
        GL11.glEnd();
    }
}
