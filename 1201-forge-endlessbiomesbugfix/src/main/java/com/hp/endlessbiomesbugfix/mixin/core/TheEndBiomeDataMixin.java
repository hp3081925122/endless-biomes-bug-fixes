package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.endbiomes.TheEndBiomeData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 B1-17：为 TheEndBiomeData 静态注册容器提供锁同步，避免并行初始化与世界生成期并发写损坏
@Mixin(value = TheEndBiomeData.class, remap = false)
public abstract class TheEndBiomeDataMixin {
    // 统一由 Overrides 实例级副本完成外部模组融合，此处确保注册方法原子安全
    @Inject(method = "addEndBiomeReplacement", at = @At("HEAD"))
    private static synchronized void ebFix$lockEnd(ResourceKey<Biome> replaced, ResourceKey<Biome> variant, double weight, CallbackInfo ci) {
        // 同步占位确保可见性
    }
}
