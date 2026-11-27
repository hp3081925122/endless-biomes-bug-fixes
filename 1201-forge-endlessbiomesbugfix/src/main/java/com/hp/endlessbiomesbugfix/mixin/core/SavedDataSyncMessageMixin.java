package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.network.EndlessbiomesModVariables;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-04：SavedDataSyncMessage 编解码在 data==null 时不对称导致网络流错位
@Mixin(value = EndlessbiomesModVariables.SavedDataSyncMessage.class, remap = false)
public abstract class SavedDataSyncMessageMixin {
    @Shadow
    @Final
    private int type;

    @Shadow
    private SavedData data;

    @Inject(method = "buffer", at = @At("HEAD"), cancellable = true)
    private static void ebFix$symmetricBuffer(EndlessbiomesModVariables.SavedDataSyncMessage message, FriendlyByteBuf buffer, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        SavedDataSyncMessageMixin accessor = (SavedDataSyncMessageMixin) (Object) message;
        buffer.writeInt(accessor.type);
        if (accessor.data != null) {
            buffer.writeNbt(accessor.data.save(new CompoundTag()));
        } else {
            buffer.writeNbt(new CompoundTag());
        }
    }
}
