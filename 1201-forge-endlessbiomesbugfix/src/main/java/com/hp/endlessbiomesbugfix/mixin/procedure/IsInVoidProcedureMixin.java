package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.IsInVoidProcedure;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 IsInVoidProcedure 硬编码仅主世界底高 -64 的问题，改用真实维度最小高度 getMinBuildHeight()
@Mixin(value = IsInVoidProcedure.class, remap = false)
public abstract class IsInVoidProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;D)Z", at = @At("HEAD"), cancellable = true)
    private static void ebFix$useRealMinBuildHeight(LevelAccessor world, double y, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        double worldBase = world instanceof Level level ? level.getMinBuildHeight() : 0.0;
        cir.setReturnValue(y <= worldBase + 15.0);
    }
}
