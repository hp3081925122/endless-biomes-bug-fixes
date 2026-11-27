package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

// 修复 B1-01：缓存 TheEndBiomeSourceMixin#modifyBiomeSet 结果，避免每次 possibleBiomes() 重复建集合与反射
@Mixin(value = TheEndBiomeSource.class, priority = 1200)
public abstract class TheEndBiomeSourceFixMixin {
    @Unique
    private volatile Set<Holder<Biome>> ebFix$lastInputBiomes;
    @Unique
    private volatile Set<Holder<Biome>> ebFix$cachedModifiedBiomes;

    @Inject(method = "modifyBiomeSet", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$returnCachedBiomes(Set<Holder<Biome>> biomes, CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        Set<Holder<Biome>> cached = this.ebFix$cachedModifiedBiomes;
        if (cached != null && biomes == this.ebFix$lastInputBiomes) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "modifyBiomeSet", at = @At("RETURN"), remap = false)
    private void ebFix$storeCachedBiomes(Set<Holder<Biome>> biomes, CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        Set<Holder<Biome>> result = cir.getReturnValue();
        if (result != null) {
            this.ebFix$lastInputBiomes = biomes;
            this.ebFix$cachedModifiedBiomes = result;
        }
    }
}
