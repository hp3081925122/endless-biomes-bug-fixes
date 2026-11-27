package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.network.EndlessbiomesModVariables;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 MCR-04：MapVariables.get 缺失判空与跨世界客户端静态残留
@Mixin(value = EndlessbiomesModVariables.MapVariables.class, remap = false)
public abstract class MapVariablesMixin {
    @Shadow
    static EndlessbiomesModVariables.MapVariables clientSide;

    static {
        EndlessBiomesBugFixHelper.registerClientLogoutHook(() ->
                clientSide = new EndlessbiomesModVariables.MapVariables()
        );
    }

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeGet(LevelAccessor world, CallbackInfoReturnable<EndlessbiomesModVariables.MapVariables> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        if (world instanceof ServerLevelAccessor serverLevelAcc) {
            ServerLevel level = serverLevelAcc.getLevel();
            MinecraftServer server = level != null ? level.getServer() : null;
            ServerLevel overworld = server != null ? server.getLevel(Level.OVERWORLD) : null;
            if (overworld == null) {
                cir.setReturnValue(clientSide);
                return;
            }
            EndlessbiomesModVariables.MapVariables data = overworld.getDataStorage().computeIfAbsent(
                    EndlessbiomesModVariables.MapVariables::load,
                    EndlessbiomesModVariables.MapVariables::new,
                    EndlessbiomesModVariables.MapVariables.DATA_NAME
            );
            cir.setReturnValue(data);
        } else {
            cir.setReturnValue(clientSide);
        }
    }
}
