package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.command.SetVoidRiseCommand;
import net.mcreator.endlessbiomes.procedures.SetVoidToRiseProcedure;
import net.mcreator.endlessbiomes.procedures.SetVoidToStillProcedure;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 B1-04：/weather void_rise 与 void_still 返回正确状态码 1、输出可翻译反馈并移除冗余 FakePlayer 创建
@Mixin(value = SetVoidRiseCommand.class, remap = false)
public abstract class SetVoidRiseCommandMixin {
    @Inject(method = "registerCommand", at = @At("HEAD"), cancellable = true)
    private static void ebFix$registerCleanVoidWeather(RegisterCommandsEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        event.getDispatcher().register(
                Commands.literal("weather")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("void_rise").executes(ctx -> {
                            Level world = ctx.getSource().getUnsidedLevel();
                            SetVoidToRiseProcedure.execute(world);
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.endlessbiomes.void_rise.rise"), true);
                            return 1;
                        }))
                        .then(Commands.literal("void_still").executes(ctx -> {
                            Level world = ctx.getSource().getUnsidedLevel();
                            SetVoidToStillProcedure.execute(world);
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.endlessbiomes.void_rise.still"), true);
                            return 1;
                        }))
        );
    }
}
