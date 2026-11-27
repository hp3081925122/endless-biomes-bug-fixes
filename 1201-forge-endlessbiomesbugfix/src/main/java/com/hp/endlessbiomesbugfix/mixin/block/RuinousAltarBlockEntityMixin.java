package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.entity.RuinousAltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

// 修复 MCR-11（0 槽位伪容器禁止暴露 ITEM_HANDLER、缓存空槽数组、补全 invalidateCaps）与 MCR-43（名称改翻译键并保留 CustomName）
@Mixin(RuinousAltarBlockEntity.class)
public abstract class RuinousAltarBlockEntityMixin extends RandomizableContainerBlockEntity {
    @Unique
    private static final int[] EBFIX$EMPTY_SLOTS = new int[0];

    @Shadow(remap = false)
    @Final
    private LazyOptional<? extends IItemHandler>[] handlers;

    protected RuinousAltarBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void ebFix$cachedEmptySlots(Direction side, CallbackInfoReturnable<int[]> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(EBFIX$EMPTY_SLOTS);
        }
    }

    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
    private void ebFix$denyPlace(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void ebFix$denyTake(int index, ItemStack stack, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void ebFix$hideFakeItemHandler(Capability<T> capability, @Nullable Direction facing, CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE) && capability == ForgeCapabilities.ITEM_HANDLER) {
            cir.setReturnValue(LazyOptional.empty());
        }
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (this.handlers != null) {
            for (LazyOptional<? extends IItemHandler> handler : this.handlers) {
                if (handler != null) {
                    handler.invalidate();
                }
            }
        }
    }

    @Inject(method = "getDefaultName", at = @At("HEAD"), cancellable = true)
    private void ebFix$translatableDefaultName(CallbackInfoReturnable<Component> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.LOCALIZE_HARDCODED_TEXTS)) {
            cir.setReturnValue(Component.translatable("block.endlessbiomes.ruinous_altar"));
        }
    }

    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void ebFix$translatableDisplayName(CallbackInfoReturnable<Component> cir) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.LOCALIZE_HARDCODED_TEXTS)) {
            cir.setReturnValue(super.getDisplayName());
        }
    }
}
