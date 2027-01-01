package myau.mixin;

import myau.module.modules.Animations;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clean swing-speed modifier mixin hooked to the new Animations module.
 * Returns untouched vanilla timing whenever Animations is disabled.
 */
@SideOnly(Side.CLIENT)
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBaseSwing {

    @Inject(method = "getArmSwingAnimationEnd", at = @At("HEAD"), cancellable = true)
    private void osiris$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        Animations anim = Animations.getInstance();
        if (anim == null || !anim.isEnabled()) {
            return;
        }
        float mult = anim.swingSpeed.getValue();
        if (Math.abs(mult - 1.0F) <= 0.01F) {
            return;
        }
        EntityLivingBase self = (EntityLivingBase) (Object) this;
        int base = self.isPotionActive(Potion.digSpeed)
                ? 6 - (1 + self.getActivePotionEffect(Potion.digSpeed).getAmplifier())
                : (self.isPotionActive(Potion.digSlowdown)
                    ? 6 + (1 + self.getActivePotionEffect(Potion.digSlowdown).getAmplifier()) * 2
                    : 6);
        int adjusted = Math.max(1, Math.round(base / Math.max(0.25F, mult)));
        cir.setReturnValue(adjusted);
    }
}
