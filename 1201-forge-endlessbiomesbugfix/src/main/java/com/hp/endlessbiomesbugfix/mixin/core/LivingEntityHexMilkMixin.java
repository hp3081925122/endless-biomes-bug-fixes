package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

// 根治 Hex 卡死与 MCR-27 风暴：仅在牛奶/治愈道具触发 curePotionEffects 时将活跃诅咒时间安全减半（保留等级且 <=1 tick 时正常清除）
@Mixin(LivingEntity.class)
public abstract class LivingEntityHexMilkMixin {
    @Unique
    private List<MobEffectInstance> ebFix$pendingHalvedHexes;

    @Inject(method = "curePotionEffects", at = @At("HEAD"), remap = false)
    private void ebFix$captureHexesBeforeCure(ItemStack curativeItem, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) {
            return;
        }
        List<MobEffectInstance> captured = null;
        for (MobEffectInstance inst : self.getActiveEffects()) {
            if (EndlessBiomesBugFixHelper.isEndlessBiomesHex(inst.getEffect()) && inst.isCurativeItem(curativeItem)) {
                MobEffectInstance halved = EndlessBiomesBugFixHelper.createHalvedHex(inst);
                if (halved != null) {
                    if (captured == null) {
                        captured = new ArrayList<>(2);
                    }
                    captured.add(halved);
                }
            }
        }
        this.ebFix$pendingHalvedHexes = captured;
    }

    @Inject(method = "curePotionEffects", at = @At("RETURN"), remap = false)
    private void ebFix$reapplyHalvedHexesAfterCure(ItemStack curativeItem, CallbackInfoReturnable<Boolean> cir) {
        List<MobEffectInstance> pending = this.ebFix$pendingHalvedHexes;
        this.ebFix$pendingHalvedHexes = null;
        if (pending == null || pending.isEmpty()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide() && self.isAlive()) {
            for (MobEffectInstance halved : pending) {
                self.addEffect(halved);
            }
        }
    }
}
