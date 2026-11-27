package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.item.AnklorFleshItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import javax.annotation.Nullable;

// 修复社区高频反馈：AnklorFleshItem 误填 saturationMod(8.0F) 致单口 96 点（48 格）饱和度，修正为合理的 0.8F（9.6 点）
@Mixin(AnklorFleshItem.class)
public abstract class AnklorFleshItemMixin extends Item {
    @Unique
    private static final FoodProperties EBFIX$FIXED_FOOD = new FoodProperties.Builder()
            .nutrition(6)
            .saturationMod(0.8F)
            .alwaysEat()
            .meat()
            .build();

    protected AnklorFleshItemMixin(Properties properties) {
        super(properties);
    }

    @Override
    public FoodProperties getFoodProperties() {
        if (EndlessBiomesBugFixConfig.COMMON_SPEC.isLoaded() && EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ANKLOR_FLESH_SATURATION)) {
            return EBFIX$FIXED_FOOD;
        }
        return super.getFoodProperties();
    }

    @Override
    public FoodProperties getFoodProperties(ItemStack stack, @Nullable LivingEntity entity) {
        if (EndlessBiomesBugFixConfig.COMMON_SPEC.isLoaded() && EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ANKLOR_FLESH_SATURATION)) {
            return EBFIX$FIXED_FOOD;
        }
        return super.getFoodProperties(stack, entity);
    }
}
