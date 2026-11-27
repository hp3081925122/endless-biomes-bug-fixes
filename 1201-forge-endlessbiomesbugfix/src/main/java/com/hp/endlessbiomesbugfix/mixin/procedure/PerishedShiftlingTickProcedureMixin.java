package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEntities;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.PerishedShiftlingTickProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 PerishedShiftling 离水复原：纯服务端、isRemoved 幂等锁、补齐未走 finalizeSpawn 时的默认 waterResistance、继承命名与血量比例
@Mixin(value = PerishedShiftlingTickProcedure.class, remap = false)
public abstract class PerishedShiftlingTickProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeRevive(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || entity == null || entity.isRemoved() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        CompoundTag data = entity.getPersistentData();
        if (!data.contains("waterResistance") || data.getDouble("waterResistance") <= 0.0) {
            data.putDouble("waterResistance", 3600.0 + serverLevel.getRandom().nextInt(2401));
        }

        if (entity.isInWaterRainOrBubble()) {
            data.putDouble("ticksOutOfWater", 0.0);
        } else if (data.getDouble("ticksOutOfWater") > data.getDouble("waterResistance")) {
            float healthRatio = entity instanceof LivingEntity living && living.getMaxHealth() > 0.0F
                    ? living.getHealth() / living.getMaxHealth()
                    : 1.0F;
            boolean persistent = entity instanceof Mob mob && mob.isPersistenceRequired();

            entity.discard();
            Entity spawned = EndlessbiomesModEntities.SHIFTLING.get().spawn(
                    serverLevel, BlockPos.containing(x, y, z), MobSpawnType.CONVERSION
            );
            if (spawned != null) {
                spawned.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
                if (entity.hasCustomName()) {
                    spawned.setCustomName(entity.getCustomName());
                    spawned.setCustomNameVisible(entity.isCustomNameVisible());
                }
                if (spawned instanceof Mob spawnedMob && persistent) {
                    spawnedMob.setPersistenceRequired();
                }
                if (spawned instanceof LivingEntity spawnedLiving) {
                    spawnedLiving.setHealth(Math.max(1.0F, spawnedLiving.getMaxHealth() * healthRatio));
                }
            }
        } else {
            double step = serverLevel.getRandom().nextDouble() <= GetVoidRiseChanceProcedure.execute(serverLevel) ? 3.0 : 1.0;
            data.putDouble("ticksOutOfWater", data.getDouble("ticksOutOfWater") + step);
        }
    }
}
