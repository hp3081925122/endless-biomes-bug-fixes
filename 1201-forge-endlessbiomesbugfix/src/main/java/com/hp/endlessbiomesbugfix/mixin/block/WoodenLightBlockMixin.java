package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.PenumbraFenceBlock;
import net.mcreator.endlessbiomes.block.PenumbraFenceGateBlock;
import net.mcreator.endlessbiomes.block.PenumbraSlabsBlock;
import net.mcreator.endlessbiomes.block.PenumbraStairsBlock;
import net.mcreator.endlessbiomes.block.TwistedFenceBlock;
import net.mcreator.endlessbiomes.block.TwistedFenceGateBlock;
import net.mcreator.endlessbiomes.block.TwistedSlabsBlock;
import net.mcreator.endlessbiomes.block.TwistedStairsBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 MCR-09：8 个无 noOcclusion() 却硬编码 getLightBlock()->0 的木质半砖/楼梯/栅栏/栅栏门，恢复原版遮光（双半砖/楼梯屋顶不再漏光）
@Mixin({
        PenumbraSlabsBlock.class,
        TwistedSlabsBlock.class,
        PenumbraStairsBlock.class,
        TwistedStairsBlock.class,
        PenumbraFenceBlock.class,
        TwistedFenceBlock.class,
        PenumbraFenceGateBlock.class,
        TwistedFenceGateBlock.class
})
public abstract class WoodenLightBlockMixin extends Block {
    protected WoodenLightBlockMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "getLightBlock", at = @At("HEAD"), cancellable = true)
    private void ebFix$restoreVanillaLightBlock(BlockState state, BlockGetter world, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(super.getLightBlock(state, world, pos));
        }
    }
}
