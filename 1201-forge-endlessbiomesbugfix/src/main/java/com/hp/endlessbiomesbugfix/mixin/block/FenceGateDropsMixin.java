package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.PenumbraFenceGateBlock;
import net.mcreator.endlessbiomes.block.TwistedFenceGateBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

// 修复 MCR-40：两个木栅栏门移除硬编码 getDrops()，统一交由数据包战利品表处理
@Mixin({PenumbraFenceGateBlock.class, TwistedFenceGateBlock.class})
public abstract class FenceGateDropsMixin extends Block {
    protected FenceGateDropsMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
    private void ebFix$useLootTable(BlockState state, LootParams.Builder builder, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(super.getDrops(state, builder));
        }
    }
}
