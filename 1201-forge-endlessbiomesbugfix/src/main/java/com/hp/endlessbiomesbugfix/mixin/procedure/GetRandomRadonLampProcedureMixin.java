package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.GetRandomRadonLampProcedure;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

// 修复随机氡灯过程：原版重复出现两次 CYAN_RADON_LAMP 漏掉了 WHITE_RADON_LAMP，补回全 16 色等概率随机
@Mixin(value = GetRandomRadonLampProcedure.class, remap = false)
public abstract class GetRandomRadonLampProcedureMixin {
    @Inject(method = "execute()Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true)
    private static void ebFix$includeAllSixteenLamps(CallbackInfoReturnable<BlockState> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        Block block = switch (ThreadLocalRandom.current().nextInt(16)) {
            case 0 -> EndlessbiomesModBlocks.WHITE_RADON_LAMP.get();
            case 1 -> EndlessbiomesModBlocks.LIGHT_GRAY_RADON_LAMP.get();
            case 2 -> EndlessbiomesModBlocks.GRAY_RADON_LAMP.get();
            case 3 -> EndlessbiomesModBlocks.BLACK_RADON_LAMP.get();
            case 4 -> EndlessbiomesModBlocks.RED_RADON_LAMP.get();
            case 5 -> EndlessbiomesModBlocks.BLUE_RADON_LAMP.get();
            case 6 -> EndlessbiomesModBlocks.YELLOW_RADON_LAMP.get();
            case 7 -> EndlessbiomesModBlocks.BROWN_RADON_LAMP.get();
            case 8 -> EndlessbiomesModBlocks.CYAN_RADON_LAMP.get();
            case 9 -> EndlessbiomesModBlocks.GREEN_RADON_LAMP.get();
            case 10 -> EndlessbiomesModBlocks.LIGHT_BLUE_RADON_LAMP.get();
            case 11 -> EndlessbiomesModBlocks.LIME_RADON_LAMP.get();
            case 12 -> EndlessbiomesModBlocks.MAGENTA_RADON_LAMP.get();
            case 13 -> EndlessbiomesModBlocks.ORANGE_RADON_LAMP.get();
            case 14 -> EndlessbiomesModBlocks.PINK_RADON_LAMP.get();
            default -> EndlessbiomesModBlocks.PURPLE_RADON_LAMP.get();
        };
        cir.setReturnValue(block.defaultBlockState());
    }
}
