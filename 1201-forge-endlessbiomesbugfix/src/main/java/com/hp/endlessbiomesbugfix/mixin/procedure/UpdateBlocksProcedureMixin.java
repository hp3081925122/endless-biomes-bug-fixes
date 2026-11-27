package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.UpdateBlocksProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 P0 性能核弹（MCR-33 & MCR-35）：BlockTickerEntity 双端每 tick 同步扫 64^3 = 262,144 格，改为仅服务端按 LevelChunkSection 调色板快查并幂等销毁
@Mixin(value = UpdateBlocksProcedure.class, remap = false)
public abstract class UpdateBlocksProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$fastWakeRadonBlocks(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide() || entity.isRemoved()) {
            return;
        }
        entity.discard();
        if (world instanceof ServerLevel serverLevel) {
            EndlessBiomesBugFixHelper.wakeNearbyRadonBlocks(serverLevel, x, y, z, 24);
        }
    }
}
