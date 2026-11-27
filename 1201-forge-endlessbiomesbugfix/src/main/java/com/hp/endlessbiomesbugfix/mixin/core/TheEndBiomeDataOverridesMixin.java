package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixMod;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.mcreator.endlessbiomes.endbiomes.SamplerHooks;
import net.mcreator.endlessbiomes.endbiomes.TheEndBiomeData;
import net.mcreator.endlessbiomes.endbiomes.WeightedPicker;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// 修复 B1-01：消除 End Biomes 插件的并发 CME、跨档重复累加外部权重、assert/orElseThrow 日志洪水与缺失群系崩服
@Mixin(value = TheEndBiomeData.Overrides.class, remap = false)
public abstract class TheEndBiomeDataOverridesMixin {
    @Shadow
    HolderGetter<Biome> biomeRegistryInstance;
    @Shadow
    @Final
    public Holder<Biome> endMidlands;
    @Shadow
    @Final
    public Holder<Biome> endBarrens;
    @Shadow
    @Final
    public Holder<Biome> endHighlands;
    @Shadow
    @Nullable
    public Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> endBiomesMap;
    @Shadow
    @Nullable
    public Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> endMidlandsMap;
    @Shadow
    @Nullable
    public Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> endBarrensMap;

    @Unique
    private final Object ebFix$lock = new Object();
    @Unique
    private volatile boolean ebFix$initialized = false;
    @Unique
    private final Set<String> ebFix$mergedKeys = new HashSet<>();
    @Unique
    private final List<List<Object>> ebFix$extraEnd = new ArrayList<>();
    @Unique
    private final List<List<Object>> ebFix$extraMidlands = new ArrayList<>();
    @Unique
    private final List<List<Object>> ebFix$extraBarrens = new ArrayList<>();

    // 拦截外部模组群系追加：绝不修改全局静态 END_BIOMES_MAP，仅做实例级幂等记录，彻底避免跨档权重倍增与并发写冲突
    @Inject(method = "addExternalModBiomes", at = @At("HEAD"), cancellable = true)
    private void ebFix$safeAddExternalModBiomes(List<List<Object>> biomes, String type, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (biomes == null || type == null) {
            return;
        }
        synchronized (this.ebFix$lock) {
            if (this.ebFix$initialized) {
                return;
            }
            for (List<Object> entry : biomes) {
                if (entry == null || entry.size() < 3) {
                    continue;
                }
                String dedupKey = type + "|" + entry.get(0) + "|" + entry.get(1) + "|" + entry.get(2);
                if (!this.ebFix$mergedKeys.add(dedupKey)) {
                    continue;
                }
                switch (type) {
                    case "end" -> this.ebFix$extraEnd.add(entry);
                    case "midlands" -> this.ebFix$extraMidlands.add(entry);
                    case "barrens" -> this.ebFix$extraBarrens.add(entry);
                    default -> {
                    }
                }
            }
        }
    }

    // 线程安全初始化实例级群系映射，并将本实例记录的外部模组群系合并到局部副本中，同时对被数据包移除的群系做容错跳过
    @Inject(method = "initBiomes", at = @At("HEAD"), cancellable = true)
    private void ebFix$safeInitBiomes(CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (this.ebFix$initialized) {
            return;
        }
        synchronized (this.ebFix$lock) {
            if (this.ebFix$initialized) {
                return;
            }
            try {
                Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> localEnd = ebFix$cloneStaticMap("END_BIOMES_MAP", this.ebFix$extraEnd);
                Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> localMid = ebFix$cloneStaticMap("END_MIDLANDS_MAP", this.ebFix$extraMidlands);
                Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> localBar = ebFix$cloneStaticMap("END_BARRENS_MAP", this.ebFix$extraBarrens);

                this.endBiomesMap = ebFix$resolveSafely(this.biomeRegistryInstance, localEnd, Biomes.THE_END);
                this.endMidlandsMap = ebFix$resolveSafely(this.biomeRegistryInstance, localMid, Biomes.END_MIDLANDS);
                this.endBarrensMap = ebFix$resolveSafely(this.biomeRegistryInstance, localBar, Biomes.END_BARRENS);
                this.ebFix$initialized = true;
            } catch (Throwable t) {
                EndlessBiomesBugFixMod.LOGGER.error("Failed to safely initialize Endless Biomes end biome overrides", t);
                this.ebFix$initialized = true;
            }
        }
    }

