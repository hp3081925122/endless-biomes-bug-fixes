package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.potion.CowardiceMobEffect;
import net.mcreator.endlessbiomes.potion.DecayMobEffect;
import net.mcreator.endlessbiomes.potion.ToughDirtMobEffect;
import net.mcreator.endlessbiomes.potion.TruthMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 B1-19：4 个纯标记药水效果覆写 isDurationEffectTick -> true 造成的每 tick 空转虚调用
@Mixin({CowardiceMobEffect.class, DecayMobEffect.class, ToughDirtMobEffect.class, TruthMobEffect.class})
public abstract class StaticMobEffectNoTickMixin {
    @Inject(method = "isDurationEffectTick", at = @At("HEAD"), cancellable = true)
    private void ebFix$noOpTick(int duration, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            cir.setReturnValue(false);
        }
    }
}
