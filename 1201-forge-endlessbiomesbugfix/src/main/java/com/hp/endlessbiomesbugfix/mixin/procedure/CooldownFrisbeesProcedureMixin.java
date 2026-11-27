package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.CooldownFrisbeesProcedure;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复创造模式投掷战斗飞盘也被强加 30 刻冷却的问题
@Mixin(value = CooldownFrisbeesProcedure.class, remap = false)
public abstract class CooldownFrisbeesProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$skipCreativeCooldown(Entity entity, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES) && EndlessBiomesBugFixHelper.isCreativePlayer(entity)) {
            ci.cancel();
        }
    }
}
