package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.MoveEntityToEndAltarProcedure;
import net.mcreator.endlessbiomes.procedures.MoveEntityToSafeBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 MCR-33（587,520 格单 tick 同步扫块冻结）、Y>=191 漏扫、落点 -0.5 摔虚空、MCR-31 进度 NPE 与 MCR-35 双端轮询
@Mixin(value = MoveEntityToEndAltarProcedure.class, remap = false)
public abstract class MoveEntityToEndAltarProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$fastAltarSearch(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!entity.getPersistentData().getBoolean("altarVwoop")) {
            return;
        }
        entity.getPersistentData().putBoolean("altarVwoop", false);

        BlockPos nearest = EndlessBiomesBugFixHelper.findNearestBlockFast(
                serverLevel, EndlessbiomesModBlocks.END_ALTAR.get(), x, y, z, 24
        );
        if (nearest != null) {
            double tx = nearest.getX() + 0.5;
            double ty = nearest.getY() + 1.0;
            double tz = nearest.getZ() + 0.5;
            entity.fallDistance = 0.0F;
            entity.teleportTo(tx, ty, tz);
            if (entity instanceof ServerPlayer sp) {
                sp.connection.teleport(tx, ty, tz, entity.getYRot(), entity.getXRot());
            }
            serverLevel.sendParticles(EndlessbiomesModParticleTypes.VOID_RISE.get(), tx, ty, tz, 10, 2.0, 2.0, 2.0, 1.0);
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("endlessbiomes:changedimension"));
            if (sound != null) {
                serverLevel.playSound(null, nearest, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            EndlessBiomesBugFixHelper.grantAdvancementSafely(entity, "endlessbiomes:frick_the_portals");
        } else {
            entity.getPersistentData().putBoolean("safelyVwoop", true);
            MoveEntityToSafeBlockProcedure.execute(serverLevel, x, z, entity);
        }
    }
}
