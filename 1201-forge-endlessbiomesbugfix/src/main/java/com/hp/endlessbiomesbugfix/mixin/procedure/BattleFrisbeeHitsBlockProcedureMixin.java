package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.procedures.BattleFrisbeeHitsBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复战斗飞盘撞击方块：发射者为 null 时仍安全掉落不吞盘（MCR-19）、按物品类型检索裂隙碎片（MCR-24）、服务端单端发声
@Mixin(value = BattleFrisbeeHitsBlockProcedure.class, remap = false)
public abstract class BattleFrisbeeHitsBlockProcedureMixin {
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeHitBlock(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (EndlessBiomesBugFixHelper.isCreativePlayer(entity)) {
            return;
        }

        if (entity instanceof Player player
                && EndlessBiomesBugFixHelper.hasItemInInventory(player, EndlessbiomesModItems.RIFTITE_SHARD.get())
                && EndlessBiomesBugFixHelper.consumeOneItem(player, EndlessbiomesModItems.RIFTITE_SHARD.get())) {
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(EndlessbiomesModItems.BATTLE_FRISBEE.get()));
            player.getCooldowns().addCooldown(EndlessbiomesModItems.BATTLE_FRISBEE.get(), 30);
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TELEPORT);
            if (sound != null) {
                serverLevel.playSound(null, BlockPos.containing(player.position()), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            return;
        }

        ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(EndlessbiomesModItems.BATTLE_FRISBEE.get()));
        drop.setPickUpDelay(10);
        serverLevel.addFreshEntity(drop);
    }
}
