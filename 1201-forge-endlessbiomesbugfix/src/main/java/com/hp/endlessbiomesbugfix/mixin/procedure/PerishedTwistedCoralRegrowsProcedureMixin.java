package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.IsWaterAroundProcedure;
import net.mcreator.endlessbiomes.procedures.PerishedTwistedCoralRegrowsProcedure;
import net.mcreator.endlessbiomes.procedures.SpawnTwistedFoliageProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复枯萎扭曲珊瑚再生：把 6 面互斥 else if 改为独立累加，统一用 twistedcorals 标签，仅服务端执行
@Mixin(value = PerishedTwistedCoralRegrowsProcedure.class, remap = false)
public abstract class PerishedTwistedCoralRegrowsProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$countAllSixSides(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide()) {
            return;
        }

        BlockPos pos = BlockPos.containing(x, y, z);
        int coralSides = 0;
        for (Direction dir : Direction.values()) {
            if (world.getBlockState(pos.relative(dir)).is(EndlessBiomesBugFixHelper.TAG_TWISTED_CORALS)) {
                coralSides++;
            }
        }

        boolean inEnd = (world instanceof Level lvl && lvl.dimension() == Level.END)
                || (world instanceof WorldGenLevel wgl && wgl.getLevel().dimension() == Level.END);
        RandomSource random = world.getRandom();
        if (!IsWaterAroundProcedure.execute(world, x, y, z)
                && (random.nextDouble() <= coralSides / 7.0
                || (inEnd && random.nextDouble() <= GetVoidRiseChanceProcedure.execute(world)))) {
            world.setBlock(pos, EndlessbiomesModBlocks.TWISTED_CORAL.get().defaultBlockState(), 3);
            for (Direction dir : Direction.values()) {
                if (random.nextDouble() <= 0.3) {
                    BlockPos adj = pos.relative(dir);
                    SpawnTwistedFoliageProcedure.execute(world, adj.getX(), adj.getY(), adj.getZ());
                    break;
                }
            }
        }
    }
}
