package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.BlockTickerEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

// 修复 BlockTickerEntity 继承 Monster 在和平模式下生成即被清除导致堡垒内 Radon 方块无法唤醒的问题
@Mixin(BlockTickerEntity.class)
public abstract class BlockTickerEntityMixin extends Monster {
    protected BlockTickerEntityMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return false;
        }
        return super.shouldDespawnInPeaceful();
    }
}
