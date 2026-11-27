package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.PerplexionOnEffectActiveTickProcedure;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 根治困惑诅咒双端随机不同步导致的物品复制/吞失（社区高发 Bug）以及非玩家实体 36 格越界崩溃
@Mixin(value = PerplexionOnEffectActiveTickProcedure.class, remap = false)
public abstract class PerplexionOnEffectActiveTickProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$atomicServerPlayerSwap(Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        // 仅服务端真实玩家执行，非玩家实体（仅 6 格装备栏）直接跳过防止 IndexOutOfBoundsException
        if (!(entity instanceof ServerPlayer player) || player.level().isClientSide()) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        double ticks = player.getPersistentData().getDouble("perplexionTicks");
        if (ticks <= 0.0) {
            Inventory inv = player.getInventory();
            int size = inv.items.size();
            if (size >= 2) {
                RandomSource random = player.getRandom();
                int idx1 = random.nextInt(size);
                int idx2 = (idx1 + 1 + random.nextInt(size - 1)) % size;
                ItemStack stack1 = inv.items.get(idx1);
                ItemStack stack2 = inv.items.get(idx2);
                if (!stack1.isEmpty() || !stack2.isEmpty()) {
                    inv.items.set(idx1, stack2);
                    inv.items.set(idx2, stack1);
                    inv.setChanged();
                    player.containerMenu.broadcastChanges();
                }
            }
            player.getPersistentData().putDouble("perplexionTicks", 100 + Mth.nextInt(player.getRandom(), 0, 200));
        } else {
            player.getPersistentData().putDouble("perplexionTicks", ticks - 1.0);
        }
    }
}
