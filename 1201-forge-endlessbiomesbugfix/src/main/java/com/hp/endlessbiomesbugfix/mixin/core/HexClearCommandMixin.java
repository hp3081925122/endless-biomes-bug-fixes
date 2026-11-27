package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.command.HexClearCommand;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

// 修复 B1-16：/hexclear 支持可选目标选择器、控制台不误作用于 FakePlayer、仅清除 6 种诅咒并返回实际清理数与反馈消息
@Mixin(value = HexClearCommand.class, remap = false)
public abstract class HexClearCommandMixin {
    @Inject(method = "registerCommand", at = @At("HEAD"), cancellable = true)
    private static void ebFix$registerCleanHexClear(RegisterCommandsEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        event.getDispatcher().register(
                Commands.literal("hexclear")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            Entity self = ctx.getSource().getEntity();
                            if (!(self instanceof LivingEntity living)) {
                                ctx.getSource().sendFailure(Component.translatable("command.endlessbiomes.hexclear.no_target"));
                                return 0;
                            }
                            EndlessBiomesBugFixHelper.clearOnlyHexes(living);
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.endlessbiomes.hexclear.success", 1), true);
                            return 1;
                        })
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> {
                                    Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
                                    int cleared = 0;
                                    for (Entity target : targets) {
                                        if (target instanceof LivingEntity living) {
                                            EndlessBiomesBugFixHelper.clearOnlyHexes(living);
                                            cleared++;
                                        }
                                    }
                                    int finalCleared = cleared;
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.endlessbiomes.hexclear.success", finalCleared), true);
                                    return finalCleared;
                                }))
        );
    }
}
