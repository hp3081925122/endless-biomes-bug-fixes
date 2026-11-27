package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.VoidedTickCounterProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复虚空之刃延迟追击计时：仅服务端、无标记快速跳过、正确将追击伤害归属原攻击者（保留击杀/经验/抢夺）
@Mixin(value = VoidedTickCounterProcedure.class, remap = false)
public abstract class VoidedTickCounterProcedureMixin {
    private static final ResourceLocation SOUND_SWING = new ResourceLocation("endlessbiomes:voidtouchedbladesswing");

    @Inject(method = "onEntityTick(Lnet/minecraftforge/event/entity/living/LivingEvent$LivingTickEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$fastVoidedTick(LivingEvent.LivingTickEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide() || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        if (!data.contains("voidedTicks")) {
            return;
        }
        double voidedTicks = data.getDouble("voidedTicks");
        if (voidedTicks <= 0.0) {
            data.remove("voidedTicks");
            data.remove("ebFixVoidedAttacker");
            return;
        }

        if (voidedTicks == 1.0 && entity.isAlive()) {
            DamageSource src = serverLevel.damageSources().generic();
            if (data.hasUUID("ebFixVoidedAttacker")) {
                Entity attacker = serverLevel.getEntity(data.getUUID("ebFixVoidedAttacker"));
                if (attacker instanceof Player player) {
                    src = serverLevel.damageSources().playerAttack(player);
                } else if (attacker instanceof LivingEntity livingAttacker) {
                    src = serverLevel.damageSources().mobAttack(livingAttacker);
                }
            }
            entity.hurt(src, 4.0F);
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_SWING);
            if (sound != null) {
                serverLevel.playSound(null, BlockPos.containing(entity.position()), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            serverLevel.sendParticles(
                    (SimpleParticleType) EndlessbiomesModParticleTypes.VOID_BLADE_LEFT_PARTICLE.get(),
                    entity.getX(), entity.getY(), entity.getZ(),
                    8, 1.5, 1.5, 1.5, 0.0
            );
            data.remove("voidedTicks");
            data.remove("ebFixVoidedAttacker");
        } else {
            data.putDouble("voidedTicks", voidedTicks - 1.0);
        }
    }
}
