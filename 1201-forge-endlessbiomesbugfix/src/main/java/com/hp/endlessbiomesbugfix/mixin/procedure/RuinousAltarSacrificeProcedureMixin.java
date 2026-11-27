package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.RuinousAltarSacrificeProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 RuinousAltarSacrificeProcedure：取消重复的 RightClickBlock 监听（仅留 Block#use 入口防 4 重触发）、加献祭进行中锁、MCR-31 进度判空并按需启动 5 tick 调度
@Mixin(value = RuinousAltarSacrificeProcedure.class, remap = false)
public abstract class RuinousAltarSacrificeProcedureMixin {
    @Inject(method = "onRightClickBlock", at = @At("HEAD"), cancellable = true)
    private static void ebFix$disableDuplicateEventListener(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            // RuinousAltarBlock#use 已直接调用 execute(...)，禁用此处重复事件监听避免右键一次双端触发 4 次
            ci.cancel();
        }
    }

    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSacrifice(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel) || entity == null || entity.isShiftKeyDown()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!serverLevel.getBlockState(pos).is(EndlessbiomesModBlocks.RUINOUS_ALTAR.get())) {
            return;
        }
        BlockEntity be = serverLevel.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        // 正在献祭期间禁止重复激活重置倒计时
        if (be.getPersistentData().getDouble("PotionTicks") > 0.0 || be.getPersistentData().getDouble("SacrificeTicks") > 0.0) {
            return;
        }

        Player nearest = null;
        double bestDistSqr = Double.POSITIVE_INFINITY;
        for (Player p : serverLevel.players()) {
            if (p.level().dimension() != Level.END) {
                continue;
            }
            double d = p.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
            if (d < bestDistSqr) {
                bestDistSqr = d;
                nearest = p;
            }
        }
        if (nearest == null) {
            return;
        }
        if (nearest.hasEffect(EndlessbiomesModMobEffects.COWARDICE.get())
                || nearest.hasEffect(EndlessbiomesModMobEffects.DECAY.get())
                || nearest.hasEffect(EndlessbiomesModMobEffects.TOUGH_DIRT.get())
                || nearest.hasEffect(EndlessbiomesModMobEffects.PERPLEXION.get())
                || nearest.hasEffect(EndlessbiomesModMobEffects.WEIGHT.get())
                || nearest.hasEffect(EndlessbiomesModMobEffects.TRUTH.get())) {
            return;
        }

        EndlessBiomesBugFixHelper.grantAdvancementSafely(nearest, "endlessbiomes:a_noble_sacrifice");
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("endlessbiomes:altarsacrifice"));
        if (sound != null) {
            serverLevel.playSound(null, pos, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        be.getPersistentData().putDouble("PotionTicks", 8.0);
        be.setChanged();
        // 按需启动 5 tick 计划刻
        serverLevel.scheduleTick(pos, EndlessbiomesModBlocks.RUINOUS_ALTAR.get(), 5);
    }
}
