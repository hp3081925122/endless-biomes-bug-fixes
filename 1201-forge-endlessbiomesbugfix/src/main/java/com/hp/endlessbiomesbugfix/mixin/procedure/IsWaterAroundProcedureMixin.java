package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.IsWaterAroundProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 IsWaterAroundProcedure：使用 FluidTags.WATER 兼容含水方块并消除 6 次 BlockPos 临时分配
@Mixin(value = IsWaterAroundProcedure.class, remap = false)
public abstract class IsWaterAroundProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)Z", at = @At("HEAD"), cancellable = true)
    private static void ebFix$checkWaterFluidTag(LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        if (world == null) {
            cir.setReturnValue(false);
            return;
        }
        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (Direction dir : Direction.values()) {
            probe.set(bx + dir.getStepX(), by + dir.getStepY(), bz + dir.getStepZ());
            if (world.getFluidState(probe).is(FluidTags.WATER)) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
