package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.SetEndlessBiomeSeedProcedure;
import net.mcreator.endlessbiomes.procedures.SpawnArkanBungleProcedure;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 ArkanBungle 生成：防负数小数幂产生 NaN、防 generator 未初始化 NPE、用 Mth.floor 消除负坐标偏移、保护非末地石方块与区块写入边界
@Mixin(value = SpawnArkanBungleProcedure.class, remap = false)
public abstract class SpawnArkanBungleProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeArkanBungle(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(world);
        if (SetEndlessBiomeSeedProcedure.generator == null) {
            return;
        }

        BlockState airState = Blocks.AIR.defaultBlockState();
        BlockState radonState = EndlessbiomesModBlocks.RADON.get().defaultBlockState();
        BlockState arkanState = EndlessbiomesModBlocks.ARKAN.get().defaultBlockState();

        RandomSource random = world.getRandom();
        int radius = Mth.nextInt(random, 8, 16);
        int baseX = Mth.floor(x);
        int baseZ = Mth.floor(z);
        int minY = world.getMinBuildHeight() + 1;
        int maxY = world.getMaxBuildHeight() - 2;
        double maxDist = radius + 0.1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int sx = -radius; sx < radius; sx++) {
            for (int sz = -radius; sz < radius; sz++) {
                if (Math.sqrt(sx * sx + sz * sz) > maxDist) {
                    continue;
                }
                int wx = baseX + sx;
                int wz = baseZ + sz;

                float hadroness = 0.4F * (float) SetEndlessBiomeSeedProcedure.generator.getValue(wx * 0.0015F * 2.0, wz * 0.0015F);
                float mesoness = 0.8F * (float) SetEndlessBiomeSeedProcedure.generator.getValue(wx * 0.035F * 2.0, wz * 0.035F);
                float baseSize = (mesoness + hadroness) / 1.2F;
                double magnitude = ((baseSize - 0.3F) / 0.7F) + 0.45;
                // 使用带符号绝对值幂运算，彻底杜绝负底数开小数幂产生 NaN
                double size = Math.copySign(Math.pow(Math.abs(magnitude), 0.45), magnitude);

                double baseBungleness = SetEndlessBiomeSeedProcedure.getSum(wx, y, wz)
                        + SetEndlessBiomeSeedProcedure.getAltSum(wx, y, wz)
                        - 1.0;
                double bungleness = Math.copySign(Math.pow(Math.abs(baseBungleness), 0.35), baseBungleness);
                double bungleHeight = 8.0 * (size + bungleness * 0.5);
                int terrainHeight = Mth.clamp(57 + Mth.floor(bungleHeight), minY, maxY);

                if (bungleHeight >= 2.0) {
                    int startY = Mth.clamp(57 - Mth.floor(bungleHeight * 0.4), minY, maxY);
                    for (int sy = startY; sy <= terrainHeight; sy++) {
                        pos.set(wx, sy, wz);
                        if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                            continue;
                        }
                        BlockState cur = world.getBlockState(pos);
                        if (cur.isAir() || cur.is(Blocks.END_STONE)) {
                            double radonProb = (6 - Math.abs(sy - 57)) * 0.03 / 6.0;
                            if (radonProb > 0.0 && random.nextDouble() < radonProb) {
                                world.setBlock(pos, radonState, 2);
                            } else {
                                world.setBlock(pos, arkanState, 2);
                            }
                        }
                    }
                } else {
                    double clampedNeg = Math.min(bungleHeight, 0.0);
                    int carveStart = Mth.clamp(57 - Mth.floor(clampedNeg * 0.4), minY, maxY);
                    for (int sy = carveStart; sy > terrainHeight; sy--) {
                        pos.set(wx, sy, wz);
                        if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                            continue;
                        }
                        // 仅挖除末地石，保护末地城等建筑方块与方块实体不被强刷成空气
                        if (world.getBlockState(pos).is(Blocks.END_STONE)) {
                            world.setBlock(pos, airState, 2);
                        }
                    }
                    int arkanDepth = 3 + Mth.floor(-clampedNeg * 0.3);
                    int endY = Math.max(minY, terrainHeight - arkanDepth);
                    for (int sy = terrainHeight; sy > endY; sy--) {
                        pos.set(wx, sy, wz);
                        if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                            continue;
                        }
                        if (world.getBlockState(pos).is(Blocks.END_STONE)) {
                            world.setBlock(pos, random.nextDouble() < 0.03 ? radonState : arkanState, 2);
                        }
                    }
                }
            }
        }
    }
}
