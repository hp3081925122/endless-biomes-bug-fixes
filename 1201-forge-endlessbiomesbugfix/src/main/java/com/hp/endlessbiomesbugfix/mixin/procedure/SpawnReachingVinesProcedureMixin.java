package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.ReachingVinesNeighbourChangesProcedure;
import net.mcreator.endlessbiomes.procedures.SpawnReachingVinesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复垂悬蔓世界生成：提炼随机长度到循环外、校验最低建筑高度、使用标志位 2
@Mixin(value = SpawnReachingVinesProcedure.class, remap = false)
public abstract class SpawnReachingVinesProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)Z", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSpawnReachingVines(LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        if (world == null || world.isClientSide()) {
            cir.setReturnValue(false);
            return;
        }

        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        world.setBlock(new BlockPos(bx, by, bz), Blocks.AIR.defaultBlockState(), 2);

        BlockState vineState = EndlessbiomesModBlocks.REACHING_VINES.get().defaultBlockState();
        int minY = world.getMinBuildHeight() + 1;
        int maxHeight = 40;
        int curY = Math.max(minY, 1);

        while (curY < maxHeight) {
            BlockPos probe = new BlockPos(bx, curY, bz);
            if (world.isEmptyBlock(probe) && vineState.canSurvive(world, probe)) {
                break;
            }
            curY++;
        }

        RandomSource random = world.getRandom();
        BlockPos startPos = new BlockPos(bx, curY, bz);
        if (curY < maxHeight && world.isEmptyBlock(startPos) && world.getBlockState(startPos.above()).canOcclude()) {
            int length = Mth.nextInt(random, 2, 6);
            for (int i = 0; i < length && curY > minY; i++) {
                BlockPos pos = new BlockPos(bx, curY, bz);
                world.setBlock(pos, vineState, 2);
                curY--;
                BlockPos next = new BlockPos(bx, curY, bz);
                if (!world.isEmptyBlock(next) || !vineState.canSurvive(world, next)) {
                    break;
                }
            }
        }

        BlockPos tipPos = new BlockPos(bx, curY, bz);
        if (curY >= minY && world.isEmptyBlock(tipPos) && vineState.canSurvive(world, tipPos)) {
            if (random.nextDouble() <= 0.7) {
                world.setBlock(tipPos, EndlessbiomesModBlocks.REACHING_VINES_END.get().defaultBlockState(), 2);
                ReachingVinesNeighbourChangesProcedure.execute(world, bx, curY, bz);
            } else {
                world.setBlock(tipPos, EndlessbiomesModBlocks.REACHING_MARULA.get().defaultBlockState(), 2);
            }
        }
        cir.setReturnValue(true);
    }
}
