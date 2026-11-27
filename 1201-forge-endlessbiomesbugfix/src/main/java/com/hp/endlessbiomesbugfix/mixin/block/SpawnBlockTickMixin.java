package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.AltarPodiumSpawnBlock;
import net.mcreator.endlessbiomes.block.ArkanRuinSpawnBlock;
import net.mcreator.endlessbiomes.block.PenumbralSpringPadExtendedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 修复 MCR-10：移除 3 个一次性触发方块 tick() 尾部残留的无条件自调度（彻底根治 AltarPodiumSpawnBlock 5% 死循环卡服）
@Mixin({AltarPodiumSpawnBlock.class, ArkanRuinSpawnBlock.class, PenumbralSpringPadExtendedBlock.class})
public abstract class SpawnBlockTickMixin {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void ebFix$suppressTrailingScheduleTick(ServerLevel world, BlockPos pos, Block block, int delay) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            world.scheduleTick(pos, block, delay);
        }
    }
}
