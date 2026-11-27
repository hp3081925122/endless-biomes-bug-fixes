package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.EndlessbiomesMod;
import net.mcreator.endlessbiomes.procedures.PumpkinIsCarvedProcedure;
import net.mcreator.endlessbiomes.procedures.SummonRadonSentinelProcedure;
import net.mcreator.endlessbiomes.procedures.SummonRiftiteSentinelProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复雕刻南瓜召唤哨兵：兼容模组剪刀（ToolActions.SHEARS_CARVE / forge:shears）、仅服务端排队并尊重事件取消态
@Mixin(value = PumpkinIsCarvedProcedure.class, remap = false)
public abstract class PumpkinIsCarvedProcedureMixin {
    @Inject(method = "onRightClickBlock(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$RightClickBlock;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$carveWithModdedShears(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockPos pos = event.getPos();
        if (!level.getBlockState(pos).is(Blocks.PUMPKIN)) {
            return;
        }
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        ItemStack held = player.getItemInHand(event.getHand());
        if (!held.canPerformAction(ToolActions.SHEARS_CARVE) && !held.is(Tags.Items.SHEARS)) {
            return;
        }
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        EndlessbiomesMod.queueServerWork(1, () -> {
            SummonRadonSentinelProcedure.execute(level, x, y - 1.0, z, player);
            SummonRiftiteSentinelProcedure.execute(level, x, y - 1.0, z, player);
        });
    }
}
