package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.BattleFrisbeeProjectileEntity;
import net.mcreator.endlessbiomes.entity.FrisboomProjectileEntity;
import net.mcreator.endlessbiomes.entity.PenumbralDiskProjectileEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 仅在客户端侧为 @OnlyIn(Dist.CLIENT) 的 ItemSupplier#getItem 返回独立副本，避免物理服务端找不到该方法
@Mixin({BattleFrisbeeProjectileEntity.class, FrisboomProjectileEntity.class, PenumbralDiskProjectileEntity.class})
public abstract class FrisbeeProjectileClientMixin {
    @Inject(method = "getItem", at = @At("RETURN"), cancellable = true)
    private void ebFix$copyRenderItem(CallbackInfoReturnable<ItemStack> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ItemStack stack = cir.getReturnValue();
        if (stack != null && !stack.isEmpty()) {
            cir.setReturnValue(stack.copy());
        }
    }
}
