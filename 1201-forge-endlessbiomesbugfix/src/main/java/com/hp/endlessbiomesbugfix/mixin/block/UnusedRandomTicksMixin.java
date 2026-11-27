package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.ReachingMarulaBlock;
import net.mcreator.endlessbiomes.block.ReachingVinesBlock;
import net.mcreator.endlessbiomes.block.TwistedRootsBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

// 修复 3 个未覆写 randomTick/tick 却在构造器开启 .randomTicks() 的方块，消除无效区块随机刻分派
@Mixin({TwistedRootsBlock.class, ReachingMarulaBlock.class, ReachingVinesBlock.class})
public abstract class UnusedRandomTicksMixin extends Block {
    protected UnusedRandomTicksMixin(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return false;
        }
        return super.isRandomlyTicking(state);
    }
}
