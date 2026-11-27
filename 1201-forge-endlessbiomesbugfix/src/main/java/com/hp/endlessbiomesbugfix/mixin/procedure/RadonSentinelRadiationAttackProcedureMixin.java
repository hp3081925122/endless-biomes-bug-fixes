package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.RadonSentinelRadiationAttackProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 RadonSentinelRadiationAttackProcedure：MCR-03 专用服崩服、L98 跨格 == 写反致屏蔽墙失效、起点错加 +0.5、满甲 0 伤与无攻击者归因
@Mixin(value = RadonSentinelRadiationAttackProcedure.class, remap = false)
public abstract class RadonSentinelRadiationAttackProcedureMixin {
    @Unique
    private static final TagKey<EntityType<?>> EBFIX$RADON_IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("endlessbiomes", "radon_immune"));

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSentinelRadiation(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF) && !EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel) || !(entity instanceof Mob mob)) {
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || !EndlessBiomesBugFixHelper.isVulnerableToEffects(target) || target.getType().is(EBFIX$RADON_IMMUNE)) {
            return;
        }

        double ox = mob.getX();
        double oy = mob.getY() + 1.5;
        double oz = mob.getZ();
        double tx = target.getX();
        double ty = target.getY() + target.getBbHeight() * 0.5;
        double tz = target.getZ();
        double dx = tx - ox;
        double dy = ty - oy;
        double dz = tz - oz;
        double distSqr = dx * dx + dy * dy + dz * dz;
        if (distSqr > 144.0) {
            return;
        }

        serverLevel.sendParticles(EndlessbiomesModParticleTypes.RADON_PARTICLE.get(), ox, oy, oz, 3, 0.8, 0.8, 0.8, 0.0);

        double distance = Math.sqrt(distSqr);
        boolean blocked = false;
        if (distance > 1.0E-4) {
            double invDist = 1.0 / distance;
            int oldBx = (int) Math.floor(ox);
            int oldBy = (int) Math.floor(oy);
            int oldBz = (int) Math.floor(oz);
            BlockPos.MutableBlockPos prevPos = new BlockPos.MutableBlockPos();
            BlockPos.MutableBlockPos currPos = new BlockPos.MutableBlockPos();
            double step = 0.25;
            for (double mag = step; mag <= distance; mag += step) {
                double sx = ox + mag * invDist * dx;
                double sy = oy + mag * invDist * dy;
                double sz = oz + mag * invDist * dz;
                int bx = (int) Math.floor(sx);
                int by = (int) Math.floor(sy);
                int bz = (int) Math.floor(sz);
                if (bx != oldBx || by != oldBy || bz != oldBz) {
                    Direction face = Direction.NORTH;
                    if (bx < oldBx) {
                        face = Direction.WEST;
                    } else if (bx > oldBx) {
                        face = Direction.EAST;
                    } else if (bz < oldBz) {
                        face = Direction.NORTH;
                    } else if (bz > oldBz) {
                        face = Direction.SOUTH;
                    } else if (by < oldBy) {
                        face = Direction.DOWN;
                    } else if (by > oldBy) {
                        face = Direction.UP;
                    }
                    prevPos.set(oldBx, oldBy, oldBz);
                    currPos.set(bx, by, bz);
                    BlockState prevState = serverLevel.getBlockState(prevPos);
                    BlockState currState = serverLevel.getBlockState(currPos);
                    if ((prevState.is(EndlessBiomesBugFixHelper.TAG_ABSORBERS) && prevState.isFaceSturdy(serverLevel, prevPos, face))
                            || (currState.is(EndlessBiomesBugFixHelper.TAG_ABSORBERS) && currState.isFaceSturdy(serverLevel, currPos, face.getOpposite()))) {
                        blocked = true;
                        break;
                    }
                    oldBx = bx;
                    oldBy = by;
                    oldBz = bz;
                }
            }
        }

        if (blocked) {
            return;
        }
        int pieces = EndlessBiomesBugFixHelper.countAnklorArmorPieces(target);
        float finalDmg = (float) Math.max(0.0, 4.0 - 4.0 * (pieces / 4.0));
        if (finalDmg > 0.0F) {
            serverLevel.sendParticles(EndlessbiomesModParticleTypes.RADON_PARTICLE.get(), tx, ty, tz, 2, 0.6, 0.6, 0.6, 0.0);
            DamageSource src = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC),
                    mob
            );
            target.hurt(src, finalDmg);
        }
    }
}
