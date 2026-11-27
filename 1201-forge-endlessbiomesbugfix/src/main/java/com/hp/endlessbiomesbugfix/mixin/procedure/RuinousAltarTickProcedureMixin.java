package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEnchantments;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.GetAltarBasicItemProcedure;
import net.mcreator.endlessbiomes.procedures.GetAltarRewardItemProcedure;
import net.mcreator.endlessbiomes.procedures.RuinousAltarTickProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// 修复破败祭坛：消除共享可变 ItemStack 掉落、替换 performPrefixedCommand、消除 sendBlockUpdated 泛洪、优化实体检索与玩家击退同步
@Mixin(value = RuinousAltarTickProcedure.class, remap = false)
public abstract class RuinousAltarTickProcedureMixin {
    private static final ResourceLocation SOUND_REWARD = new ResourceLocation("endlessbiomes:altarrewarditem");
    private static final ResourceLocation SOUND_BASIC = new ResourceLocation("endlessbiomes:altarbasicitem");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$tickAltarSafely(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        BlockEntity be = serverLevel.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        RandomSource random = serverLevel.getRandom();
        double potionTicks = be.getPersistentData().getDouble("PotionTicks");
        boolean dirty = false;

        if (potionTicks >= 1.0) {
            if (potionTicks == 1.0) {
                be.getPersistentData().putDouble("SacrificeTicks", 4 + 2 * Mth.nextInt(random, 3, 6));
            }
            be.getPersistentData().putDouble("PotionTicks", potionTicks - 1.0);
            dirty = true;
        }

        if (potionTicks == 8.0) {
            Player nearestPlayer = null;
            double bestDistSqr = Double.POSITIVE_INFINITY;
            double cx = x + 0.5;
            double cy = y + 0.5;
            double cz = z + 0.5;
            for (Player player : serverLevel.players()) {
                if (player.isSpectator() || player.level().dimension() != Level.END) {
                    continue;
                }
                double dx = player.getX() - cx;
                double dy = player.getY() - cy;
                double dz = player.getZ() - cz;
                double distSqr = dx * dx + dy * dy + dz * dz;
                if (distSqr < bestDistSqr) {
                    bestDistSqr = distSqr;
                    nearestPlayer = player;
                }
            }
            if (nearestPlayer != null) {
                double roll = random.nextDouble();
                int duration = 18000 + Mth.nextInt(random, 1, 18000);
                MobEffect hex;
                if (roll <= 0.22) {
                    hex = EndlessbiomesModMobEffects.WEIGHT.get();
                } else if (roll <= 0.44) {
                    hex = EndlessbiomesModMobEffects.PERPLEXION.get();
                } else if (roll <= 0.66) {
                    hex = EndlessbiomesModMobEffects.DECAY.get();
                } else if (roll <= 0.88) {
                    hex = EndlessbiomesModMobEffects.COWARDICE.get();
                } else if (roll <= 0.97) {
                    hex = EndlessbiomesModMobEffects.TRUTH.get();
                } else {
                    hex = EndlessbiomesModMobEffects.TOUGH_DIRT.get();
                }
                nearestPlayer.addEffect(new MobEffectInstance(hex, duration, 0));
            }
        }

        double ticks = be.getPersistentData().getDouble("SacrificeTicks");
        if (ticks == 1.0) {
            SoundEvent rewardSound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_REWARD);
            if (rewardSound != null) {
                serverLevel.playSound(null, pos, rewardSound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            Vec3 center = new Vec3(x + 0.5, y + 0.5, z + 0.5);
            List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(center, center).inflate(2.5),
                    e -> !e.isSpectator()
            );
            for (LivingEntity target : nearby) {
                Vec3 cur = target.getDeltaMovement();
                target.setDeltaMovement(
                        cur.x + 0.3 * (target.getX() - center.x),
                        cur.y + 0.3 * (target.getY() - center.y),
                        cur.z + 0.3 * (target.getZ() - center.z)
                );
                target.hurtMarked = true;
            }

            ItemStack reward = GetAltarRewardItemProcedure.execute();
            ItemStack toDrop;
            if (reward.getItem() == Items.ENCHANTED_BOOK) {
                // 直接构造共享之痛附魔书，彻底移除 MCR-34 performPrefixedCommand
                toDrop = EnchantedBookItem.createForEnchantment(
                        new EnchantmentInstance(EndlessbiomesModEnchantments.SHARED_PAIN.get(), 1)
                );
            } else {
                toDrop = reward.copy();
            }
            if (!toDrop.isEmpty()) {
                ItemEntity drop = new ItemEntity(serverLevel, x + 0.5, y + 1.0, z + 0.5, toDrop);
                drop.setPickUpDelay(10);
                serverLevel.addFreshEntity(drop);
            }
            serverLevel.sendParticles((SimpleParticleType) EndlessbiomesModParticleTypes.RUINOUS_PARTICLE.get(), x + 0.5, y + 0.5, z + 0.5, 16, 1.5, 1.5, 1.5, 0.0);
        } else if (ticks > 4.0 && ticks % 2.0 == 0.0) {
            SoundEvent basicSound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_BASIC);
            if (basicSound != null) {
                serverLevel.playSound(null, pos, basicSound, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            ItemStack basicItem = GetAltarBasicItemProcedure.execute();
            // 将随机次数提到循环外，且每个掉落物均独立 copy()，避免共享可变 ItemStack
            int dropCount = Mth.nextInt(random, 1, 4);
            if (!basicItem.isEmpty()) {
                for (int i = 0; i < dropCount; i++) {
                    ItemEntity drop = new ItemEntity(serverLevel, x + 0.5, y + 1.0, z + 0.5, basicItem.copy());
                    drop.setPickUpDelay(10);
                    serverLevel.addFreshEntity(drop);
                }
            }
            serverLevel.sendParticles((SimpleParticleType) EndlessbiomesModParticleTypes.RUINOUS_PARTICLE.get(), x + 0.5, y + 0.5, z + 0.5, 6, 1.5, 1.5, 1.5, 0.0);
        }

        if (ticks >= 1.0) {
            be.getPersistentData().putDouble("SacrificeTicks", ticks - 1.0);
            dirty = true;
        }
        if (dirty) {
            // 仅标记存盘脏状态，彻底消除每刻 sendBlockUpdated(..., 3) 区块网络泛洪
            be.setChanged();
        }
    }
}
