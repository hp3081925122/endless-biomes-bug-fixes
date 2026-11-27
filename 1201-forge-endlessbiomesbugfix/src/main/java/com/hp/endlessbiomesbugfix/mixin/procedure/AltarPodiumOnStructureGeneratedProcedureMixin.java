package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.AltarPodiumOnStructureGeneratedProcedure;
import net.mcreator.endlessbiomes.procedures.PlaceAltarPodiumProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复破败祭坛 5% 黑曜石柱分支：先清除原点占位的 ALTAR_PODIUM_SPAWN 避免残留在柱底，校验高度边界与世界生成写入边界
@Mixin(value = AltarPodiumOnStructureGeneratedProcedure.class, remap = false)
public abstract class AltarPodiumOnStructureGeneratedProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)Z", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeAltarPodiumGenerate(LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        if (world == null || world.isClientSide()) {
            cir.setReturnValue(false);
            return;
        }
        RandomSource random = world.getRandom();
        if (random.nextDouble() <= 0.95) {
            PlaceAltarPodiumProcedure.execute(world, x, y, z);
            cir.setReturnValue(true);
            return;
        }

        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        BlockPos origin = new BlockPos(bx, by, bz);
        // 先清除占位方块，防止其永远残留在黑曜石柱底部
        if (world.getBlockState(origin).is(EndlessbiomesModBlocks.ALTAR_PODIUM_SPAWN.get())) {
            world.setBlock(origin, Blocks.AIR.defaultBlockState(), 2);
        }

        int radius = Mth.nextInt(random, 4, 10) / 2;
        int pillarHeight = (int) Math.round(4.0 * Math.pow(radius, 1.3));
        int maxY = world.getMaxBuildHeight() - 3;
        int minY = world.getMinBuildHeight() + 1;
        int radiusSq = radius * radius;
        int topY = by - 3;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int layer = 0; layer < pillarHeight; layer++) {
            int wy = by - 3 + layer;
            if (wy < minY) {
                continue;
            }
            if (wy > maxY) {
                break;
            }
            topY = wy;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz < radiusSq) {
                        pos.set(bx + dx, wy, bz + dz);
                        if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                            continue;
                        }
                        if (world.isEmptyBlock(pos)) {
                            world.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        for (int i = 0; i < radius; i++) {
            int dx = Mth.nextInt(random, -radius, radius);
            int dz = Mth.nextInt(random, -radius, radius);
            pos.set(bx + dx, topY, bz + dz);
            if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
                continue;
            }
            if (world.getBlockState(pos).is(Blocks.OBSIDIAN)) {
                world.setBlock(pos, EndlessbiomesModBlocks.SHATTERED_OBSIDIAN.get().defaultBlockState(), 2);
            }
        }

        BlockPos altarPos = new BlockPos(bx, Math.min(topY + 1, world.getMaxBuildHeight() - 2), bz);
        if (!(world instanceof WorldGenRegion region) || region.ensureCanWrite(altarPos)) {
            world.setBlock(altarPos, EndlessbiomesModBlocks.RUINOUS_ALTAR.get().defaultBlockState(), 2);
            world.scheduleTick(altarPos, EndlessbiomesModBlocks.RUINOUS_ALTAR.get(), 1);
        }
        cir.setReturnValue(true);
    }
}
