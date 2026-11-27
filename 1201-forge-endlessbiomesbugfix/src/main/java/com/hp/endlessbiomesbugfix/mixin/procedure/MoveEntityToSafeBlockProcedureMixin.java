package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.MoveEntityToSafeBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 MoveEntityToSafeBlockProcedure 找不到方块把玩家空投进虚空 Y=60 摔死、漏扫 Y<60、未居中、MCR-31 进度 NPE 与 MCR-35 双端执行
@Mixin(value = MoveEntityToSafeBlockProcedure.class, remap = false)
public abstract class MoveEntityToSafeBlockProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeLandingSearch(@Nullable Event event, LevelAccessor world, double x, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!entity.getPersistentData().getBoolean("safelyVwoop")) {
            return;
        }
        entity.getPersistentData().putBoolean("safelyVwoop", false);

        Vec3 landing = EndlessBiomesBugFixHelper.findOrBuildSafeLanding(serverLevel, x, z, 48, true);
        entity.fallDistance = 0.0F;
        entity.teleportTo(landing.x, landing.y, landing.z);
        if (entity instanceof ServerPlayer sp) {
            sp.connection.teleport(landing.x, landing.y, landing.z, entity.getYRot(), entity.getXRot());
        }
        serverLevel.sendParticles(EndlessbiomesModParticleTypes.VOID_RISE.get(), landing.x, landing.y, landing.z, 10, 2.0, 2.0, 2.0, 1.0);
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("endlessbiomes:changedimension"));
        if (sound != null) {
            serverLevel.playSound(null, BlockPos.containing(landing), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        EndlessBiomesBugFixHelper.grantAdvancementSafely(entity, "endlessbiomes:frick_the_portals");
    }
}
