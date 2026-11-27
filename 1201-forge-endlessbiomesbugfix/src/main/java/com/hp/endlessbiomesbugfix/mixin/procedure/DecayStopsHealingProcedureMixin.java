package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.DecayStopsHealingProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 MCR-03：移除 DecayStopsHealingProcedure 客户端硬引用，并修复冒险模式与怪物/Boss 免疫 Decay 禁疗的缺陷
@Mixin(value = DecayStopsHealingProcedure.class, remap = false)
public abstract class DecayStopsHealingProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;D)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$serverSafeDecay(@Nullable Event event, Entity entity, double amount, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        if (living.hasEffect(EndlessbiomesModMobEffects.DECAY.get()) && EndlessBiomesBugFixHelper.isVulnerableToEffects(living)) {
            if (event != null && event.isCancelable()) {
                event.setCanceled(true);
            }
        }
    }
}
