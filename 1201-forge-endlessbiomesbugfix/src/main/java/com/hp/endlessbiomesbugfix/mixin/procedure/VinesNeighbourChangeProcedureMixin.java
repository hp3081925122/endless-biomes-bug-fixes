package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEntities;
import net.mcreator.endlessbiomes.procedures.ValidVinesPositionProcedure;
import net.mcreator.endlessbiomes.procedures.VinesNeighbourChangeProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复半影藤蔓邻块更新：仅服务端执行，目标方块未变时跳过冗余 setBlock 避免无谓级联更新
@Mixin(value = VinesNeighbourChangeProcedure.class, remap = false)
public abstract class VinesNeighbourChangeProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$avoidRedundantVineSetBlock(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!ValidVinesPositionProcedure.execute(world, x, y, z)) {
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            if (world instanceof ServerLevel serverLevel) {
                Entity spawned = EndlessbiomesModEntities.FALLING_FRISBEE.get().spawn(serverLevel, pos, MobSpawnType.MOB_SUMMONED);
                if (spawned != null) {
                    spawned.setYRot(serverLevel.getRandom().nextFloat() * 360.0F);
                }
            }
            return;
        }

        BlockState below = world.getBlockState(pos.below());
        boolean hasBelow = below.is(EndlessbiomesModBlocks.PENUMBRAL_BULB.get())
                || below.is(EndlessbiomesModBlocks.PENUMBRAL_VINES_END.get())
                || below.is(EndlessbiomesModBlocks.PENUMBRAL_VINES.get());
        Block desired = hasBelow ? EndlessbiomesModBlocks.PENUMBRAL_VINES.get() : EndlessbiomesModBlocks.PENUMBRAL_VINES_END.get();
        if (!world.getBlockState(pos).is(desired)) {
            world.setBlock(pos, desired.defaultBlockState(), 3);
        }
    }
}
