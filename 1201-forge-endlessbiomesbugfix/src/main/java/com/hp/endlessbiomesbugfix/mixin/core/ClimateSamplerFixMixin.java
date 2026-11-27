package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 B1-02：修补 ClimateSamplerMixin 混入到 Climate.Sampler 的非线程安全延迟初始化、Long 拆箱 NPE 与 Climate.empty 崩服
@Mixin(value = Climate.Sampler.class, priority = 1200)
public abstract class ClimateSamplerFixMixin {
    @Unique
    private volatile long ebFix$seed = 0L;
    @Unique
    private volatile boolean ebFix$hasSeed = false;
    @Unique
    private volatile ImprovedNoise ebFix$endSampler = null;

    @Inject(method = "setSeed", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$setSeed(long seed, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (!this.ebFix$hasSeed || this.ebFix$seed != seed) {
            this.ebFix$seed = seed;
            this.ebFix$hasSeed = true;
            // 重置种子时失效噪声缓存
            this.ebFix$endSampler = null;
        }
    }

    @Inject(method = "getSeed", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$getSeed(CallbackInfoReturnable<Long> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        // 未设置种子时安全返回 0L，杜绝 Long 拆箱 NPE
        cir.setReturnValue(this.ebFix$hasSeed ? this.ebFix$seed : 0L);
    }

    @Inject(method = "getEndBiomesSampler", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$getEndBiomesSampler(CallbackInfoReturnable<ImprovedNoise> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ImprovedNoise sampler = this.ebFix$endSampler;
        if (sampler == null) {
            synchronized (this) {
                sampler = this.ebFix$endSampler;
                if (sampler == null) {
                    long s = this.ebFix$hasSeed ? this.ebFix$seed : 0L;
                    sampler = new ImprovedNoise(new WorldgenRandom(new LegacyRandomSource(s)));
                    this.ebFix$endSampler = sampler;
                }
            }
        }
        cir.setReturnValue(sampler);
    }
}
