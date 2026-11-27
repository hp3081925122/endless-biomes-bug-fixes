package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.CanSeeVoidProcedure;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.VoidRisesProcedure;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 VoidRisesProcedure 服务端每 tick 空跑 30 次 CanSeeVoid + 90 个 RandomSource 分配、L47 大小写坐标错位与 Y<-1 概率反转
@Mixin(value = VoidRisesProcedure.class, remap = false)
public abstract class VoidRisesProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$clientOnlyVoidRiseParticles(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        // 粒子仅在客户端生成
        if (world == null || !world.isClientSide() || entity == null || entity.level().dimension() != Level.END) {
            return;
        }
        double riseChance = GetVoidRiseChanceProcedure.execute(world);
        if (riseChance <= 1.0E-6) {
            return;
        }
        RandomSource rand = world.getRandom();
        for (int i = 0; i < 30; i++) {
            double px = x + Mth.nextInt(rand, -30, 30);
            double py = y + Mth.nextInt(rand, -10, 10);
            double pz = z + Mth.nextInt(rand, -30, 30);
            double heightFactor = py <= 0.0 ? 1.0 : Math.min(1.0, 50.0 / (py + 1.0));
            if (rand.nextDouble() < heightFactor * riseChance && CanSeeVoidProcedure.execute(world, px, py, pz)) {
                world.addParticle(EndlessbiomesModParticleTypes.VOID_RISE.get(), px, py, pz, 0.0, 0.25, 0.0);
            }
        }
    }
}
