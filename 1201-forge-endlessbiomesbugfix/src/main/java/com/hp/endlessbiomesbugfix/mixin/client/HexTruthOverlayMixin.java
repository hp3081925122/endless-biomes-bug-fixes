package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.mcreator.endlessbiomes.client.screens.HexTruthOverlayOverlay;
import net.mcreator.endlessbiomes.procedures.HasTruthHexProcedure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-39：将全部 11 处 GL 状态切换移入真实持有真理诅咒分支内，避免每帧无条件污染 HUD 着色器与混合状态并缓存纹理路径
@Mixin(value = HexTruthOverlayOverlay.class, remap = false)
public abstract class HexTruthOverlayMixin {
    private static final ResourceLocation TRUTH_OVERLAY = new ResourceLocation("endlessbiomes:textures/screens/truthhexoverlay3transparent.png");

    @Inject(method = "eventHandler(Lnet/minecraftforge/client/event/RenderGuiEvent$Pre;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$guardedTruthOverlay(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isClientEnabled(EndlessBiomesBugFixConfig.FIX_CLIENT_RENDERING)) {
            return;
        }
        ci.cancel();
        Player player = Minecraft.getInstance().player;
        if (player == null || !HasTruthHexProcedure.execute(player)) {
            return;
        }
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        event.getGuiGraphics().blit(TRUTH_OVERLAY, 0, 0, 0.0F, 0.0F, w, h, w, h);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
