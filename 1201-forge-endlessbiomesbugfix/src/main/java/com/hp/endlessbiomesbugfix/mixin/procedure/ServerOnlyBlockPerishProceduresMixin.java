package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.BreakIfNotOnPenumbralMossProcedure;
import net.mcreator.endlessbiomes.procedures.BreakIfNotOnSolidBlockProcedure;
import net.mcreator.endlessbiomes.procedures.TwistedCanopyPerishesProcedure;
import net.mcreator.endlessbiomes.procedures.TwistedCoralPerishesProcedure;
import net.mcreator.endlessbiomes.procedures.TwistedMossPerishesProcedure;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 拦截 5 个邻块/枯萎更新过程在客户端侧执行幽灵 setBlock、dropResources 与重复音效（MCR-35）
@Mixin(value = {
        TwistedCanopyPerishesProcedure.class,
        TwistedCoralPerishesProcedure.class,
        TwistedMossPerishesProcedure.class,
        BreakIfNotOnPenumbralMossProcedure.class,
        BreakIfNotOnSolidBlockProcedure.class
}, remap = false)
public abstract class ServerOnlyBlockPerishProceduresMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$serverOnlyBlockMutate(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE) && (world == null || world.isClientSide())) {
            ci.cancel();
        }
    }
}
