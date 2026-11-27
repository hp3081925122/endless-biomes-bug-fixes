package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.entity.PerishedShiftlingEntity;
import net.mcreator.endlessbiomes.entity.ShiftlingEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.ShiftlingAttacksProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 ShiftlingAttacksProcedure：修复 ServerPlayer 二次叠加偏移（MCR-53）、仅近战消耗裂隙碎片、服务端校验与防卡墙
@Mixin(value = ShiftlingAttacksProcedure.class, remap = false)
public abstract class ShiftlingAttacksProcedureMixin {
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "onEntityAttacked(Lnet/minecraftforge/event/entity/living/LivingAttackEvent;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeShiftlingAttack(LivingAttackEvent event, CallbackInfo ci) {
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
        Entity direct = event.getSource().getDirectEntity();
        if (attacker == null) {
            return;
        }

        boolean isShiftling = attacker instanceof ShiftlingEntity || attacker instanceof PerishedShiftlingEntity;
        boolean holdingShardMelee = direct == attacker
                && attacker instanceof LivingEntity livingAttacker
                && livingAttacker.getMainHandItem().is(EndlessbiomesModItems.RIFTITE_SHARD.get());

        if (!isShiftling && !holdingShardMelee) {
            return;
        }

        double dx = attacker.getX() - victim.getX();
        double dy = attacker.getY() - victim.getY();
        double dz = attacker.getZ() - victim.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.01;
        // 预先固定目标坐标，避免 teleportTo 后 ServerPlayer.connection.teleport 再次累加位移
        double targetX = victim.getX() - (dx / dist);
        double targetY = victim.getY() - (dy / dist);
        double targetZ = victim.getZ() - (dz / dist);

        Level level = victim.level();
        if (EndlessBiomesBugFixHelper.canOccupyWithoutSuffocation(level, victim, targetX, targetY, targetZ)) {
            victim.teleportTo(targetX, targetY, targetZ);
            if (victim instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.teleport(targetX, targetY, targetZ, victim.getYRot(), victim.getXRot());
            }
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    (SimpleParticleType) EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(),
                    attacker.getX(), attacker.getY(), attacker.getZ(),
                    10, 2.0, 2.0, 2.0, 1.0
            );
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TELEPORT);
        if (sound != null) {
            level.playSound(null, BlockPos.containing(victim.position()), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }

        if (!isShiftling && !EndlessBiomesBugFixHelper.isCreativePlayer(attacker) && attacker instanceof LivingEntity livingAttacker) {
            ItemStack mainHand = livingAttacker.getMainHandItem();
            if (!mainHand.isEmpty() && mainHand.is(EndlessbiomesModItems.RIFTITE_SHARD.get())) {
                mainHand.shrink(1);
            }
        }
    }
}
