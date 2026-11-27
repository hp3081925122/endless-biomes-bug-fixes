package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.ResetEndAltarTicksProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 优化全局 LivingTickEvent：仅在服务端对带 endAltarTicks 且处于计时中的玩家检测，消除对全部生物每刻查询方块状态
@Mixin(value = ResetEndAltarTicksProcedure.class, remap = false)
public abstract class ResetEndAltarTicksProcedureMixin {
    @Inject(method = "onEntityTick(Lnet/minecraftforge/event/entity/living/LivingEvent$LivingTickEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$fastSkipNonAltarEntities(LivingEvent.LivingTickEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide() || !(entity instanceof Player)) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        if (!data.contains("endAltarTicks")) {
            return;
        }
        double ticks = data.getDouble("endAltarTicks");
        if (ticks != 90.0) {
            BlockPos pos = entity.blockPosition();
            if (!entity.level().getBlockState(pos).is(EndlessbiomesModBlocks.END_ALTAR.get())) {
                data.putDouble("endAltarTicks", 90.0);
            }
        }
    }
}
