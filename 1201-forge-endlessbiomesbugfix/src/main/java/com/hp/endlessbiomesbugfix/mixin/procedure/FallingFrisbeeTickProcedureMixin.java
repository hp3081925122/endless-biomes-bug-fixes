package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.procedures.FallingFrisbeeTickProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复下落飞盘实体刻更新：isRemoved 幂等锁防双重掉落、超过 600 刻超时安全回收防实体泄漏
@Mixin(value = FallingFrisbeeTickProcedure.class, remap = false)
public abstract class FallingFrisbeeTickProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeFallingFrisbee(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (entity == null || entity.isRemoved()) {
            return;
        }

        Vec3 vel = entity.getDeltaMovement();
        entity.setDeltaMovement(vel.x, Math.min(0.25, vel.y + 0.07), vel.z);

        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity.onGround() || entity.tickCount > 600) {
            if (entity.getPersistentData().getBoolean("ebFixDropped")) {
                entity.discard();
                return;
            }
            entity.getPersistentData().putBoolean("ebFixDropped", true);
            entity.discard();
            if (entity.onGround() && serverLevel.getRandom().nextDouble() <= 0.5) {
                ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(EndlessbiomesModItems.PENUMBRAL_DISK.get()));
                drop.setPickUpDelay(10);
                serverLevel.addFreshEntity(drop);
            }
        }
    }
}
