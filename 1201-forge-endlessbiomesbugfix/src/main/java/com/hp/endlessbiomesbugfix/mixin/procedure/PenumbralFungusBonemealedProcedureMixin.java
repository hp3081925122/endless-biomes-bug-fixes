package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.PenumbralFungusBonemealedProcedure;
import net.mcreator.endlessbiomes.procedures.SpawnPenumbralTreeProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// 修复 MCR-03（专用服崩溃）与 MCR-35（客户端幽灵大树、双持骨粉一次消耗双倍、忽略事件取消）
@Mixin(value = PenumbralFungusBonemealedProcedure.class, remap = false)
public abstract class PenumbralFungusBonemealedProcedureMixin {
    @Inject(method = "execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeBonemealFungus(@Nullable Event event, LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_DEDICATED_SERVER_CRASHES)) {
            return;
        }
        ci.cancel();
        if (entity == null || world == null) {
            return;
        }
        if (event != null && event.isCanceled()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!world.getBlockState(pos).is(EndlessbiomesModBlocks.PENUMBRAL_FUNGUS.get())) {
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        InteractionHand hand = event instanceof PlayerInteractEvent.RightClickBlock rcb ? rcb.getHand() : InteractionHand.MAIN_HAND;
        ItemStack held = living.getItemInHand(hand);
        if (!held.is(Items.BONE_MEAL)) {
            return;
        }
        if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, x + 0.5, y + 0.5, z + 0.5, 10, 0.5, 0.5, 0.5, 0.0);
            if (!EndlessBiomesBugFixHelper.isCreativePlayer(living)) {
                held.shrink(1);
            }
            if (serverLevel.getRandom().nextDouble() <= 0.1) {
                SpawnPenumbralTreeProcedure.execute(serverLevel, x, y, z);
            }
        }
        living.swing(hand, true);
        if (event instanceof PlayerInteractEvent.RightClickBlock rcb) {
            rcb.setCancellationResult(InteractionResult.sidedSuccess(world.isClientSide()));
            rcb.setCanceled(true);
        }
    }
}
