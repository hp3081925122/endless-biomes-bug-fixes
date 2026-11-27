package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.item.RiftiteShardItem;
import net.mcreator.endlessbiomes.procedures.RiftiteShardFoodEatenProcedure;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 RiftiteShardItem#use 返回 pass 穿透方块交互与双端重复触发的问题
@Mixin(RiftiteShardItem.class)
public abstract class RiftiteShardItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void ebFix$safeUse(Level world, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide()) {
            RiftiteShardFoodEatenProcedure.execute(world, player.getX(), player.getY(), player.getZ(), player, stack);
        }
        cir.setReturnValue(InteractionResultHolder.sidedSuccess(stack, world.isClientSide()));
    }
}
