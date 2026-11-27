package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.GetFragmentRangeProcedure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

// 修复碎片偏移范围符号反转：原版 num < 0 ? num + 4 : num - 4 反而把坐标拉向原点，修正为真正避开中心 (-4, 4) 区间
@Mixin(value = GetFragmentRangeProcedure.class, remap = false)
public abstract class GetFragmentRangeProcedureMixin {
    @Inject(method = "execute()D", at = @At("HEAD"), cancellable = true)
    private static void ebFix$pushAwayFromCenter(CallbackInfoReturnable<Double> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        double num = Math.round((ThreadLocalRandom.current().nextDouble() - 0.5) * 12.0);
        cir.setReturnValue(num < 0.0 ? num - 4.0 : num + 4.0);
    }
}
