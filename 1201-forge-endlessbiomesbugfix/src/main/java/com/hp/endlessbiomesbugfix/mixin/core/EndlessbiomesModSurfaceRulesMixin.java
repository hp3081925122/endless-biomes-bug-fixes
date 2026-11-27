package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModSurfaceRules;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 B1-03：禁用末地维度时开服 NPE、Direct Holder 崩服及强插无效 END_STONE 规则覆写第三方地表规则
@Mixin(value = EndlessbiomesModSurfaceRules.class, remap = false)
public abstract class EndlessbiomesModSurfaceRulesMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private static void ebFix$skipRedundantEndStoneRules(ServerAboutToStartEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        // 原方法仅给 penumbral_forest 与 twisted_reef 强插地皮/地下均为 END_STONE 的规则，
        // 与末地默认填充方块完全一致，却会覆盖数据包及其他末地模组的自定义地表规则，并在无末地维度时直接 NPE 崩服。
        ci.cancel();
    }
}
