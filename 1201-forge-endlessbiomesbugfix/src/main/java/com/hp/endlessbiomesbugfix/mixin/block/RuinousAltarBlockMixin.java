package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.RuinousAltarBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 修复 MCR-10（移除空闲每 5 tick 永久自调度，改为献祭激活时按需调度）与 MCR-11（关闭伪容器 MenuProvider 防止第三方模组打开吞物假箱子）
@Mixin(RuinousAltarBlock.class)
public abstract class RuinousAltarBlockMixin {
    // 放置时不再启动空闲永久循环（由 RuinousAltarSacrificeProcedure 激活献祭时再调度）
    @Redirect(
            method = "onPlace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void ebFix$noIdleScheduleOnPlace(Level world, BlockPos pos, Block block, int delay) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            world.scheduleTick(pos, block, delay);
        }
    }

    // 仅在仍处于献祭倒计时（PotionTicks > 0 || SacrificeTicks > 0）时续订下一次 5 tick 调度
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"
            )
    )
    private void ebFix$scheduleOnlyWhileActive(ServerLevel world, BlockPos pos, Block block, int delay) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            world.scheduleTick(pos, block, delay);
            return;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (be != null) {
            double potionTicks = be.getPersistentData().getDouble("PotionTicks");
            double sacrificeTicks = be.getPersistentData().getDouble("SacrificeTicks");
            if (potionTicks > 0.0 || sacrificeTicks > 0.0) {
                world.scheduleTick(pos, block, delay);
            }
        }
    }

    // 祭坛不是存储箱子，屏蔽无效的 27 格 ChestMenu 暴露
    @Inject(method = "getMenuProvider", at = @At("HEAD"), cancellable = true)
    private void ebFix$disableFakeMenuProvider(BlockState state, Level worldIn, BlockPos pos, CallbackInfoReturnable<MenuProvider> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(null);
        }
    }
}
