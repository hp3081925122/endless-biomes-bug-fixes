package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.PenumbralSpringPadCompressedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 PenumbralSpringPadCompressedBlock 同时挂 entityInside 与 stepOn 导致的双重触发与四重音效
@Mixin(PenumbralSpringPadCompressedBlock.class)
public abstract class PenumbralSpringPadCompressedBlockMixin {
    @Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
    private void ebFix$dedupStepOn(Level world, BlockPos pos, BlockState state, Entity entity, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            ci.cancel();
        }
    }
}
