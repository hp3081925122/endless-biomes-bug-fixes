package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.PenumbralSpringPadExtendedUpdateTickProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复弹簧垫回缩过程在客户端无效执行 setBlock 与重复发声的问题
@Mixin(value = PenumbralSpringPadExtendedUpdateTickProcedure.class, remap = false)
public abstract class PenumbralSpringPadExtendedUpdateTickProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$serverOnlyRetract(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE) && (world == null || world.isClientSide())) {
            ci.cancel();
        }
    }
}
