package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.AnklorFloatProcedure;
import net.mcreator.endlessbiomes.procedures.InPenumbralForestAndOutsideClearingProcedure;
import net.mcreator.endlessbiomes.procedures.InPenumbralForestInsideClearingProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 Anklor 悬浮过程：仅服务端执行、适配动态世界最低高度 getMinBuildHeight、限幅垂直速度与避免每刻 50 次 BlockPos 分配
@Mixin(value = AnklorFloatProcedure.class, remap = false)
public abstract class AnklorFloatProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeAnklorFloat(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || entity == null || !(world instanceof Level level)) {
            return;
        }

        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int baseY = Mth.floor(y);
        int minY = level.getMinBuildHeight();
        int hoverHeight = 1;
        boolean inVoid = false;
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        for (int i = 0; i < 50; i++) {
            int checkY = baseY - hoverHeight;
            if (checkY <= minY) {
                inVoid = true;
                break;
            }
            probe.set(bx, checkY, bz);
            if (!level.isEmptyBlock(probe)) {
                break;
            }
            hoverHeight++;
        }

        if (inVoid) {
            return;
        }

        double vyDelta = 0.0;
        if (InPenumbralForestInsideClearingProcedure.execute(level, x, y, z)) {
            if (hoverHeight <= 1) {
                vyDelta = 0.01;
            } else if (hoverHeight >= 6) {
                vyDelta = -0.01;
            }
        } else if (InPenumbralForestAndOutsideClearingProcedure.execute(level, x, y, z)) {
            if (hoverHeight <= 5) {
                vyDelta = 0.01;
            } else if (hoverHeight >= 12) {
                vyDelta = -0.01;
            }
        }

        if (vyDelta != 0.0) {
            Vec3 cur = entity.getDeltaMovement();
            double nextY = Mth.clamp(cur.y + vyDelta, -0.35, 0.35);
            entity.setDeltaMovement(cur.x, nextY, cur.z);
        }
    }
}
