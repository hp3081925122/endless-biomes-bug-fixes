package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.SetEndlessBiomeSeedProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 B1-04：64 位种子强转 double 致 SimplexNoise int 饱和输出恒 0.0 引发 /weather void_rise 永久死循环崩服，以及跨档静态 tickDiff 污染
@Mixin(value = GetVoidRiseChanceProcedure.class, remap = false)
public abstract class GetVoidRiseChanceProcedureMixin {
    @Shadow
    public static double localSeedCopy;

    @Shadow
    private static long tickDiff;

    static {
        EndlessBiomesBugFixHelper.registerServerStopHook(() -> tickDiff = 0L);
    }

    @Unique
    private static double ebFix$computeChance(LevelAccessor world, long offset) {
        if (world == null || SetEndlessBiomeSeedProcedure.generator == null) {
            return 0.0;
        }
        // 确保切片 Y 永远在安全区间内（避免外部代码把 64 位种子写回 localSeedCopy）
        double sliceY = localSeedCopy;
        if (!Double.isFinite(sliceY) || Math.abs(sliceY) > 100000.0) {
            sliceY = EndlessBiomesBugFixHelper.getSafeNoiseSliceY();
            localSeedCopy = sliceY;
        }
        long ticks = world.getLevelData().getGameTime() + offset;
        // 将时间坐标按大周期折叠防极大 tick 下浮点精度坍塌
        double x = (double) (ticks % 2_000_000_000L) * 3.0E-5;
        double noise = SetEndlessBiomeSeedProcedure.generator.getValue(x, sliceY);
        double chance = 5.0 * (noise / 0.3 - 2.0);
        return Math.max(Math.min(chance, 1.0), 0.0);
    }

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;)D", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeExecute(LevelAccessor world, CallbackInfoReturnable<Double> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(world);
        cir.setReturnValue(ebFix$computeChance(world, tickDiff));
    }

    @Inject(method = "incrementToRise(Lnet/minecraft/world/level/LevelAccessor;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$boundedIncrementToRise(LevelAccessor world, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (world == null) {
            return;
        }
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(world);
        if (ebFix$computeChance(world, tickDiff) > 1.0E-5) {
            return;
        }
        // 粗步长 + 有界上限搜索，杜绝 Watchdog 死循环
        long base = tickDiff;
        for (int step = 1; step <= 20000; step++) {
            long candidate = base + (long) step * 200L;
            if (ebFix$computeChance(world, candidate) > 1.0E-5) {
                // 回退微调找到精确上升沿
                long refined = candidate - 200L;
                while (refined < candidate && ebFix$computeChance(world, refined) <= 1.0E-5) {
                    refined += 5L;
                }
                tickDiff = refined;
                return;
            }
        }
    }

    @Inject(method = "incrementToStill(Lnet/minecraft/world/level/LevelAccessor;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$boundedIncrementToStill(LevelAccessor world, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (world == null) {
            return;
        }
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(world);
        if (ebFix$computeChance(world, tickDiff) <= 1.0E-5) {
            return;
        }
        long base = tickDiff;
        for (int step = 1; step <= 20000; step++) {
            long candidate = base + (long) step * 200L;
            if (ebFix$computeChance(world, candidate) <= 1.0E-5) {
                long refined = candidate - 200L;
                while (refined < candidate && ebFix$computeChance(world, refined) > 1.0E-5) {
                    refined += 5L;
                }
                tickDiff = refined;
                return;
            }
        }
    }
}
