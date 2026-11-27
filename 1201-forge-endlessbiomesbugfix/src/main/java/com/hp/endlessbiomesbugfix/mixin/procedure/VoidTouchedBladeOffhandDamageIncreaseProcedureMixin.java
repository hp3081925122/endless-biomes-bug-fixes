package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.EndlessbiomesMod;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.procedures.VoidTouchedBladeOffhandDamageIncreaseProcedure;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复虚空之刃副手追击：服务端单端、检测取消状态、避免计时中重复扣耐久/排队、使用 hurtAndBreak、记录攻击者 UUID 与 MCR-31 安全进度
@Mixin(value = VoidTouchedBladeOffhandDamageIncreaseProcedure.class, remap = false)
public abstract class VoidTouchedBladeOffhandDamageIncreaseProcedureMixin {
    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeOffhandStrike(LivingAttackEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity attacker = event.getSource().getEntity();
        if (victim == null || attacker == null || direct != attacker || victim.level().isClientSide()) {
            return;
        }
        if (!(attacker instanceof LivingEntity livingAttacker)) {
            return;
        }
        ItemStack offhand = livingAttacker.getOffhandItem();
        if (!offhand.is(EndlessbiomesModItems.VOID_TOUCHED_BLADE.get())) {
            return;
        }
        // 目标已有待触发的延迟追击时，不重复扣耐久也不重复排任务
        if (victim.getPersistentData().getDouble("voidedTicks") > 0.0) {
            return;
        }

        if (!EndlessBiomesBugFixHelper.isCreativePlayer(livingAttacker)) {
            offhand.hurtAndBreak(1, livingAttacker, e -> e.broadcastBreakEvent(EquipmentSlot.OFFHAND));
        }

        victim.getPersistentData().putDouble("voidedTicks", 12.0);
        victim.getPersistentData().putUUID("ebFixVoidedAttacker", livingAttacker.getUUID());

        EndlessbiomesMod.queueServerWork(12, () -> {
            if (!victim.isRemoved() && victim.isAlive() && !livingAttacker.isRemoved() && livingAttacker.isAlive()) {
                livingAttacker.swing(InteractionHand.OFF_HAND, true);
                EndlessBiomesBugFixHelper.grantAdvancementSafely(livingAttacker, "endlessbiomes:unavoidable");
            }
        });
    }
}
