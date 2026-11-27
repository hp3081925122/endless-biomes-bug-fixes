package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.SetEndlessBiomeSeedProcedure;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 SetEndlessBiomeSeedProcedure 在客户端/假世界缺 getServer() 判空 NPE 及每次实体跨维重复重建噪声器的问题
@Mixin(value = SetEndlessBiomeSeedProcedure.class, remap = false)
public abstract class SetEndlessBiomeSeedProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSeedUpdate(@Nullable Event event, LevelAccessor world, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(world);
    }
}
