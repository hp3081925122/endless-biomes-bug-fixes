package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.procedures.LoadedCoreTeleportsUserProcedure;
import net.mcreator.endlessbiomes.procedures.TeleportFarUpwardsProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 LoadedCoreTeleportsUserProcedure：MCR-31 进度判空、MCR-35 服务端独占防客户端假死扣物与双音效、使用真实 getMinBuildHeight()
@Mixin(value = LoadedCoreTeleportsUserProcedure.class, remap = false)
public abstract class LoadedCoreTeleportsUserProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeLoadedCoreTeleport(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        int minY = serverLevel.getMinBuildHeight();
        if (y > minY - 20.0) {
            return;
        }
        ItemStack main = living.getMainHandItem();
        ItemStack off = living.getOffhandItem();
        ItemStack coreStack = null;
        if (main.is(EndlessbiomesModItems.LOADED_CORE.get())) {
            coreStack = main;
        } else if (off.is(EndlessbiomesModItems.LOADED_CORE.get())) {
            coreStack = off;
        }
        if (coreStack == null) {
            return;
        }

        TeleportFarUpwardsProcedure.execute(serverLevel, x, minY + 1.0, z, living);
        if (!EndlessBiomesBugFixHelper.isCreativePlayer(living)) {
            coreStack.shrink(1);
        }
        EndlessBiomesBugFixHelper.grantAdvancementSafely(living, "endlessbiomes:enter_the_void");
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("endlessbiomes:coreactivated"));
        if (sound != null) {
            serverLevel.playSound(null, BlockPos.containing(living.getX(), living.getY(), living.getZ()), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
