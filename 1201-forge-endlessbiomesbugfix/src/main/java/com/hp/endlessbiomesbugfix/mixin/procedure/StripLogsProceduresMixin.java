package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.StripPenumbraHyphaeProcedure;
import net.mcreator.endlessbiomes.procedures.StripPenumbraStemProcedure;
import net.mcreator.endlessbiomes.procedures.StripTwistedHyphaeProcedure;
import net.mcreator.endlessbiomes.procedures.StripTwistedStemProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 4 个原木/菌丝去皮监听：用 ToolActions.AXE_STRIP 兼容模组斧（MCR-08）、支持副手、服务端校验与 hurtAndBreak、取消事件防连带放置
@Mixin(value = {
        StripPenumbraHyphaeProcedure.class,
        StripPenumbraStemProcedure.class,
        StripTwistedHyphaeProcedure.class,
        StripTwistedStemProcedure.class
}, remap = false)
public abstract class StripLogsProceduresMixin {
    @Inject(method = "onRightClickBlock(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$RightClickBlock;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$stripWithToolAction(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        InteractionHand hand = event.getHand();
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || !held.canPerformAction(ToolActions.AXE_STRIP)) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState current = level.getBlockState(pos);
        Block strippedBlock = null;
        if (current.is(EndlessbiomesModBlocks.PENUMBRA_HYPHAE.get())) {
            strippedBlock = EndlessbiomesModBlocks.STRIPPED_PENUMBRA_HYPHAE.get();
        } else if (current.is(EndlessbiomesModBlocks.PENUMBRA_STEM.get())) {
            strippedBlock = EndlessbiomesModBlocks.STRIPPED_PENUMBRA_STEM.get();
        } else if (current.is(EndlessbiomesModBlocks.TWISTED_HYPHAE.get())) {
            strippedBlock = EndlessbiomesModBlocks.STRIPPED_TWISTED_HYPHAE.get();
        } else if (current.is(EndlessbiomesModBlocks.TWISTED_STEM.get())) {
            strippedBlock = EndlessbiomesModBlocks.STRIPPED_TWISTED_STEM.get();
        }
        if (strippedBlock == null) {
            return;
        }

        if (!level.isClientSide()) {
            BlockState target = strippedBlock.defaultBlockState();
            if (current.hasProperty(RotatedPillarBlock.AXIS) && target.hasProperty(RotatedPillarBlock.AXIS)) {
                target = target.setValue(RotatedPillarBlock.AXIS, current.getValue(RotatedPillarBlock.AXIS));
            }
            level.setBlock(pos, target, 11);
            level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!EndlessBiomesBugFixHelper.isCreativePlayer(player)) {
                EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(slot));
            }
        }
        player.swing(hand, true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        event.setCanceled(true);
    }
}
