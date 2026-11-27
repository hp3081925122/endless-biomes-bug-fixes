package com.hp.endlessbiomesbugfix.mixin.block;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.block.PenumbralButtonBlock;
import net.mcreator.endlessbiomes.block.PenumbralPressurePlateBlock;
import net.mcreator.endlessbiomes.block.PolishedArkanButtonBlock;
import net.mcreator.endlessbiomes.block.PolishedArkanPressurePlateBlock;
import net.mcreator.endlessbiomes.block.TwistedButtonBlock;
import net.mcreator.endlessbiomes.block.TwistedPressurePlateBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// 修复 MCR-09：全部 3 个按钮与 3 个压力板构造器缺失 .noCollission() 导致挡路/绊脚，同时为石质按钮/压力板补全 .noOcclusion() 与活塞破坏属性
@Mixin({
        PenumbralButtonBlock.class,
        TwistedButtonBlock.class,
        PolishedArkanButtonBlock.class,
        PenumbralPressurePlateBlock.class,
        TwistedPressurePlateBlock.class,
        PolishedArkanPressurePlateBlock.class
})
public abstract class NoCollisionButtonsPlatesMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/ButtonBlock;<init>(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Lnet/minecraft/world/level/block/state/properties/BlockSetType;IZ)V"), index = 0, require = 0)
    private static BlockBehaviour.Properties ebFix$buttonNoCollision(BlockBehaviour.Properties props) {
        return props.noCollission().noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/PressurePlateBlock;<init>(Lnet/minecraft/world/level/block/PressurePlateBlock$Sensitivity;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Lnet/minecraft/world/level/block/state/properties/BlockSetType;)V"), index = 1, require = 0)
    private static BlockBehaviour.Properties ebFix$plateNoCollision(BlockBehaviour.Properties props) {
        return props.noCollission().noOcclusion().pushReaction(PushReaction.DESTROY);
    }
}
