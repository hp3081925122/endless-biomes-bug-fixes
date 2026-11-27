package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.BattleFrisbeeProjectileEntity;
import net.mcreator.endlessbiomes.procedures.BattleFrisbeeHitsBlockProcedure;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 BattleFrisbeeProjectileEntity 撞击方块时把实心块内部整数坐标传给掉落过程致卡墙，并防多次触发掉落刷盘
@Mixin(BattleFrisbeeProjectileEntity.class)
public abstract class BattleFrisbeeProjectileMixin extends AbstractArrow {
    @Unique
    private boolean ebFix$returned = false;

    protected BattleFrisbeeProjectileMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
    private void ebFix$safeOnHitBlock(BlockHitResult blockHitResult, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        super.onHitBlock(blockHitResult);
        if (this.level().isClientSide() || this.ebFix$returned || this.isRemoved() || this.getPersistentData().getBoolean("ebFixReturned")) {
            return;
        }
        this.ebFix$returned = true;
        this.getPersistentData().putBoolean("ebFixReturned", true);
        Vec3 hitLoc = blockHitResult.getLocation();
        double dropX = hitLoc.x + blockHitResult.getDirection().getStepX() * 0.25;
        double dropY = hitLoc.y + blockHitResult.getDirection().getStepY() * 0.25;
        double dropZ = hitLoc.z + blockHitResult.getDirection().getStepZ() * 0.25;
        BattleFrisbeeHitsBlockProcedure.execute(this.level(), dropX, dropY, dropZ, this.getOwner());
        this.discard();
    }
}
