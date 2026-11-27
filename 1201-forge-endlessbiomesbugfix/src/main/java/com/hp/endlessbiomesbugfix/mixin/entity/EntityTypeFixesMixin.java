package com.hp.endlessbiomesbugfix.mixin.entity;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

// 修复 MCR-14（兼顾 MCR-44 Forge 1.20.1 trackingRangeSupplier）：修正 4 个实体的 MobCategory 错配与 10 个实体 64/96 区块超大追踪半径
@Mixin(EntityType.class)
public abstract class EntityTypeFixesMixin {
    @Unique
    private static final Map<String, MobCategory> EBFIX$CATEGORY_OVERRIDES = new HashMap<>();
    @Unique
    private static final Map<String, Integer> EBFIX$TRACKING_OVERRIDES = new HashMap<>();

    static {
        // 分类修正：掉落飞盘与隐形唤醒器改 MISC（防和平模式删装备/失效）；敌对腐化潜影怪改 MONSTER；被动安克洛改 CREATURE
        EBFIX$CATEGORY_OVERRIDES.put("falling_frisbee", MobCategory.MISC);
        EBFIX$CATEGORY_OVERRIDES.put("block_ticker", MobCategory.MISC);
        EBFIX$CATEGORY_OVERRIDES.put("perished_shiftling", MobCategory.MONSTER);
        EBFIX$CATEGORY_OVERRIDES.put("anklor", MobCategory.CREATURE);

        // 追踪半径修正（单位为区块：原模组误按方块数填了 64/96 区块 = 1024~1536 格）
        EBFIX$TRACKING_OVERRIDES.put("shiftling", 8);
        EBFIX$TRACKING_OVERRIDES.put("perished_shiftling", 8);
        EBFIX$TRACKING_OVERRIDES.put("falling_frisbee", 4);
        EBFIX$TRACKING_OVERRIDES.put("anklor", 8);
        EBFIX$TRACKING_OVERRIDES.put("radon_sentinel", 10);
        EBFIX$TRACKING_OVERRIDES.put("riftite_sentinel", 10);
        EBFIX$TRACKING_OVERRIDES.put("resistive_sentinel", 10);
        EBFIX$TRACKING_OVERRIDES.put("frisboom_projectile", 4);
        EBFIX$TRACKING_OVERRIDES.put("penumbral_disk_projectile", 4);
        EBFIX$TRACKING_OVERRIDES.put("battle_frisbee_projectile", 4);
    }

    @Unique
    private boolean ebFix$resolvedKey = false;
    @Unique
    private MobCategory ebFix$cachedCategory = null;
    @Unique
    private int ebFix$cachedTrackingRange = -1;

    @Unique
    private void ebFix$ensureResolved() {
        if (this.ebFix$resolvedKey) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey((EntityType<?>) (Object) this);
        if (id == null) {
            return;
        }
        this.ebFix$resolvedKey = true;
        if ("endlessbiomes".equals(id.getNamespace())) {
            this.ebFix$cachedCategory = EBFIX$CATEGORY_OVERRIDES.get(id.getPath());
            Integer range = EBFIX$TRACKING_OVERRIDES.get(id.getPath());
            if (range != null) {
                this.ebFix$cachedTrackingRange = range;
            }
        }
    }

    @Inject(method = "getCategory", at = @At("HEAD"), cancellable = true)
    private void ebFix$overrideCategory(CallbackInfoReturnable<MobCategory> cir) {
        // 引导阶段（配置未加载）时模组实体尚未注册，直接返回避免提前触碰 ForgeRegistries 与未加载配置
        if (!EndlessBiomesBugFixConfig.COMMON_SPEC.isLoaded() || !EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES.get()) {
            return;
        }
        ebFix$ensureResolved();
        if (this.ebFix$cachedCategory != null) {
            cir.setReturnValue(this.ebFix$cachedCategory);
        }
    }

    @Inject(method = "clientTrackingRange", at = @At("HEAD"), cancellable = true)
    private void ebFix$overrideTrackingRange(CallbackInfoReturnable<Integer> cir) {
        if (!EndlessBiomesBugFixConfig.COMMON_SPEC.isLoaded() || !EndlessBiomesBugFixConfig.FIX_ENTITIES_AND_PROJECTILES.get()) {
            return;
        }
        ebFix$ensureResolved();
        if (this.ebFix$cachedTrackingRange > 0) {
            cir.setReturnValue(this.ebFix$cachedTrackingRange);
        }
    }
}
