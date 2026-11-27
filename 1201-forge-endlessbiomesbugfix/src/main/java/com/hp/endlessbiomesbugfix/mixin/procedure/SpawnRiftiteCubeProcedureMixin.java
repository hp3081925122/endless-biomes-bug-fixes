package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.SpawnRiftiteCubeProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复裂隙石立方体生成：修正 thisLength 在赋值前就被用于计算 sx 的顺序错误，补充世界生成边界校验与标志位 2
@Mixin(value = SpawnRiftiteCubeProcedure.class, remap = false)
public abstract class SpawnRiftiteCubeProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)Z", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeRiftiteCube(LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        if (world == null || world.isClientSide()) {
            cir.setReturnValue(false);
            return;
        }

        RandomSource random = world.getRandom();
        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        int minY = world.getMinBuildHeight();
        int maxY = world.getMaxBuildHeight() - 1;

        int length = 1 + (int) Math.round(random.nextDouble() * 2.0);
        int subtractedCubes = (int) Math.ceil((Math.pow(random.nextDouble(), 0.6) - 0.1) * Math.pow(length, 1.5));
        int halfStart = (int) Math.ceil(length / -2.0);

        BlockState riftite = EndlessbiomesModBlocks.RIFTITE.get().defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int ix = 0; ix < length; ix++) {
            for (int iy = 0; iy < length; iy++) {
                for (int iz = 0; iz < length; iz++) {
                    int wy = by + halfStart + iy;
                    if (wy < minY || wy > maxY) {
                        continue;
                    }
                    pos.set(bx + halfStart + ix, wy, bz + halfStart + iz);
                    if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                        continue;
                    }
                    if (world.isEmptyBlock(pos)) {
                        world.setBlock(pos, riftite, 2);
                    }
                }
            }
        }

        for (int c = 0; c < subtractedCubes; c++) {
            int subX = bx + (int) Math.ceil(length * (random.nextDouble() - 0.5));
            int subY = by + (int) Math.ceil(length * (random.nextDouble() - 0.5));
            int subZ = bz + (int) Math.ceil(length * (random.nextDouble() - 0.5));
            // 先计算子立方体边长，再计算起点偏移，修复原版顺序颠倒
            int subLength = (int) Math.round(Math.pow(random.nextDouble(), 1.5) * 2.0);
            if (subLength <= 0) {
                continue;
            }
            int subStart = (int) Math.ceil(subLength / -2.0);
            for (int ix = 0; ix < subLength; ix++) {
                for (int iy = 0; iy < subLength; iy++) {
                    for (int iz = 0; iz < subLength; iz++) {
                        int wy = subY + subStart + iy;
                        if (wy < minY || wy > maxY) {
                            continue;
                        }
                        pos.set(subX + subStart + ix, wy, subZ + subStart + iz);
                        if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                            continue;
                        }
                        if (world.getBlockState(pos).is(EndlessbiomesModBlocks.RIFTITE.get())) {
                            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        cir.setReturnValue(true);
    }
}
