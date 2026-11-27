package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.BattleFrisbeeProjectileEntity;
import net.mcreator.endlessbiomes.entity.FrisboomProjectileEntity;
import net.mcreator.endlessbiomes.entity.PenumbralDiskProjectileEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 MCR-18：全部 3 种飞盘弹射物返回静态单例 PROJECTILE_ITEM 污染、无存活超时泄漏与 arrowCount 下溢为 -1
@Mixin({BattleFrisbeeProjectileEntity.class, FrisboomProjectileEntity.class, PenumbralDiskProjectileEntity.class})
public abstract class FrisbeeProjectileMixin {
    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void ebFix$copyPickupItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            cir.setReturnValue(stack.copy());
        }
    }

    @Inject(method = "doPostHurtEffects", at = @At("HEAD"), cancellable = true)
    private void ebFix$safeArrowCountDecrement(LivingEntity target, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (target != null) {
            target.setArrowCount(Math.max(0, target.getArrowCount() - 1));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void ebFix$discardExpiredProjectile(CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        AbstractArrow self = (AbstractArrow) (Object) this;
        if (!self.level().isClientSide() && self.tickCount > EndlessBiomesBugFixConfig.getIntSafe(EndlessBiomesBugFixConfig.PROJECTILE_MAX_LIFETIME_TICKS)) {
            self.discard();
        }
    }
}
