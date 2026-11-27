package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.entity.FrisboomProjectileEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复 MCR-18② & MCR-33：FrisboomProjectileEntity 0 伤反弹不销毁导致单发连环爆炸、爆炸源为 null 丢击杀归属及无视 mobGriefing
@Mixin(FrisboomProjectileEntity.class)
public abstract class FrisboomProjectileMixin extends AbstractArrow {
    @Unique
    private boolean ebFix$detonated = false;

    protected FrisboomProjectileMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void ebFix$detonateOnceOnEntity(EntityHitResult hitResult, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (this.ebFix$detonated) {
            return;
        }
        this.ebFix$detonated = true;
        if (!this.level().isClientSide()) {
            Vec3 pos = hitResult.getLocation();
            ebFix$explodeSafely(pos.x, pos.y, pos.z);
            this.discard();
        }
    }

    @Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
    private void ebFix$detonateOnceOnBlock(BlockHitResult hitResult, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES)) {
            return;
        }
        ci.cancel();
        if (this.ebFix$detonated) {
            return;
        }
        this.ebFix$detonated = true;
        if (!this.level().isClientSide()) {
            Vec3 pos = hitResult.getLocation();
            ebFix$explodeSafely(pos.x, pos.y, pos.z);
            this.discard();
        }
    }

    @Unique
    private void ebFix$explodeSafely(double x, double y, double z) {
        // 传入 this 作为爆炸源，原版 Explosion#getIndirectSourceEntity 会自动回溯至 getOwner() 保留玩家击杀归属与经验掉落
        boolean allowBlockDamage = this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                || this.getOwner() instanceof net.minecraft.world.entity.player.Player;
        Level.ExplosionInteraction interaction = allowBlockDamage ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;
        this.level().explode(this, x, y, z, 2.0F, interaction);
    }
}
