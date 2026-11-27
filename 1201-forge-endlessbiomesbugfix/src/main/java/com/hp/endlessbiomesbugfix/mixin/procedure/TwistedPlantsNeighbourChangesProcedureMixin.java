package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.TwistedPlantsNeighbourChangesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复扭曲植被邻块更新：修正掉落坐标 z-0.5 偏一格、六面统一识别 twistedcorals 标签、状态未变跳过无效 setBlock 与仅服务端执行
@Mixin(value = TwistedPlantsNeighbourChangesProcedure.class, remap = false)
public abstract class TwistedPlantsNeighbourChangesProcedureMixin {
    private static final Direction[] CHECK_ORDER = {
            Direction.DOWN, Direction.UP, Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH
    };

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeTwistedPlantAttach(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState current = world.getBlockState(pos);
        Direction attachFacing = null;
        for (Direction supportDir : CHECK_ORDER) {
            if (world.getBlockState(pos.relative(supportDir)).is(EndlessBiomesBugFixHelper.TAG_TWISTED_CORALS)) {
                attachFacing = supportDir.getOpposite();
                break;
            }
        }

        if (attachFacing != null) {
            if (current.getBlock().getStateDefinition().getProperty("facing") instanceof DirectionProperty dp
                    && dp.getPossibleValues().contains(attachFacing)) {
                if (current.getValue(dp) != attachFacing) {
                    world.setBlock(pos, current.setValue(dp, attachFacing), 3);
                }
                return;
            }
            if (current.getBlock().getStateDefinition().getProperty("axis") instanceof EnumProperty<?> ep
                    && ep.getValueClass() == Direction.Axis.class) {
                @SuppressWarnings("unchecked")
                EnumProperty<Direction.Axis> axisProp = (EnumProperty<Direction.Axis>) ep;
                if (axisProp.getPossibleValues().contains(attachFacing.getAxis())
                        && current.getValue(axisProp) != attachFacing.getAxis()) {
                    world.setBlock(pos, current.setValue(axisProp, attachFacing.getAxis()), 3);
                }
            }
        } else {
            if (world instanceof Level level) {
                Block.dropResources(current, level, pos, null);
            }
            world.destroyBlock(pos, false);
        }
    }
}
