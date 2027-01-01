package myau.mixin;

import myau.module.modules.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clean first-person item animation mixin inspired by OverflowAnimationsV2 feature behavior.
 * When Animations is disabled (or in Vanilla block mode), vanilla 1.8.9 sword blocking runs untouched.
 */
@SideOnly(Side.CLIENT)
@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer {

    @Shadow
    @Final
    private Minecraft mc;

    @Shadow
    private ItemStack itemToRender;

    @Shadow
    protected abstract void transformFirstPersonItem(float equipProgress, float swingProgress);

    /**
     * In vanilla 1.8.9, the BLOCK branch calls transformFirstPersonItem(f, 0.0F) (suppressing swing).
     * When 1.7 or Lunar block mode is active, we pass the real swingProgress so block-hitting animates.
     */
    @Redirect(
            method = "renderItemInFirstPerson",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemRenderer;transformFirstPersonItem(FF)V",
                    ordinal = 2
            )
    )
    private void osiris$blockTransform(ItemRenderer instance, float equipProgress, float swingProgress) {
        Animations anim = Animations.getInstance();
        if (anim == null || !anim.isEnabled() || anim.blockMode.getValue() == 2) {
            // 100% untouched vanilla 1.8.9 sword blocking
            this.transformFirstPersonItem(equipProgress, swingProgress);
            return;
        }
        float realSwing = mc.thePlayer != null ? mc.thePlayer.getSwingProgress(1.0F) : 0.0F;
        float eq = anim.noEquipReset.getValue() ? 0.0F : equipProgress;
        if (anim.blockMode.getValue() == 1) {
            // Lunar-style slightly angled block-hit
            this.transformFirstPersonItem(eq * 0.45F, realSwing);
            GlStateManager.translate(-0.04F, 0.06F, 0.0F);
        } else {
            // Classic 1.7 block-hit with swing progress preserved
            this.transformFirstPersonItem(eq, realSwing);
        }
    }

    /**
     * Allows classic 1.7 swing progress while eating/drinking when Old Eating is enabled.
     */
    @Redirect(
            method = "renderItemInFirstPerson",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemRenderer;transformFirstPersonItem(FF)V",
                    ordinal = 1
            )
    )
    private void osiris$eatTransform(ItemRenderer instance, float equipProgress, float swingProgress) {
        Animations anim = Animations.getInstance();
        if (anim != null && anim.isEnabled() && anim.oldEating.getValue() && mc.thePlayer != null) {
            float eq = anim.noEquipReset.getValue() ? 0.0F : equipProgress;
            this.transformFirstPersonItem(eq, mc.thePlayer.getSwingProgress(1.0F));
            return;
        }
        this.transformFirstPersonItem(equipProgress, swingProgress);
    }

    /**
     * Applies optional bow/rod position offsets, held item scale, and custom X/Y/Z offsets
     * cleanly before the item model renders.
     */
    @Inject(
            method = "renderItemInFirstPerson",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"
            )
    )
    private void osiris$applyItemOffsets(float partialTicks, CallbackInfo ci) {
        Animations anim = Animations.getInstance();
        if (anim == null || !anim.isEnabled() || this.itemToRender == null) {
            return;
        }
        float ox = anim.offsetX.getValue();
        float oy = anim.offsetY.getValue();
        float oz = anim.offsetZ.getValue();
        if (ox != 0.0F || oy != 0.0F || oz != 0.0F) {
            GlStateManager.translate(ox, oy, oz);
        }
        if (anim.oldBow.getValue() && this.itemToRender.getItemUseAction() == EnumAction.BOW
                && mc.thePlayer != null && mc.thePlayer.getItemInUseCount() > 0) {
            GlStateManager.translate(0.0F, 0.05F, -0.02F);
        }
        if (anim.oldRod.getValue() && this.itemToRender.getItem() instanceof ItemFishingRod) {
            GlStateManager.translate(0.08F, -0.03F, -0.06F);
        }
        float scale = anim.itemScale.getValue();
        if (Math.abs(scale - 1.0F) > 0.001F) {
            GlStateManager.scale(scale, scale, scale);
        }
    }
}
