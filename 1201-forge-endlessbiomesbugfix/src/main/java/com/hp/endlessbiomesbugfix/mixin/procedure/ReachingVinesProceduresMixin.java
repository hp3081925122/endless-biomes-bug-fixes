package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.CanReachingVinesBePlacedProcedure;
import net.mcreator.endlessbiomes.procedures.ReachingVinesAddedProcedure;
import net.mcreator.endlessbiomes.procedures.ReachingVinesNeighbourChangesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复垂悬蔓放置与邻块更新：仅服务端执行，且方块形态未改变时跳过冗余 setBlock 避免邻块更新风暴
@Mixin(value = {ReachingVinesAddedProcedure.class, ReachingVinesNeighbourChangesProcedure.class}, remap = false)
public abstract class ReachingVinesProceduresMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeReachingVines(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }
        if (!CanReachingVinesBePlacedProcedure.execute(world, x, y, z)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState below = world.getBlockState(pos.below());
        boolean hasBelow = below.is(EndlessbiomesModBlocks.REACHING_MARULA.get())
                || below.is(EndlessbiomesModBlocks.REACHING_VINES_END.get())
                || below.is(EndlessbiomesModBlocks.REACHING_VINES.get());
        Block desired = hasBelow ? EndlessbiomesModBlocks.REACHING_VINES.get() : EndlessbiomesModBlocks.REACHING_VINES_END.get();
        if (!world.getBlockState(pos).is(desired)) {
            world.setBlock(pos, desired.defaultBlockState(), 3);
        }
    }
}
