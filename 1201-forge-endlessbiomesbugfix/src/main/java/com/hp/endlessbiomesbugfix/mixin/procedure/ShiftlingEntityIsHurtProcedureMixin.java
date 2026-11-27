package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.PerishedShiftlingEntity;
import net.mcreator.endlessbiomes.entity.RiftiteSentinelEntity;
import net.mcreator.endlessbiomes.entity.ShiftlingEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEnchantments;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.ShiftlingEntityIsHurtProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 Shiftling 远程弹射物反射：仅拦截真实 Projectile、放行 BYPASSES_INVULNERABILITY、更新反射归属、服务端单端执行
@Mixin(value = ShiftlingEntityIsHurtProcedure.class, remap = false)
public abstract class ShiftlingEntityIsHurtProcedureMixin {
    private static final ResourceLocation SOUND_ENDERMAN_TP = new ResourceLocation("entity.enderman.teleport");

    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeProjectileReflect(LivingAttackEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity shooter = event.getSource().getEntity();
        if (victim == null || direct == null || shooter == null || victim.level().isClientSide()) {
            return;
        }
        // 仅反射真实弹射物，避免把间接魔法/区域效果云当弹射物传送
        if (shooter == direct || !(direct instanceof Projectile projectile)) {
            return;
        }

        ItemStack chest = victim.getItemBySlot(EquipmentSlot.CHEST);
        int vwoopingLevel = chest.isEmpty() ? 0 : chest.getEnchantmentLevel(EndlessbiomesModEnchantments.VWOOPING.get());
        boolean shouldReflect = victim instanceof ShiftlingEntity
                || victim instanceof PerishedShiftlingEntity
                || victim instanceof RiftiteSentinelEntity
                || (vwoopingLevel > 0 && victim.getRandom().nextDouble() < (vwoopingLevel / (vwoopingLevel + 5.0)));

        if (!shouldReflect) {
            return;
        }

        Vec3 vel = projectile.getDeltaMovement();
        // 避免传送到射击者脚底地下，抬高至射击者躯干高度并反转速度
        double tx = shooter.getX() - vel.x;
        double ty = shooter.getY() + shooter.getBbHeight() * 0.5 - vel.y;
        double tz = shooter.getZ() - vel.z;
        projectile.setOwner(victim);
        projectile.teleportTo(tx, ty, tz);
        projectile.setDeltaMovement(vel.scale(-1.0));
        projectile.hurtMarked = true;

        Level level = victim.level();
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_ENDERMAN_TP);
        if (sound != null) {
            level.playSound(null, BlockPos.containing(tx, ty, tz), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    (SimpleParticleType) EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(),
                    tx, ty, tz, 10, 2.0, 2.0, 2.0, 1.0
            );
        }
        event.setCanceled(true);
    }
}
