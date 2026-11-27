package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.EndAltarSwitchDimensionProcedure;
import net.mcreator.endlessbiomes.procedures.EntityWalksOnEndAltarProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 EntityWalksOnEndAltarProcedure 双端爆音脱节、ticks==0 死锁刷音粒子、ticks==80 负粒子数(-2) 与非玩家实体触发
@Mixin(value = EntityWalksOnEndAltarProcedure.class, remap = false)
public abstract class EntityWalksOnEndAltarProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeAltarStepOn(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        if (serverLevel.dimension() != Level.OVERWORLD && serverLevel.dimension() != Level.END) {
            return;
        }

        double ticks = player.getPersistentData().getDouble("endAltarTicks");
        if (ticks <= 0.0) {
            ticks = 90.0;
        }

        if (ticks <= 1.0) {
            player.getPersistentData().putDouble("endAltarTicks", 90.0);
            EndAltarSwitchDimensionProcedure.execute(serverLevel, player);
            return;
        }

        ticks -= 1.0;
        player.getPersistentData().putDouble("endAltarTicks", ticks);

        if (((int) ticks) % 20 == 0) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("endlessbiomes:endaltarcharge"));
            if (sound != null) {
                serverLevel.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.NEUTRAL, 1.0F, (float) (2.0 - ticks / 90.0));
            }
            int particleCount = Math.max(1, (int) Math.round((70.0 - ticks) / 4.0));
            serverLevel.sendParticles(EndlessbiomesModParticleTypes.VOID_RISE.get(), x + 0.5, y + 1.0, z + 0.5, particleCount, 0.5, 0.5, 0.5, 0.05);
        }
    }
}
