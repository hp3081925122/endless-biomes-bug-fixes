package com.hp.endlessbiomesbugfix.mixin.worldgen;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.world.features.ArkanRiftFeatureFeature;
import net.mcreator.endlessbiomes.world.features.ArkanSeamFeatureFeature;
import net.mcreator.endlessbiomes.world.features.configurations.StructureFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 拦截 2 个已废弃的空转世界生成特征（原版指向空 placeholder_1 且固定在 Y=-1 虚空），避免每区块白跑开销
@Mixin({ArkanRiftFeatureFeature.class, ArkanSeamFeatureFeature.class})
public abstract class DeadArkanFeaturesMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void ebFix$skipDeadPlaceholderFeature(FeaturePlaceContext<StructureFeatureConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            cir.setReturnValue(false);
        }
    }
}
