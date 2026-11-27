package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.ResetEndAltarTicksOnSpawnProcedure;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-36：不再对全部实体（掉落物/箭矢/经验球/已存档实体）在加入世界时强制写入 endAltarTicks NBT
@Mixin(value = ResetEndAltarTicksOnSpawnProcedure.class, remap = false)
public abstract class ResetEndAltarTicksOnSpawnProcedureMixin {
    @Inject(method = "onEntitySpawned(Lnet/minecraftforge/event/entity/EntityJoinLevelEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$onlyInitFreshPlayers(EntityJoinLevelEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.getLevel().isClientSide() || event.loadedFromDisk()) {
            return;
        }
        if (event.getEntity() instanceof Player player) {
            player.getPersistentData().putDouble("endAltarTicks", 90.0);
        }
    }
}
