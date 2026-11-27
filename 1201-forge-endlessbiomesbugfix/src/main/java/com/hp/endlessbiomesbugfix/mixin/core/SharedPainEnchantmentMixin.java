package com.hp.endlessbiomesbugfix.mixin.core;

import net.mcreator.endlessbiomes.enchantment.SharedPainEnchantment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 B1-10：SharedPainEnchantment 无参注册导致 slots 为空数组的问题
@Mixin(SharedPainEnchantment.class)
public abstract class SharedPainEnchantmentMixin {
    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void ebFix$fillMainhandSlot(EquipmentSlot[] slots, CallbackInfo ci) {
        if (slots == null || slots.length == 0) {
            ((EnchantmentSlotsAccessor) this).ebFix$setSlots(new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        }
    }
}
