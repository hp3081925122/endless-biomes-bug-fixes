package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.VwooperBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

// 修复 VwooperBlock 的 MCR-08 硬编码 PickaxeItem、MCR-09 实心块误设 noOcclusion/空视觉形状/弱红石导体、MCR-40 硬编码掉落与 neighborChanged 客户端写块
@Mixin(VwooperBlock.class)
public abstract class VwooperBlockMixin extends Block {
    protected VwooperBlockMixin(Properties properties) {
        super(properties);
    }

    // MCR-09：Vwooper 为标准完整实心方块，移除构造器误加的 noOcclusion 与 isRedstoneConductor(false)
    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;noOcclusion()Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;"
            )
    )
    private static Properties ebFix$skipNoOcclusion(Properties props) {
        return props;
    }

    @Redirect(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;isRedstoneConductor(Lnet/minecraft/world/level/block/state/BlockBehaviour$StatePredicate;)Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;"
            )
    )
    private static Properties ebFix$keepSolidRedstoneConductor(Properties props, StatePredicate predicate) {
        return props;
    }

    // MCR-08：移除硬编码 instanceof PickaxeItem，还原走标准 requiresCorrectToolForDrops + mineable/pickaxe 标签
    @Inject(method = "canHarvestBlock", at = @At("HEAD"), cancellable = true, remap = false)
    private void ebFix$useStandardHarvest(BlockState state, BlockGetter world, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(super.canHarvestBlock(state, world, pos, player));
        }
    }

    // MCR-40：还原走数据包 loot_tables/blocks/vwooper.json
    @Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
    private void ebFix$useLootTableDrops(BlockState state, LootParams.Builder builder, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(super.getDrops(state, builder));
        }
    }

    // MCR-09：Vwooper 为标准完整立方体模型，恢复完整视觉碰撞体防第三人称穿模
    @Inject(method = "getVisualShape", at = @At("HEAD"), cancellable = true)
    private void ebFix$restoreSolidVisualShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(Shapes.block());
        }
    }

    // 防止 neighborChanged 在客户端修改 TRIGGERED 状态
    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void ebFix$serverOnlyNeighborChanged(BlockState state, Level world, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean moving, CallbackInfo ci) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE) && world.isClientSide()) {
            ci.cancel();
        }
    }
}
