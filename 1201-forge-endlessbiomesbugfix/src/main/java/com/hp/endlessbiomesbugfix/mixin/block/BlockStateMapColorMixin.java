package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 修复 MCR-07：为 Endless Biomes 缺失 .mapColor(...) 的全部 89 个方块提供精确非 NONE 地图色（O(1) 缓存查询）
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateMapColorMixin {
    @Unique
    private static final Map<Block, MapColor> EBFIX$COLOR_CACHE = new ConcurrentHashMap<>();

    @Shadow
    public abstract Block getBlock();

    @Inject(method = "getMapColor", at = @At("RETURN"), cancellable = true)
    private void ebFix$provideMissingMapColor(BlockGetter level, BlockPos pos, CallbackInfoReturnable<MapColor> cir) {
        if (cir.getReturnValue() != MapColor.NONE
                || !EndlessBiomesBugFixConfig.COMMON_SPEC.isLoaded()
                || !EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE.get()) {
            return;
        }
        Block block = this.getBlock();
        MapColor cached = EBFIX$COLOR_CACHE.get(block);
        if (cached == null) {
            MapColor resolved = EndlessBiomesBugFixHelper.getFallbackMapColor(block);
            cached = resolved != null ? resolved : MapColor.NONE;
            EBFIX$COLOR_CACHE.put(block, cached);
        }
        if (cached != MapColor.NONE) {
            cir.setReturnValue(cached);
        }
    }
}
