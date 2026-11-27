package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.CowardiceStopsAttackingProcedure;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复怯懦诅咒拦截攻击：放行 BYPASSES_INVULNERABILITY（如 /kill）、检查取消状态并仅在服务端判定
@Mixin(value = CowardiceStopsAttackingProcedure.class, remap = false)
public abstract class CowardiceStopsAttackingProcedureMixin {
    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeCowardiceBlock(LivingAttackEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity attacker = event.getSource().getEntity();
        if (victim == null || attacker == null || direct != attacker || victim.level().isClientSide()) {
            return;
        }
        if (victim.isAlive() && attacker instanceof LivingEntity livingAttacker
                && livingAttacker.hasEffect(EndlessbiomesModMobEffects.COWARDICE.get())) {
            event.setCanceled(true);
        }
    }
}
