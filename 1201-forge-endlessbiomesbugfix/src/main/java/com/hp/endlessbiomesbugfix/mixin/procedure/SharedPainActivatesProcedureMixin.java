package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEnchantments;
import net.mcreator.endlessbiomes.procedures.SharedPainActivatesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// 修复共享之痛附魔：防递归栈溢出（MCR-28）、排除受击本体防止抢击杀、按附魔等级缩放溢出伤害、归属攻击者并消除循环重复音效
@Mixin(value = SharedPainActivatesProcedure.class, remap = false)
public abstract class SharedPainActivatesProcedureMixin {
    private static final ResourceLocation SOUND_SHARED_PAIN = new ResourceLocation("endlessbiomes:sharedpainactivate");

    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSharedPain(LivingAttackEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide()) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity livingAttacker)) {
            return;
        }
        if (EndlessBiomesBugFixHelper.SHARED_PAIN_REENTRANT.get()) {
            return;
        }

        int level = EnchantmentHelper.getItemEnchantmentLevel(
                EndlessbiomesModEnchantments.SHARED_PAIN.get(),
                livingAttacker.getMainHandItem()
        );
        if (level <= 0) {
            return;
        }
        float victimHealth = victim.getHealth();
        float overkill = event.getAmount() - victimHealth;
        if (overkill <= 0.0F) {
            return;
        }

        Level world = victim.level();
        Vec3 center = victim.position();
        List<Mob> candidates = world.getEntitiesOfClass(
                Mob.class,
                new AABB(center, center).inflate(2.5),
                mob -> mob != victim && mob.isAlive() && mob.getTarget() == livingAttacker
        );
        if (candidates.isEmpty()) {
            return;
        }

        // 将溅射伤害归属于真实攻击者，保留击杀经验与抢夺判定；并按附魔等级（I=1/3, II=2/3, III=3/3）缩放
        float splashDamage = (float) (overkill * (level / 3.0));
        DamageSource splashSource = livingAttacker instanceof Player player
                ? world.damageSources().playerAttack(player)
                : world.damageSources().mobAttack(livingAttacker);

        boolean triggered = false;
        EndlessBiomesBugFixHelper.SHARED_PAIN_REENTRANT.set(Boolean.TRUE);
        try {
            for (Mob mob : candidates) {
                if (mob.hurt(splashSource, splashDamage)) {
                    triggered = true;
                }
            }
        } finally {
            EndlessBiomesBugFixHelper.SHARED_PAIN_REENTRANT.set(Boolean.FALSE);
        }

        if (triggered) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_SHARED_PAIN);
            if (sound != null) {
                world.playSound(null, BlockPos.containing(center), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        }
    }
}
