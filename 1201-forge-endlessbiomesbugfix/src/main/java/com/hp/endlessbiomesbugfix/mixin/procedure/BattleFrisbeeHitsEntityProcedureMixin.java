package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.entity.AnklorEntity;
import net.mcreator.endlessbiomes.entity.PerishedShiftlingEntity;
import net.mcreator.endlessbiomes.entity.RiftiteSentinelEntity;
import net.mcreator.endlessbiomes.entity.ShiftlingEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.procedures.BattleFrisbeeHitsEntityProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复战斗飞盘命中实体：服务端单端执行、幂等锁杜绝盾牌/无敌反弹无限刷盘、无主时安全掉落（MCR-19）、按物品类型检索裂隙碎片（MCR-24）
@Mixin(value = BattleFrisbeeHitsEntityProcedure.class, remap = false)
public abstract class BattleFrisbeeHitsEntityProcedureMixin {
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeHitEntity(LevelAccessor world, double x, double y, double z, Entity entity, Entity immediatesourceentity, Entity sourceentity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity == null || immediatesourceentity == null || immediatesourceentity.isRemoved()) {
            return;
        }
        if (immediatesourceentity.getPersistentData().getBoolean("ebFixReturned")) {
            return;
        }

        // 保留原版对免疫弹射物实体的不回收/不触发判定
        boolean anklorBlocked = entity instanceof AnklorEntity
                && sourceentity != null
                && (entity.getY() + entity.getBbHeight() >= sourceentity.getY() + sourceentity.getBbHeight())
                && (entity.getY() + entity.getBbHeight() >= immediatesourceentity.getY());
        if (entity instanceof EnderMan
                || anklorBlocked
                || entity instanceof PerishedShiftlingEntity
                || entity instanceof ShiftlingEntity
                || entity instanceof RiftiteSentinelEntity) {
            return;
        }

        // 标记已处理并销毁弹射物，彻底阻断再次命中方块/盾牌重复刷盘
        immediatesourceentity.getPersistentData().putBoolean("ebFixReturned", true);
        immediatesourceentity.discard();

        if (EndlessBiomesBugFixHelper.isCreativePlayer(sourceentity)) {
            return;
        }

        if (sourceentity instanceof Player player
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
