package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.RadonPreventsSpawningProcedure;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 拦截空转的全局 EntityJoinLevelEvent 监听器，减少每实体加入世界的无意义分发开销
@Mixin(value = RadonPreventsSpawningProcedure.class, remap = false)
public abstract class RadonPreventsSpawningProcedureMixin {
    @Inject(method = "onEntitySpawned(Lnet/minecraftforge/event/entity/EntityJoinLevelEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$skipNoopListener(EntityJoinLevelEvent event, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            ci.cancel();
        }
    }
}
