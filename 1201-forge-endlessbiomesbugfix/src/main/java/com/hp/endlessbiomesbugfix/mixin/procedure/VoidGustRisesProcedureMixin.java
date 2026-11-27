package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.VoidGustRisesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

// 修复 P0 性能核弹 + MCR-03：消除服务端每玩家每 tick 48,000 次方块空查（ServerLevel#addParticle 为空操作）、零风速短路、修正 wind.scale 丢返回值与专用服崩服
@Mixin(value = VoidGustRisesProcedure.class, remap = false)
public abstract class VoidGustRisesProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$fastServerSafeVoidGust(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF) && !EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || entity.level().dimension() != Level.END) {
            return;
        }
        double riseChance = GetVoidRiseChanceProcedure.execute(world);
        if (riseChance <= 1.0E-6) {
            // 虚空平静期直接早退，彻底省去所有风力与粒子扫描
            return;
        }
        double midY = y + 0.5 * entity.getBbHeight();

        if (EndlessBiomesBugFixHelper.isVulnerableToEffects(entity)) {
            if (!(entity instanceof Player player && player.getAbilities().flying)) {
                Vec3 wind = VoidGustRisesProcedure.getWind(world, x, midY, z, riseChance);
                if (wind.lengthSqr() > 1.0E-8) {
                    entity.push(wind.x, wind.y, wind.z);
                }
            }
        }

        // 粒子循环仅允许在客户端执行！原代码在服务端空跑 320 * 150 = 48,000 次 isEmptyBlock 仅调空实现 ServerLevel#addParticle
        if (world.isClientSide() && entity instanceof Player) {
            int count = EndlessBiomesBugFixConfig.getIntSafe(EndlessBiomesBugFixConfig.VOID_GUST_CLIENT_PARTICLE_COUNT);
            if (count <= 0) {
                return;
            }
            RandomSource rand = world.getRandom();
            double range = 80.0;
            for (int i = 0; i < count; i++) {
                double dx = rand.nextDouble() * 2.0 - 1.0;
                double dy = rand.nextDouble() * 2.0 - 1.0;
                double dz = rand.nextDouble() * 2.0 - 1.0;
                double lenSqr = dx * dx + dy * dy + dz * dz;
                if (lenSqr < 1.0E-6) {
                    continue;
                }
                double invLen = 1.0 / Math.sqrt(lenSqr);
                double dist = range * Math.pow(rand.nextDouble(), 0.6);
                double px = x + dx * invLen * dist;
                double py = midY + dy * invLen * dist;
                double pz = z + dz * invLen * dist;
                if (py > 100.0) {
                    continue;
                }
                Vec3 wind = VoidGustRisesProcedure.getWind(world, px, py, pz, riseChance);
                if (wind.lengthSqr() >= 0.0036) {
                    world.addParticle(EndlessbiomesModParticleTypes.VOID_RISE.get(), px, py, pz, wind.x, wind.y, wind.z);
                }
            }
        }
    }

    @Inject(method = "getWind(Lnet/minecraft/world/level/LevelAccessor;DDDD)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private static void ebFix$shortCircuitGetWind(LevelAccessor world, double x, double y, double z, double riseChance, CallbackInfoReturnable<Vec3> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        cir.cancel();
        if (world == null || riseChance <= 1.0E-6 || y > 100.0) {
            cir.setReturnValue(Vec3.ZERO);
            return;
        }
        // 优先计算 rawStrength，低于阈值 0.7 直接短路（跳过 3 次 3D 噪声与 150 步方块射线！）
        long time = world.getLevelData().getGameTime();
        double rawStrength = (VoidGustRisesProcedure.generatorS.getValue(x * 0.02F, (y + (double) time * 0.002) * 0.004F, z * 0.02F) + 1.0) * 0.5;
        if (rawStrength <= 0.7) {
            cir.setReturnValue(Vec3.ZERO);
            return;
        }
        double windStrength = riseChance * (rawStrength - 0.7) / 0.3;
        double trailOff = y > 60.0 ? 1.0 - (y - 60.0) / 40.0 : 1.0;
        double scaleFactor = 0.3 * windStrength * windStrength * trailOff;
        if (scaleFactor <= 1.0E-6) {
            cir.setReturnValue(Vec3.ZERO);
            return;
        }

        double wx = VoidGustRisesProcedure.generatorX.getValue(x * 0.02F, y * 0.02F, z * 0.02F);
        double wy = 10.0 * (VoidGustRisesProcedure.generatorY.getValue(x * 0.02F, y * 0.02F, z * 0.02F) + 1.0) * 0.5;
        double wz = VoidGustRisesProcedure.generatorZ.getValue(x * 0.02F, y * 0.02F, z * 0.02F);
        Vec3 rawDir = new Vec3(wx, wy, wz);
        if (rawDir.lengthSqr() < 1.0E-8) {
            cir.setReturnValue(Vec3.ZERO);
            return;
        }
        Vec3 unit = rawDir.normalize();
        Vec3 wind = unit.scale(scaleFactor);
        Vec3 back = unit.reverse();

        double distance = 0.0;
        double cx = x;
        double cy = y;
        double cz = z;
        // 复用单一 MutableBlockPos 并限制在已加载区块内，将步长设为 0.5 格（最大 100 步覆盖 50 格）
        double step = 0.5;
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 100; i++) {
            int bx = (int) Math.floor(cx);
            int by = (int) Math.floor(cy);
            int bz = (int) Math.floor(cz);
            mpos.set(bx, by, bz);
            if (!world.hasChunkAt(mpos) || !world.isEmptyBlock(mpos)) {
                break;
            }
            distance += step;
            cx += step * back.x;
            cy += step * back.y;
            cz += step * back.z;
        }

        if (distance < 30.0) {
            cir.setReturnValue(Vec3.ZERO);
            return;
        }
        if (distance < 50.0) {
            // 修正原代码 L136 丢弃不可变 Vec3.scale 返回值的 Bug
            wind = wind.scale((distance - 30.0) / 20.0);
        }
        cir.setReturnValue(wind);
    }
}
