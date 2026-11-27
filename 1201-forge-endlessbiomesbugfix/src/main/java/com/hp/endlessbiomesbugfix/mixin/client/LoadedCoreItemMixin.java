package com.hp.endlessbiomesbugfix.mixin.client;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.item.LoadedCoreItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 P0 客户端崩溃：LoadedCoreItem#isFoil 在 Minecraft.getInstance().player == null（主菜单/JEI 索引/进服瞬间）时直接 NPE
@Mixin(LoadedCoreItem.class)
public abstract class LoadedCoreItemMixin {
    @Inject(method = "isFoil", at = @At("HEAD"), cancellable = true)
    private void ebFix$guardNullPlayer(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (EndlessBiomesBugFixConfig.COMMON_SPEC.isLoaded() && !EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.player.level() == null) {
            cir.setReturnValue(false);
        }
    }
}
