package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.AnklorEntity;
import net.mcreator.endlessbiomes.procedures.ReduceDamageIfLowerVerticallyProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 Anklor 腹部护甲减伤：放行 BYPASSES_INVULNERABILITY（如 /kill）、服务端单端发声、检查事件取消态
@Mixin(value = ReduceDamageIfLowerVerticallyProcedure.class, remap = false)
public abstract class ReduceDamageIfLowerVerticallyProcedureMixin {
    private static final ResourceLocation SOUND_RESIST = new ResourceLocation("endlessbiomes:anklorresistsdamage");

    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeAnklorArmor(LivingAttackEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity attacker = event.getSource().getEntity();
        if (!(victim instanceof AnklorEntity) || direct == null || attacker == null || victim.level().isClientSide()) {
            return;
        }
        double victimTop = victim.getY() + victim.getBbHeight();
        if (victimTop >= attacker.getY() + attacker.getBbHeight() && victimTop >= direct.getY()) {
            event.setCanceled(true);
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_RESIST);
            if (sound != null) {
                victim.level().playSound(null, BlockPos.containing(victim.position()), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        }
    }
}
