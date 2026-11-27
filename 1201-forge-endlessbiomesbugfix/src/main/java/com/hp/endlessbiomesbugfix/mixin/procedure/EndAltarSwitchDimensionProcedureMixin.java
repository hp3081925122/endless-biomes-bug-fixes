package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.EndAltarSwitchDimensionProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-46：移除 EndAltarSwitchDimensionProcedure 错误发送 ClientboundGameEventPacket.WIN_GAME 包、禁止非玩家误置 altarVwoop，并直接安全切维定位祭坛
@Mixin(value = EndAltarSwitchDimensionProcedure.class, remap = false)
public abstract class EndAltarSwitchDimensionProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeEndAltarSwitch(LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        EndlessBiomesBugFixHelper.switchOverworldEndSafely(world, entity, true);
    }
}
