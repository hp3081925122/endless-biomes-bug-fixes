package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.RadonSentinelEntity;
import net.mcreator.endlessbiomes.entity.RiftiteSentinelEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-40：取消 RadonSentinel 与 RiftiteSentinel 的硬编码 dropCustomDeathLoot，交由标准实体战利品表掉落并兼容抢夺附魔
@Mixin({RadonSentinelEntity.class, RiftiteSentinelEntity.class})
public abstract class SentinelDropsMixin {
    @Inject(method = "dropCustomDeathLoot", at = @At("HEAD"), cancellable = true)
    private void ebFix$useLootTableInsteadOfHardcodedDrop(DamageSource source, int looting, boolean recentlyHit, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            ci.cancel();
        }
    }
}
