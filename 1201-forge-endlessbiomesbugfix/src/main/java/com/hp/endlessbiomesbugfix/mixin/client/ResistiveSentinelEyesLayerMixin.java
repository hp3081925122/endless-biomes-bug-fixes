package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 缓存抗性哨兵发光层的 RenderType，消除每帧重复 new ResourceLocation 与 RenderType.eyes 分配
@Mixin(targets = "net.mcreator.endlessbiomes.client.renderer.ResistiveSentinelRenderer$1")
public abstract class ResistiveSentinelEyesLayerMixin {
    @Unique
    private static final RenderType EB_FIX$CACHED_EYES = RenderType.eyes(
            new ResourceLocation("endlessbiomes:textures/entities/resistivesentinelglowingtexture.png")
    );

    @Inject(method = "renderType", at = @At("HEAD"), cancellable = true)
    private void ebFix$cachedRenderType(CallbackInfoReturnable<RenderType> cir) {
        if (EndlessBiomesBugFixConfig.isClientEnabled(EndlessBiomesBugFixConfig.FIX_CLIENT_RENDERING)) {
            cir.setReturnValue(EB_FIX$CACHED_EYES);
        }
    }
}
