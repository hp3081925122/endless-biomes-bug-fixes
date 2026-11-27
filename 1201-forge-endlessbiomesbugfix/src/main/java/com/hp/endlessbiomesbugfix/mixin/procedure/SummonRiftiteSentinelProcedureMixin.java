package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEntities;
import net.mcreator.endlessbiomes.procedures.SummonRiftiteSentinelProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复裂隙哨兵召唤：仅服务端破坏结构方块并防进度缺失 NPE（MCR-31）
@Mixin(value = SummonRiftiteSentinelProcedure.class, remap = false)
public abstract class SummonRiftiteSentinelProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSummonRiftite(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos center = BlockPos.containing(x, y, z);
        Block arkan = EndlessbiomesModBlocks.ARKAN.get();
        if (!serverLevel.getBlockState(center).is(EndlessbiomesModBlocks.RIFTITE.get())
                || !serverLevel.getBlockState(center.above()).is(Blocks.CARVED_PUMPKIN)
                || !serverLevel.getBlockState(center.below()).is(arkan)) {
            return;
        }
        boolean ew = serverLevel.getBlockState(center.west()).is(arkan) && serverLevel.getBlockState(center.east()).is(arkan);
        boolean ns = serverLevel.getBlockState(center.north()).is(arkan) && serverLevel.getBlockState(center.south()).is(arkan);
        if (!ew && !ns) {
            return;
        }

        serverLevel.destroyBlock(center.above(), false);
        serverLevel.destroyBlock(center, false);
        serverLevel.destroyBlock(center.below(), false);
        if (ns) {
            serverLevel.destroyBlock(center.north(), false);
            serverLevel.destroyBlock(center.south(), false);
        } else {
            serverLevel.destroyBlock(center.west(), false);
            serverLevel.destroyBlock(center.east(), false);
        }

        Entity spawned = EndlessbiomesModEntities.RIFTITE_SENTINEL.get().spawn(serverLevel, center.below(), MobSpawnType.MOB_SUMMONED);
        if (spawned != null) {
            if (ns) {
                spawned.setYRot(90.0F);
                spawned.setYBodyRot(90.0F);
                spawned.setYHeadRot(90.0F);
            }
            spawned.setDeltaMovement(0.0, 0.0, 0.0);
        }
        EndlessBiomesBugFixHelper.grantAdvancementSafely(entity, "endlessbiomes:its_aliveeeeee");
    }
}
