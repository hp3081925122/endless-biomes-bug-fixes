package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.item.BattleFrisbeeItem;
import net.mcreator.endlessbiomes.item.FrisboomItem;
import net.mcreator.endlessbiomes.item.PenumbralDiskItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 3 种飞盘物品的 getDestroySpeed -> 0.0F（手持无法挖任何方块）与 findAmmo 依赖易被污染的 PROJECTILE_ITEM 单例及优先错扣副手的问题
@Mixin({BattleFrisbeeItem.class, FrisboomItem.class, PenumbralDiskItem.class})
public abstract class FrisbeeItemMixin {
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void ebFix$restoreNormalDestroySpeed(ItemStack stack, BlockState state, CallbackInfoReturnable<Float> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            cir.setReturnValue(1.0F);
        }
    }

    @Inject(method = "findAmmo", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$findAmmoWithoutSingleton(Player player, CallbackInfoReturnable<ItemStack> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        Item self = (Item) (Object) this;
        // 优先消耗正在使用的手上的物品，其次主手/副手/主背包，且直接比对注册表物品而非 PROJECTILE_ITEM 单例
        ItemStack active = player.getUseItem();
        if (!active.isEmpty() && active.is(self)) {
            cir.setReturnValue(active);
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (!main.isEmpty() && main.is(self)) {
            cir.setReturnValue(main);
            return;
        }
        ItemStack off = player.getOffhandItem();
        if (!off.isEmpty() && off.is(self)) {
            cir.setReturnValue(off);
            return;
        }
        for (ItemStack invStack : player.getInventory().items) {
            if (!invStack.isEmpty() && invStack.is(self)) {
                cir.setReturnValue(invStack);
                return;
            }
        }
        cir.setReturnValue(ItemStack.EMPTY);
    }
}
