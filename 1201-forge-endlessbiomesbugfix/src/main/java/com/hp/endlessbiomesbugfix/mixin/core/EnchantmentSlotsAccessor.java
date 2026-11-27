package com.hp.endlessbiomesbugfix.mixin.core;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

// 安全访问 Enchantment.slots 字段（由 Mixin AP 自动生成 SRG 重映射，杜绝生产环境反射失效）
@Mixin(Enchantment.class)
public interface EnchantmentSlotsAccessor {
    @Accessor("slots")
    @Mutable
    void ebFix$setSlots(EquipmentSlot[] slots);
}
