package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.enchantment.VwoopingEnchantment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 B1-09：移除硬编码 8 原版附魔白名单（改为仅互斥荆棘 THORNS）并补齐 CHEST 装备槽位
@Mixin(VwoopingEnchantment.class)
public abstract class VwoopingEnchantmentMixin extends Enchantment {
    protected VwoopingEnchantmentMixin(Rarity rarity, net.minecraft.world.item.enchantment.EnchantmentCategory category, EquipmentSlot[] slots) {
        super(rarity, category, slots);
    }

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void ebFix$fillChestSlot(EquipmentSlot[] slots, CallbackInfo ci) {
        if (slots == null || slots.length == 0) {
            ((EnchantmentSlotsAccessor) this).ebFix$setSlots(new EquipmentSlot[]{EquipmentSlot.CHEST});
        }
    }

    @Inject(method = "checkCompatibility", at = @At("HEAD"), cancellable = true)
    private void ebFix$allowModdedEnchantments(Enchantment other, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        cir.setReturnValue(super.checkCompatibility(other) && other != Enchantments.THORNS);
    }
}
