package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.entity.RadonSentinelEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.RadonKillSurroundingThingsProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// 修复 RadonBlock 辐射热点与多重 Bug：MCR-03 专用服崩服、MCR-32 改查 LivingEntity 去排序、修射线初始 (0,0,0) 误判与 Y 偏移、修除零、满抗辐射甲不再触发 0 伤打断、哨兵回血走 heal()
@Mixin(value = RadonKillSurroundingThingsProcedure.class, remap = false)
public abstract class RadonKillSurroundingThingsProcedureMixin {
    @Unique
    private static final TagKey<EntityType<?>> EBFIX$RADON_IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation("endlessbiomes", "radon_immune"));

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$fastSafeRadonRadiation(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF) && !EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        double cx = x + 0.5;
        double cy = y + 0.5;
        double cz = z + 0.5;
        double radius = 7.0;
        double radiusSqr = radius * radius;

        // 先检查半径内是否存在存活生物（避免无人荒地每 20 tick 白发粒子网络包）
        AABB box = new AABB(cx - radius, cy - radius, cz - radius, cx + radius, cy + radius, cz + radius);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);
        if (targets.isEmpty()) {
            return;
        }

        serverLevel.sendParticles(EndlessbiomesModParticleTypes.RADON_PARTICLE.get(), cx, cy, cz, 2, 0.8, 0.8, 0.8, 0.0);

        BlockPos.MutableBlockPos prevPos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos currPos = new BlockPos.MutableBlockPos();
        DamageSource genericSource = new DamageSource(
                serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.GENERIC)
        );

        for (LivingEntity target : targets) {
            if (!EndlessBiomesBugFixHelper.isVulnerableToEffects(target) || target.getType().is(EBFIX$RADON_IMMUNE)) {
                continue;
            }
            double tx = target.getX();
            double ty = target.getY() + target.getBbHeight() * 0.5;
            double tz = target.getZ();
            double dx = tx - cx;
            double dy = ty - cy;
            double dz = tz - cz;
            double distSqr = dx * dx + dy * dy + dz * dz;
            if (distSqr > radiusSqr) {
                continue;
            }
            double distance = Math.sqrt(distSqr);
            boolean blocked = false;
            if (distance > 1.0E-4) {
                double invDist = 1.0 / distance;
                int oldBx = (int) Math.floor(cx);
                int oldBy = (int) Math.floor(cy);
                int oldBz = (int) Math.floor(cz);
                double step = 0.25;
                for (double mag = step; mag <= distance; mag += step) {
                    double sx = cx + mag * invDist * dx;
                    double sy = cy + mag * invDist * dy;
                    double sz = cz + mag * invDist * dz;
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
                continue;
            }

            double damage = (radius + 1.0) / (distance + 1.0);
            if (target instanceof RadonSentinelEntity) {
                if (target.getHealth() > 1.0F) {
                    target.heal((float) (2.0 * damage));
                }
            } else {
                int pieces = EndlessBiomesBugFixHelper.countAnklorArmorPieces(target);
                float finalDmg = (float) Math.max(0.0, damage - damage * (pieces / 3.0));
                if (finalDmg > 0.0F) {
                    serverLevel.sendParticles(EndlessbiomesModParticleTypes.RADON_PARTICLE.get(), tx, target.getY() + 1.0, tz, 2, 0.6, 0.6, 0.6, 0.0);
                    target.hurt(genericSource, finalDmg);
                }
            }
        }
    }
}
