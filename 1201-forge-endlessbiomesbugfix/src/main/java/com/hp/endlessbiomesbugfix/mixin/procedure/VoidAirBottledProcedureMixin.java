package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.IsVoidBottlableHereProcedure;
import net.mcreator.endlessbiomes.procedures.VoidAirBottledProcedure;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 VoidAirBottledProcedure：L79 将 getDuration() 错写成 getAmplifier() 致装 1 瓶瞬间清空整段 Truth、MCR-03、MCR-31 与 MCR-35
@Mixin(value = VoidAirBottledProcedure.class, remap = false)
public abstract class VoidAirBottledProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeBottleVoid(@Nullable Event event, LevelAccessor world, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF) && !EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(entity instanceof Player player)) {
            return;
        }
        if (event != null && event.isCanceled()) {
            return;
        }
        if (player.level().dimension() != Level.END) {
            return;
        }
        MobEffect truth = EndlessbiomesModMobEffects.TRUTH.get();
        MobEffectInstance active = player.getEffect(truth);
        if (active == null) {
            return;
        }
        InteractionHand hand = event instanceof PlayerInteractEvent.RightClickItem rci ? rci.getHand() : InteractionHand.MAIN_HAND;
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE)) {
            return;
        }
        if (GetVoidRiseChanceProcedure.execute(world) <= 0.0 || !IsVoidBottlableHereProcedure.execute(world, player)) {
            return;
        }

        if (!EndlessBiomesBugFixHelper.isCreativePlayer(player)) {
            held.shrink(1);
        }
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(EndlessbiomesModItems.BOTTLE_OF_VOID.get()));
        EndlessBiomesBugFixHelper.grantAdvancementSafely(player, "endlessbiomes:crazy_bottlefulof_nothin");

        // 修正原代码误取 getAmplifier() 的致命 Bug，按实际剩余时长扣减 300 tick（无限时长保持不变）
        int oldDur = active.getDuration();
        int amp = active.getAmplifier();
        if (oldDur > 0) {
            int remaining = Math.max(0, oldDur - 300);
            player.removeEffect(truth);
            if (remaining > 0) {
                player.addEffect(new MobEffectInstance(truth, remaining, amp, active.isAmbient(), active.isVisible(), active.showIcon()));
            }
        }
    }
}
