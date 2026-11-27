package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.SentinelSetAttackTicksProcedure;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 拦截空转的全局 LivingAttackEvent 监听器，消除每次攻击的无意义调用
@Mixin(value = SentinelSetAttackTicksProcedure.class, remap = false)
public abstract class SentinelSetAttackTicksProcedureMixin {
    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$skipNoopListener(LivingAttackEvent event, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            ci.cancel();
        }
    }
}
