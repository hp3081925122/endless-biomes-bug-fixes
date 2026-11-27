package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.SentinelEntity;
import net.mcreator.endlessbiomes.client.model.ModelSentinel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复哨兵模型挥拳结束后缺少 else 复位分支，导致双拳永久定格在出拳姿态的问题
@Mixin(ModelSentinel.class)
public abstract class ModelSentinelMixin<T extends Entity> {
    @Shadow(remap = false)
    @Final
    public ModelPart LeftFist;

    @Shadow(remap = false)
    @Final
    public ModelPart RightFist;

    @Inject(method = "prepareMobModel", at = @At("TAIL"))
    private void ebFix$resetFistsWhenIdle(T entity, float limbSwing, float limbSwingAmount, float partialTick, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isClientEnabled(EndlessBiomesBugFixConfig.FIX_CLIENT_RENDERING)) {
            return;
        }
        int animTick = entity instanceof SentinelEntity sentinel ? sentinel.getAnimTick() : 0;
        if (animTick <= 0) {
            this.RightFist.xRot = 0.0F;
            this.LeftFist.xRot = 0.0F;
        }
    }
}
