package com.hp.endlessbiomesbugfix.mixin.block;

import net.mcreator.endlessbiomes.block.PolishedArkanPressurePlateBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// 修复 PolishedArkanPressurePlateBlock 误用 BlockSetType.IRON（金属音效）的问题，修正为与按钮一致的 BlockSetType.STONE
@Mixin(PolishedArkanPressurePlateBlock.class)
public abstract class PolishedArkanPressurePlateBlockMixin {
    @ModifyArg(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/PressurePlateBlock;<init>(Lnet/minecraft/world/level/block/PressurePlateBlock$Sensitivity;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Lnet/minecraft/world/level/block/state/properties/BlockSetType;)V"
            ),
            index = 2
    )
    private static BlockSetType ebFix$useStoneSetType(BlockSetType original) {
        return BlockSetType.STONE;
    }
}
