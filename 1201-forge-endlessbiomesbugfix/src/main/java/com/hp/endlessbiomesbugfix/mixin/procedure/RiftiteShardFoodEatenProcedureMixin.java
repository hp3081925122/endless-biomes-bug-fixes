package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.RiftiteShardFoodEatenProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复裂隙碎片向上瞬移：shrink 前缓存物品类型修复最后 1 个不进冷却（MCR-23）、仅找到有效落点时才消耗与发声、支持流体标签
@Mixin(value = RiftiteShardFoodEatenProcedure.class, remap = false)
public abstract class RiftiteShardFoodEatenProcedureMixin {
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeRiftiteShardUse(LevelAccessor world, double x, double y, double z, Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || entity == null || itemstack == null || itemstack.isEmpty() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        // 先缓存 Item 引用，防止最后一个碎片 shrink(1) 变 Items.AIR 后冷却加错物品
        Item usedItem = itemstack.getItem();
        int bx = Mth.floor(x);
        int baseY = Mth.floor(y);
        int bz = Mth.floor(z);
        int maxY = Math.min(baseY + 16, serverLevel.getMaxBuildHeight() - 3);

        int landingY = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos check = new BlockPos.MutableBlockPos();
        for (int cy = baseY + 1; cy <= maxY; cy++) {
            check.set(bx, cy, bz);
            BlockState floorState = serverLevel.getBlockState(check);
            boolean validFloor = floorState.isFaceSturdy(serverLevel, check, Direction.UP)
                    || floorState.is(BlockTags.LEAVES)
                    || floorState.getFluidState().is(FluidTags.WATER);
            if (validFloor && serverLevel.isEmptyBlock(check.above()) && serverLevel.isEmptyBlock(check.above(2))) {
                landingY = cy;
                break;
            }
        }

        if (landingY == Integer.MIN_VALUE) {
            return;
        }

        double targetY = landingY + 1.0;
        entity.fallDistance = 0.0F;
        entity.teleportTo(x, targetY, z);
        if (entity instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.teleport(x, targetY, z, entity.getYRot(), entity.getXRot());
        }
        entity.fallDistance = 0.0F;

        if (!EndlessBiomesBugFixHelper.isCreativePlayer(entity)) {
            itemstack.shrink(1);
        }

        serverLevel.sendParticles(
                (SimpleParticleType) EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(),
                x, targetY, z, 10, 2.0, 2.0, 2.0, 1.0
        );
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TELEPORT);
        if (sound != null) {
            serverLevel.playSound(null, BlockPos.containing(x, targetY, z), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        if (entity instanceof Player player && !EndlessBiomesBugFixHelper.isCreativePlayer(player)) {
            player.getCooldowns().addCooldown(usedItem, 60);
        }
    }
}
