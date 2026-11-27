package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.ValidVinesPositionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复超过 11 格的半影藤蔓顶部树叶被破坏后永不脱落的逻辑缺陷：顶部锚点必须确实连接到 #minecraft:leaves
@Mixin(value = ValidVinesPositionProcedure.class, remap = false)
public abstract class ValidVinesPositionProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)Z", at = @At("HEAD"), cancellable = true)
    private static void ebFix$checkActualLeafAnchor(LevelAccessor world, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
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
        Block vine = EndlessbiomesModBlocks.PENUMBRAL_VINES.get();
        Block vineEnd = EndlessbiomesModBlocks.PENUMBRAL_VINES_END.get();
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        // 向上最多追踪 24 格，遇到树叶即有效；若上方是空气或非树叶/非藤蔓则立刻判定失效
        for (int step = 1; step <= 24; step++) {
            probe.set(bx, by + step, bz);
            BlockState state = world.getBlockState(probe);
            if (state.is(BlockTags.LEAVES)) {
                cir.setReturnValue(true);
                return;
            }
            if (!state.is(vine) && !state.is(vineEnd)) {
                cir.setReturnValue(false);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
