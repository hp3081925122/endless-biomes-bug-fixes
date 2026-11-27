package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.endlessbiomes.client.model.ModelThrownPenumbralDiskModel;
import net.mcreator.endlessbiomes.client.renderer.PenumbralDiskProjectileRenderer;
import net.mcreator.endlessbiomes.entity.PenumbralDiskProjectileEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复半影飞盘弹射物渲染器从未调用 model.setupAnim 导致飞行中不旋转的问题
@Mixin(PenumbralDiskProjectileRenderer.class)
public abstract class PenumbralDiskProjectileRendererMixin {
    @Shadow(remap = false)
    @Final
    private ModelThrownPenumbralDiskModel<PenumbralDiskProjectileEntity> model;

    @Inject(method = "render(Lnet/mcreator/endlessbiomes/entity/PenumbralDiskProjectileEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), remap = false)
    private void ebFix$animatePenumbralDiskSpin(PenumbralDiskProjectileEntity entityIn, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferIn, int packedLightIn, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isClientEnabled(EndlessBiomesBugFixConfig.FIX_CLIENT_RENDERING)) {
            this.model.setupAnim(entityIn, 0.0F, 0.0F, entityIn.tickCount + partialTicks, 0.0F, 0.0F);
        }
    }
}
