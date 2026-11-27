package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.PenumbraDoorBlock;
import net.mcreator.endlessbiomes.block.TwistedDoorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复木门覆写 getBlockPathType 恒返回 DOOR_WOOD_CLOSED 导致开门状态仍阻挡村民与生物寻路的问题
@Mixin({PenumbraDoorBlock.class, TwistedDoorBlock.class})
public abstract class DoorBlockPathTypeMixin {
    @Inject(method = "getBlockPathType", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$respectOpenState(BlockState state, BlockGetter world, BlockPos pos, Mob entity, CallbackInfoReturnable<BlockPathTypes> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        cir.setReturnValue(state.getValue(DoorBlock.OPEN) ? BlockPathTypes.DOOR_OPEN : BlockPathTypes.DOOR_WOOD_CLOSED);
    }
}
