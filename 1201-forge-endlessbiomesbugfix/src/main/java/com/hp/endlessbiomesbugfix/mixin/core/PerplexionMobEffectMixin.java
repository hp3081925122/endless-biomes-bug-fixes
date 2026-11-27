package com.hp.endlessbiomesbugfix.mixin.core;

import net.mcreator.endlessbiomes.potion.PerplexionMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 B1-08：PerplexionMobEffect#addAttributeModifiers 漏调 super.addAttributeModifiers
@Mixin(PerplexionMobEffect.class)
public abstract class PerplexionMobEffectMixin extends MobEffect {
    protected PerplexionMobEffectMixin(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Inject(method = "addAttributeModifiers", at = @At("HEAD"))
    private void ebFix$callSuperAddAttributes(LivingEntity entity, AttributeMap attributeMap, int amplifier, CallbackInfo ci) {
        super.addAttributeModifiers(entity, attributeMap, amplifier);
    }
}
