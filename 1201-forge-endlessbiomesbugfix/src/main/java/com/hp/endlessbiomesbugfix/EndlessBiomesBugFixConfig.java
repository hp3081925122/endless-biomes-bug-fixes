package com.hp.endlessbiomesbugfix;

import net.minecraftforge.common.ForgeConfigSpec;

// 通用与客户端配置开关：允许整合包按模块独立开关高影响修复项
public final class EndlessBiomesBugFixConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    public static final ForgeConfigSpec.BooleanValue FIX_CORE_AND_EVENTS;
    public static final ForgeConfigSpec.BooleanValue FIX_DEDICATED_SERVER_CRASHES;
    public static final ForgeConfigSpec.BooleanValue FIX_BLOCKS_AND_BE;
    public static final ForgeConfigSpec.BooleanValue FIX_ENTITIES_AND_PROJECTILES;
    public static final ForgeConfigSpec.BooleanValue FIX_COMBAT_DIM_AND_PERF;
    public static final ForgeConfigSpec.BooleanValue FIX_WORLDGEN;
    public static final ForgeConfigSpec.BooleanValue FIX_ANKLOR_FLESH_SATURATION;
    public static final ForgeConfigSpec.BooleanValue LOCALIZE_HARDCODED_TEXTS;
    public static final ForgeConfigSpec.IntValue VOID_GUST_CLIENT_PARTICLE_COUNT;
    public static final ForgeConfigSpec.IntValue PROJECTILE_MAX_LIFETIME_TICKS;

    public static final ForgeConfigSpec.BooleanValue FIX_CLIENT_RENDERING;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        common.comment("Endless Biomes Bug Fixes 通用配置").push("general");

        FIX_CORE_AND_EVENTS = common
                .comment("修复 workQueue、变量同步、End Biomes 插件并发与兼容、诅咒牛奶/卡死、命令与种子管理")
                .define("fixCoreAndEvents", true);
        FIX_DEDICATED_SERVER_CRASHES = common
                .comment("修复全部 9 处 MCR-03 物理专用服客户端类引用与 LoadedCoreItem 空玩家崩溃")
                .define("fixDedicatedServerCrashes", true);
        FIX_BLOCKS_AND_BE = common
                .comment("修复 89 个方块缺失地图色、工具硬编码/标签、透光与按钮/压力板无碰撞、计划刻风暴与破败祭坛 BE")
                .define("fixBlocksAndBlockEntities", true);
        FIX_ENTITIES_AND_PROJECTILES = common
                .comment("修复实体 MobCategory/追踪半径、BlockTicker 26万格扫描、哨兵击退、飞盘单例/刷物/连环爆炸与刷怪规则")
                .define("fixEntitiesAndProjectiles", true);
        FIX_COMBAT_DIM_AND_PERF = common
                .comment("修复末地祭坛/虚空瓶 WIN_GAME 切维、58万格祭坛扫描、虚空风暴服务端空跑、困惑复制吞物、辐射射线与附魔战斗逻辑")
                .define("fixCombatDimensionAndPerformance", true);
        FIX_WORLDGEN = common
                .comment("修复 StructureFeature 裁剪/判空、空转越界特征、祭坛基座/遗迹高度截断与 ArkanBungle NaN/越界")
                .define("fixWorldgen", true);
        FIX_ANKLOR_FLESH_SATURATION = common
                .comment("修复 Anklor Flesh 饱和度系数误填为 8.0F（产生 96 点饱和度）的问题，修正为 0.8F")
                .define("fixAnklorFleshSaturation", true);
        LOCALIZE_HARDCODED_TEXTS = common
                .comment("将 34 个方块/物品/BE 中共 47 处硬编码英文文本替换为可翻译键（需配合内置客户端覆写包）")
                .define("localizeHardcodedTexts", true);
        VOID_GUST_CLIENT_PARTICLE_COUNT = common
                .comment("虚空涌动期间客户端每 tick 虚空风粒子采样次数（原版为双端 320 次，默认降至仅客户端 64 次）")
                .defineInRange("voidGustClientParticleCount", 64, 0, 320);
        PROJECTILE_MAX_LIFETIME_TICKS = common
                .comment("飞盘类弹射物最大滞空存活刻数，超过后自动安全销毁（防虚空永久泄漏）")
                .defineInRange("projectileMaxLifetimeTicks", 400, 100, 2400);

        common.pop();
        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.comment("Endless Biomes Bug Fixes 客户端配置").push("client");

        FIX_CLIENT_RENDERING = client
                .comment("修复 HexTruthOverlay GL 状态泄漏、ModelSentinel 双拳卡死、飞盘旋转动画与渲染器每帧分配")
                .define("fixClientRendering", true);

        client.pop();
        CLIENT_SPEC = client.build();
    }

    // 配置尚未加载前安全回退默认值，防止 Bootstrap 早期阶段触发 IllegalStateException
    public static boolean isEnabled(ForgeConfigSpec.BooleanValue value) {
        return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean isClientEnabled(ForgeConfigSpec.BooleanValue value) {
        return CLIENT_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int getIntSafe(ForgeConfigSpec.IntValue value) {
        return COMMON_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private EndlessBiomesBugFixConfig() {
    }
}
