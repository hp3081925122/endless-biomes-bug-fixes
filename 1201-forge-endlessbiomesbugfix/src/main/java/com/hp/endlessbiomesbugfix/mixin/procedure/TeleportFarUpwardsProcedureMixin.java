package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.TeleportFarUpwardsProcedure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 TeleportFarUpwardsProcedure 无上限跨区块搜索死循环（虚空海 Watchdog 崩服与客户端假死），改为有界螺旋安全查找 + 兜底平台
@Mixin(value = TeleportFarUpwardsProcedure.class, remap = false)
public abstract class TeleportFarUpwardsProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$boundedSafeTeleportUp(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 landing = EndlessBiomesBugFixHelper.findOrBuildSafeLanding(serverLevel, x, z, 64, true);
        entity.fallDistance = 0.0F;
        entity.setDeltaMovement(Vec3.ZERO);
        entity.teleportTo(landing.x, landing.y, landing.z);
        if (entity instanceof ServerPlayer sp) {
            sp.connection.teleport(landing.x, landing.y, landing.z, entity.getYRot(), entity.getXRot());
        }
        serverLevel.sendParticles(EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(), landing.x, landing.y, landing.z, 10, 2.0, 2.0, 2.0, 1.0);
    }
}
