package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.entity.ShiftlingEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.ShiftlingRiftiteTeleportProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复喂食 Shiftling 裂隙碎片传送：服务端单端执行、限制已加载区块与合理高度上限、仅在找到落点后扣物品、MCR-31 进度安全发放
@Mixin(value = ShiftlingRiftiteTeleportProcedure.class, remap = false)
public abstract class ShiftlingRiftiteTeleportProcedureMixin {
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "onRightClickEntity(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$EntityInteract;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeShiftlingRiftiteTeleport(PlayerInteractEvent.EntityInteract event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (event == null || event.isCanceled()) {
            return;
        }
        Entity target = event.getTarget();
        Player player = event.getEntity();
        if (!(target instanceof ShiftlingEntity) || player == null) {
            return;
        }
        if (player == ((Mob) target).getTarget()) {
            return;
        }
        InteractionHand hand = event.getHand();
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(EndlessbiomesModItems.RIFTITE_SHARD.get())) {
            return;
        }

        Level level = event.getLevel();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }

        int originX = Mth.floor(target.getX());
        int originY = Mth.floor(target.getY());
        int originZ = Mth.floor(target.getZ());
        int maxY = Math.min(255, serverLevel.getMaxBuildHeight() - 3);
        RandomSource random = serverLevel.getRandom();

        BlockPos landing = null;
        BlockPos.MutableBlockPos checkPos = new BlockPos.MutableBlockPos();
        int searchSpread = 0;

        // 限制最大搜索半径在 64 格内且跳过未加载区块，防止同步强制生成数百个区块卡服
        for (int attempt = 0; attempt < 64 && landing == null; attempt++) {
            int cx = originX + (searchSpread == 0 ? 0 : Mth.nextInt(random, -searchSpread, searchSpread));
            int cz = originZ + (searchSpread == 0 ? 0 : Mth.nextInt(random, -searchSpread, searchSpread));
            if (serverLevel.hasChunk(cx >> 4, cz >> 4)) {
                for (int cy = originY + 1; cy <= maxY; cy++) {
                    checkPos.set(cx, cy, cz);
                    if (serverLevel.getBlockState(checkPos).isFaceSturdy(serverLevel, checkPos, Direction.UP)
                            && serverLevel.isEmptyBlock(checkPos.above())
                            && serverLevel.isEmptyBlock(checkPos.above(2))) {
                        landing = checkPos.immutable();
                        break;
                    }
                }
            }
            searchSpread = Math.min(64, searchSpread + 2);
        }

        if (landing == null) {
            landing = new BlockPos(originX, originY, originZ);
        }

        if (!EndlessBiomesBugFixHelper.isCreativePlayer(player)) {
            held.shrink(1);
        }

        double tx = landing.getX() + 0.5;
        double ty = landing.getY() + 1.0;
        double tz = landing.getZ() + 0.5;
        player.fallDistance = 0.0F;
        player.teleportTo(tx, ty, tz);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.teleport(tx, ty, tz, player.getYRot(), player.getXRot());
        }
        player.fallDistance = 0.0F;

        EndlessBiomesBugFixHelper.grantAdvancementSafely(player, "endlessbiomes:little_green_men");

        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TELEPORT);
        if (sound != null) {
            serverLevel.playSound(null, landing, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        serverLevel.sendParticles(
                (SimpleParticleType) EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(),
                tx, ty, tz, 10, 2.0, 2.0, 2.0, 1.0
        );
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }
}