    // 替换 Overrides.pick：彻底移除脆弱的 assert 与 unwrapKey().orElseThrow()，遇到非原版/第三方群系直接原样放行不刷日志
    @Inject(method = "pick(IIILnet/minecraft/world/level/biome/Climate$Sampler;Lnet/minecraft/core/Holder;)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
    private void ebFix$safePick(int x, int y, int z, Climate.Sampler noise, Holder<Biome> vanillaBiome, CallbackInfoReturnable<Holder<Biome>> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        cir.cancel();
        if (vanillaBiome == null) {
            cir.setReturnValue(null);
            return;
        }
        if (!this.ebFix$initialized) {
            ((TheEndBiomeData.Overrides) (Object) this).initBiomes();
        }
        boolean isMidlands = this.endMidlands != null && vanillaBiome.is(this.endMidlands::is);
        boolean isBarrens = !isMidlands && this.endBarrens != null && vanillaBiome.is(this.endBarrens::is);
        if (isMidlands || isBarrens) {
            Holder<Biome> highlandsReplacement = ebFix$pickFromMap(this.endHighlands, this.endHighlands, this.endBiomesMap, x, z, noise);
            Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> subMap = isMidlands ? this.endMidlandsMap : this.endBarrensMap;
            cir.setReturnValue(ebFix$pickFromMap(highlandsReplacement, vanillaBiome, subMap, x, z, noise));
            return;
        }
        // 非原版高地/小岛/主岛或无 Key 的 Direct Holder 直接原样透传（彻底兼容 Nullscape/BetterEnd/UnusualEnd）
        if (vanillaBiome.unwrapKey().isEmpty()) {
            cir.setReturnValue(vanillaBiome);
            return;
        }
        cir.setReturnValue(ebFix$pickFromMap(vanillaBiome, vanillaBiome, this.endBiomesMap, x, z, noise));
    }

    @Unique
    private static final Method EBFIX$GET_ENTRY_COUNT;

    static {
        Method m = null;
        try {
            m = WeightedPicker.class.getDeclaredMethod("getEntryCount");
            m.setAccessible(true);
        } catch (Throwable ignored) {
        }
        EBFIX$GET_ENTRY_COUNT = m;
    }

    @Unique
    private Holder<Biome> ebFix$pickFromMap(
            Holder<Biome> key,
            Holder<Biome> defaultValue,
            @Nullable Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> pickers,
            int x,
            int z,
            Climate.Sampler noise
    ) {
        if (pickers == null || key == null) {
            return defaultValue;
        }
        WeightedPicker<Holder<Biome>> picker = pickers.get(key);
        if (picker == null) {
            return defaultValue;
        }
        try {
            int count = EBFIX$GET_ENTRY_COUNT != null ? (int) EBFIX$GET_ENTRY_COUNT.invoke(picker) : 2;
            if (count == 0 || (count == 1 && this.endHighlands != null && key.is(this.endHighlands::is))) {
                return defaultValue;
            }
            if (!((Object) noise instanceof SamplerHooks hooks)) {
                return defaultValue;
            }
            ImprovedNoise sampler = hooks.getEndBiomesSampler();
            if (sampler == null) {
                return defaultValue;
            }
            return picker.pickFromNoise(sampler, (double) x / 64.0, 0.0, (double) z / 64.0);
        } catch (Throwable t) {
            return defaultValue;
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> ebFix$cloneStaticMap(String fieldName, List<List<Object>> extras) throws Exception {
        Field mapField = TheEndBiomeData.class.getDeclaredField(fieldName);
        mapField.setAccessible(true);
        Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> base =
                (Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>>) mapField.get(null);

        Constructor<WeightedPicker> ctor = WeightedPicker.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        Method addMethod = WeightedPicker.class.getDeclaredMethod("add", Object.class, double.class);
        addMethod.setAccessible(true);
        Field entriesField = WeightedPicker.class.getDeclaredField("entries");
        entriesField.setAccessible(true);

        Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> copy = new IdentityHashMap<>();
        synchronized (TheEndBiomeData.class) {
            for (Map.Entry<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> entry : base.entrySet()) {
                WeightedPicker<ResourceKey<Biome>> cloned = ctor.newInstance();
                List<?> entries = (List<?>) entriesField.get(entry.getValue());
                for (Object item : entries) {
                    Method entryGetter = item.getClass().getDeclaredMethod("entry");
                    Method weightGetter = item.getClass().getDeclaredMethod("weight");
                    entryGetter.setAccessible(true);
                    weightGetter.setAccessible(true);
                    addMethod.invoke(cloned, entryGetter.invoke(item), (Double) weightGetter.invoke(item));
                }
                copy.put(entry.getKey(), cloned);
            }
        }
        for (List<Object> extra : extras) {
            ResourceKey<Biome> target = (ResourceKey<Biome>) extra.get(0);
            ResourceKey<Biome> variant = (ResourceKey<Biome>) extra.get(1);
            double weight = (Double) extra.get(2);
            if (target != null && variant != null && weight > 0.0) {
                WeightedPicker<ResourceKey<Biome>> picker = copy.get(target);
                if (picker == null) {
                    picker = ctor.newInstance();
                    copy.put(target, picker);
                }
                addMethod.invoke(picker, variant, weight);
            }
        }
        return copy;
    }

    @Unique
    @SuppressWarnings("unchecked")
    @Nullable
    private static Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> ebFix$resolveSafely(
            HolderGetter<Biome> registry,
            Map<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> overrides,
            ResourceKey<Biome> vanillaKey
    ) throws Exception {
        Class<?> stratClass = Class.forName("net.mcreator.endlessbiomes.endbiomes.TheEndBiomeData$RegistryKeyHashStrategy");
        Object strategy = stratClass.getField("INSTANCE").get(null);
        Map<Holder<Biome>, WeightedPicker<Holder<Biome>>> result = new Object2ObjectOpenCustomHashMap<>(
                overrides.size(),
                (it.unimi.dsi.fastutil.Hash.Strategy<Holder<Biome>>) strategy
        );

        Constructor<WeightedPicker> ctor = WeightedPicker.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        Method addMethod = WeightedPicker.class.getDeclaredMethod("add", Object.class, double.class);
        addMethod.setAccessible(true);
        Field entriesField = WeightedPicker.class.getDeclaredField("entries");
        entriesField.setAccessible(true);

        for (Map.Entry<ResourceKey<Biome>, WeightedPicker<ResourceKey<Biome>>> entry : overrides.entrySet()) {
            Optional<Holder.Reference<Biome>> targetHolder = registry.get(entry.getKey());
            if (targetHolder.isEmpty()) {
                continue;
            }
            List<?> rawEntries = (List<?>) entriesField.get(entry.getValue());
            WeightedPicker<Holder<Biome>> mapped = ctor.newInstance();
            int validCount = 0;
            for (Object item : rawEntries) {
                Method entryGetter = item.getClass().getDeclaredMethod("entry");
                Method weightGetter = item.getClass().getDeclaredMethod("weight");
                entryGetter.setAccessible(true);
                weightGetter.setAccessible(true);
                ResourceKey<Biome> variantKey = (ResourceKey<Biome>) entryGetter.invoke(item);
                Optional<Holder.Reference<Biome>> variantHolder = registry.get(variantKey);
                if (variantHolder.isPresent()) {
                    addMethod.invoke(mapped, variantHolder.get(), (Double) weightGetter.invoke(item));
                    validCount++;
                }
            }
            if (validCount != 0 && (validCount != 1 || entry.getKey() != vanillaKey)) {
                result.put(targetHolder.get(), mapped);
            }
        }
        return result.isEmpty() ? null : result;
    }
}
