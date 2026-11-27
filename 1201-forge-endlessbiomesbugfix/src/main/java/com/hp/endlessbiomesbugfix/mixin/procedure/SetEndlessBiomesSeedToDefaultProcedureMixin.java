package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.SetEndlessBiomesSeedToDefaultProcedure;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 B1-14/B4b-07：客户端 LevelEvent.Load 捕获 getServer()==null 后把单人服务端全局噪声种子覆写回固定 100L
@Mixin(value = SetEndlessBiomesSeedToDefaultProcedure.class, remap = false)
public abstract class SetEndlessBiomesSeedToDefaultProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$serverOnlySeedInit(@Nullable Event event, LevelAccessor world, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        // 严格仅服务端初始化，杜绝客户端 ClientLevel.Load 将服务端静态噪声器覆写为 100L
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(world);
    }
}
