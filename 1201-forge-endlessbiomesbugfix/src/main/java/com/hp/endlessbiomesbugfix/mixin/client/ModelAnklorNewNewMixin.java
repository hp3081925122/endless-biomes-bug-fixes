package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.client.model.ModelAnklorNewNew;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 Anklor 尾巴动画误写为 xRot（随左右转头上下翻折）的轴向错误，恢复默认俯仰并改为水平 yRot 摆尾
@Mixin(ModelAnklorNewNew.class)
public abstract class ModelAnklorNewNewMixin<T extends Entity> {
    @Shadow(remap = false)
    @Final
    public ModelPart Tail;

    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void ebFix$fixTailAxis(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isClientEnabled(EndlessBiomesBugFixConfig.FIX_CLIENT_RENDERING)) {
            return;
        }
        this.Tail.xRot = -0.1745F;
        this.Tail.yRot = -netHeadYaw * ((float) Math.PI / 180.0F) * 0.5F;
    }
}
