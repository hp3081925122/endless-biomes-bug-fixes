package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.FallingFrisbeeEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.procedures.PlayerPicksUpFrisbeeProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复击打下落飞盘回收：增加服务端校验、事件取消态检测与幂等锁，杜绝落地同刻受击刷盘
@Mixin(value = PlayerPicksUpFrisbeeProcedure.class, remap = false)
public abstract class PlayerPicksUpFrisbeeProcedureMixin {
    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingHurtEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safePickUp(LivingHurtEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof FallingFrisbeeEntity) || entity.isRemoved() || entity.level().isClientSide()) {
            return;
        }
        if (entity.getPersistentData().getBoolean("ebFixDropped")) {
            entity.discard();
            return;
        }
        entity.getPersistentData().putBoolean("ebFixDropped", true);
        entity.discard();
        if (entity.level() instanceof ServerLevel serverLevel && serverLevel.getRandom().nextDouble() <= 0.5) {
            ItemEntity drop = new ItemEntity(
                    serverLevel,
                    entity.getX(), entity.getY(), entity.getZ(),
                    new ItemStack(EndlessbiomesModItems.PENUMBRAL_DISK.get())
            );
            drop.setPickUpDelay(10);
            serverLevel.addFreshEntity(drop);
        }
    }
}
