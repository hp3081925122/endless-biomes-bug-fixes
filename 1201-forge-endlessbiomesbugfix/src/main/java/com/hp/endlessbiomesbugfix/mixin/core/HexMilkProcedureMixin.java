package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.procedures.HexMilkProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 禁用原版每 tick 双端轮询 NBT 重施诅咒的脆弱实现（已由 LivingEntityHexMilkMixin 在 curePotionEffects 精确接管），彻底根治诅咒永久卡死与 MCR-27 风暴
@Mixin(value = HexMilkProcedure.class, remap = false)
public abstract class HexMilkProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$disableBuggyTickLoop(@Nullable Event event, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        // 顺带清除旧存档可能遗留的卡死 NBT 键
        if (entity != null && !entity.level().isClientSide() && entity.getPersistentData().contains("cowardTicks")) {
            EndlessBiomesBugFixHelper.clearStaleHexMilkTags(entity);
        }
    }
}
