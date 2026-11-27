package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.PlaceRadonLampWithFernOnTopProcedure;
import net.mcreator.endlessbiomes.procedures.PlaceSlipstoneRuinsProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复滑石遗迹柱生成：将循环条件内的动态随机数提前到循环外、限制高度边界并改用标志位 2
@Mixin(value = PlaceSlipstoneRuinsProcedure.class, remap = false)
public abstract class PlaceSlipstoneRuinsProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$hoistRandomBound(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }
        int bx = Mth.floor(x);
        int curY = Mth.floor(y);
        int bz = Mth.floor(z);
        int maxY = world.getMaxBuildHeight() - 2;
        int height = Mth.nextInt(world.getRandom(), 2, 4);

        for (int i = 0; i < height && curY < maxY; i++) {
            BlockPos pos = new BlockPos(bx, curY, bz);
            if (!world.isEmptyBlock(pos)) {
                break;
            }
            world.setBlock(pos, Blocks.END_STONE_BRICK_WALL.defaultBlockState(), 2);
            curY++;
        }

        BlockPos topPos = new BlockPos(bx, curY, bz);
        if (curY < maxY && world.isEmptyBlock(topPos)) {
            PlaceRadonLampWithFernOnTopProcedure.execute(world, bx, curY, bz);
        }
    }
}
