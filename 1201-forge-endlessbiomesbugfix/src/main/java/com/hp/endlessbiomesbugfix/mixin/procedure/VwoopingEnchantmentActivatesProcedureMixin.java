package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.entity.RiftiteSentinelEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEnchantments;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.VwoopingEnchantmentActivatesProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 Vwooping 附魔反击：修复 ServerPlayer 二次偏移（MCR-53）、使用 hurtAndBreak 保留耐久附魔、防卡墙与服务端单端执行
@Mixin(value = VwoopingEnchantmentActivatesProcedure.class, remap = false)
public abstract class VwoopingEnchantmentActivatesProcedureMixin {
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeVwoopingProc(LivingAttackEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        LivingEntity victim = event.getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (victim == null || direct == null || victim.level().isClientSide()) {
            return;
        }
        if (EndlessBiomesBugFixHelper.isCreativePlayer(direct)) {
            return;
        }

        ItemStack chest = victim.getItemBySlot(EquipmentSlot.CHEST);
        int vwoopingLevel = chest.isEmpty() ? 0 : chest.getEnchantmentLevel(EndlessbiomesModEnchantments.VWOOPING.get());
        boolean triggeredByEnchant = vwoopingLevel > 0
                && direct.canChangeDimensions()
                && victim.getRandom().nextDouble() < (vwoopingLevel / (vwoopingLevel + 3.0));
        boolean triggeredBySentinel = victim instanceof RiftiteSentinelEntity
                && victim.getRandom().nextDouble() < 0.4;

        if (!triggeredByEnchant && !triggeredBySentinel) {
            return;
        }

        double vwoopDist;
        if (direct instanceof LivingEntity livingDirect && livingDirect.getMaxHealth() > 0.0F) {
            vwoopDist = 0.5 + (10.0 / livingDirect.getMaxHealth());
            if (livingDirect.isFallFlying() || direct.isNoGravity()) {
                vwoopDist *= 2.0;
            }
        } else {
            vwoopDist = direct.isNoGravity() ? 2.0 : 1.0;
        }

        double dx = victim.getX() - direct.getX();
        double dy = victim.getY() - direct.getY();
        double dz = victim.getZ() - direct.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist <= 1.0E-4) {
            return;
        }

        // 先计算最终落点并做窒息检测，杜绝二次叠加偏移
        double targetX = direct.getX() - vwoopDist * (dx / dist);
        double targetY = direct.getY() - vwoopDist * (dy / dist);
        double targetZ = direct.getZ() - vwoopDist * (dz / dist);

        Level level = victim.level();
        if (EndlessBiomesBugFixHelper.canOccupyWithoutSuffocation(level, direct, targetX, targetY, targetZ)) {
            direct.teleportTo(targetX, targetY, targetZ);
            if (direct instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.teleport(targetX, targetY, targetZ, direct.getYRot(), direct.getXRot());
            }
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    (SimpleParticleType) EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(),
                    direct.getX(), direct.getY(), direct.getZ(),
                    10, 2.0, 2.0, 2.0, 1.0
            );
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TELEPORT);
        if (sound != null) {
            level.playSound(null, BlockPos.containing(victim.position()), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        // 仅在附魔触发且非创造模式且胸甲非空时走原版 hurtAndBreak（遵循耐久附魔并正确触发破损事件）
        if (triggeredByEnchant && vwoopingLevel > 0 && !chest.isEmpty() && !EndlessBiomesBugFixHelper.isCreativePlayer(victim)) {
            chest.hurtAndBreak(vwoopingLevel, victim, e -> e.broadcastBreakEvent(EquipmentSlot.CHEST));
        }
    }
}
