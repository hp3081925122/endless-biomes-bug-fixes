package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEntities;
import net.mcreator.endlessbiomes.procedures.ShiftlingPerishesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 Shiftling 遇水转化与回血：纯服务端执行、isRemoved 幂等锁（防一变二）、继承命名/持久化/血量比例、改用 heal(1.0F)
@Mixin(value = ShiftlingPerishesProcedure.class, remap = false)
public abstract class ShiftlingPerishesProcedureMixin {
    private static final ResourceLocation SOUND_TWISTED_DEATH = new ResourceLocation("endlessbiomes:twistedblockdeath");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safePerish(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || entity == null || entity.isRemoved() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        if (entity.isInWaterRainOrBubble()) {
            double ticks = entity.getPersistentData().getDouble("ticksInWater") + 1.0;
            entity.getPersistentData().putDouble("ticksInWater", ticks);
            if (ticks > 20.0) {
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TWISTED_DEATH);
                if (sound != null) {
                    serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 1.0F, 1.0F);
                }
                float healthRatio = entity instanceof LivingEntity living && living.getMaxHealth() > 0.0F
                        ? living.getHealth() / living.getMaxHealth()
                        : 1.0F;
                boolean persistent = entity instanceof Mob mob && mob.isPersistenceRequired();

                entity.discard();
                Entity spawned = EndlessbiomesModEntities.PERISHED_SHIFTLING.get().spawn(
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
            }
        } else {
            entity.getPersistentData().putDouble("ticksInWater", 0.0);
            double regenTicks = entity.getPersistentData().getDouble("regenTicks") + 1.0;
            entity.getPersistentData().putDouble("regenTicks", regenTicks);
            if (entity instanceof LivingEntity living
                    && living.isAlive()
                    && living.getHealth() > 1.0F
                    && living.getHealth() < living.getMaxHealth()
                    && regenTicks % 20.0 == 5.0) {
                living.heal(1.0F);
            }
        }
    }
}
