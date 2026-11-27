package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.PenumbralMossBoneMealProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 PenumbralMossBoneMealProcedure 双端写方块造幽灵块、错挥主手、忽略事件取消与遮挡块浪费骨粉
@Mixin(value = PenumbralMossBoneMealProcedure.class, remap = false)
public abstract class PenumbralMossBoneMealProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeMossBonemeal(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || (event != null && event.isCanceled())) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!world.getBlockState(pos).is(Blocks.END_STONE) || world.getBlockState(pos.above()).canOcclude()) {
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        InteractionHand hand = event instanceof PlayerInteractEvent.RightClickBlock rcb ? rcb.getHand() : InteractionHand.MAIN_HAND;
        ItemStack held = living.getItemInHand(hand);
        if (!held.is(Items.BONE_MEAL)) {
            return;
        }
        // 检查四邻是否存在半影苔藓或扭曲苔藓
        Block penMoss = EndlessbiomesModBlocks.PENUMBRAL_MOSS.get();
        Block twiMoss = EndlessbiomesModBlocks.TWISTED_MOSS.get();
        Block targetMoss = null;
        BlockPos[] neighbors = {pos.north(), pos.south(), pos.east(), pos.west()};
        for (BlockPos n : neighbors) {
            if (world.getBlockState(n).is(penMoss)) {
                targetMoss = penMoss;
                break;
            }
            if (world.getBlockState(n).is(twiMoss)) {
                targetMoss = twiMoss;
                break;
            }
        }
        if (targetMoss == null) {
            return;
        }
        if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
            serverLevel.setBlock(pos, targetMoss.defaultBlockState(), 3);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, x + 0.5, y + 1.0, z + 0.5, 10, 0.5, 0.25, 0.5, 0.0);
            if (!EndlessBiomesBugFixHelper.isCreativePlayer(living)) {
                held.shrink(1);
            }
        }
        living.swing(hand, true);
        if (event instanceof PlayerInteractEvent.RightClickBlock rcb) {
            rcb.setCancellationResult(InteractionResult.sidedSuccess(world.isClientSide()));
            rcb.setCanceled(true);
        }
    }
}
