package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.SentinelEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 SentinelEntity#doHurtTarget 绕过 super.doHurtTarget 导致 3 哨兵的 ATTACK_KNOCKBACK(1.2)、附魔、破盾与仇恨失效的问题
@Mixin(SentinelEntity.class)
public abstract class SentinelEntityMixin extends Monster {
    @Shadow(remap = false)
    private int attackAnimationTick;

    protected SentinelEntityMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void ebFix$delegateToSuperDoHurtTarget(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        this.attackAnimationTick = 10;
        this.level().broadcastEntityEvent(this, (byte) 4);
        cir.setReturnValue(super.doHurtTarget(target));
    }
}
