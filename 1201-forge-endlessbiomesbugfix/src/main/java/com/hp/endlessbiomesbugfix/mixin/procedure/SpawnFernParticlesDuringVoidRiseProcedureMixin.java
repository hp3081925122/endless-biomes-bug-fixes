package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.SpawnFernParticlesDuringVoidRiseProcedure;
import net.mcreator.endlessbiomes.procedures.SpawnFernParticlesProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 SpawnFernParticlesDuringVoidRiseProcedure 错判 amplifier >= 1 导致正常 TRUTH I (amplifier==0) 100% 永不触发的 Bug
@Mixin(value = SpawnFernParticlesDuringVoidRiseProcedure.class, remap = false)
public abstract class SpawnFernParticlesDuringVoidRiseProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$checkHasTruthEffect(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (living.hasEffect(EndlessbiomesModMobEffects.TRUTH.get()) && GetVoidRiseChanceProcedure.execute(world) > 0.0) {
            SpawnFernParticlesProcedure.execute(world, x, y, z);
        }
    }
}
