package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.WeightEffectTickProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-03：移除 WeightEffectTickProcedure 的 Minecraft.getInstance() 客户端硬引用，并修复冒险模式与怪物免疫重压效果的缺陷
@Mixin(value = WeightEffectTickProcedure.class, remap = false)
public abstract class WeightEffectTickProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$serverSafeWeightTick(Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (!EndlessBiomesBugFixHelper.isVulnerableToEffects(entity)) {
            return;
        }
        if (entity instanceof Player player && player.getAbilities().flying) {
            return;
        }
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x, motion.y - 0.03, motion.z);
    }
}
