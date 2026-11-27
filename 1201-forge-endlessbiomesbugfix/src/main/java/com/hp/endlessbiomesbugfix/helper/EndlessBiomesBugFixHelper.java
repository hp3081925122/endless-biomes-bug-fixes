package com.hp.endlessbiomesbugfix.helper;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixMod;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.SetEndlessBiomeSeedProcedure;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

// 公共核心修复工具类：集中管理安全判定、地图色表、区块段快查、跨维落点、诅咒与停服回调
public final class EndlessBiomesBugFixHelper {
    // 缓存常用标签，避免热点路径反复创建 TagKey
    public static final TagKey<Block> TAG_ABSORBERS = BlockTags.create(new ResourceLocation("minecraft", "absorbers"));
    public static final TagKey<Block> TAG_TWISTED_CORALS = BlockTags.create(new ResourceLocation("minecraft", "twistedcorals"));
    public static final TagKey<Block> TAG_SLURPABLE = BlockTags.create(new ResourceLocation("minecraft", "slurpable"));
    public static final TagKey<Block> TAG_CRACKED = BlockTags.create(new ResourceLocation("minecraft", "cracked"));
    public static final TagKey<Block> TAG_RADON_LAMP = BlockTags.create(new ResourceLocation("minecraft", "radon_lamp"));

    // 供 Mixin 注册的停服清理与登出清理回调
    private static final List<Runnable> SERVER_STOP_HOOKS = new ArrayList<>();
    private static final List<Runnable> CLIENT_LOGOUT_HOOKS = new ArrayList<>();

    // SharedPain 反伤重入锁，防止递归 StackOverflow
    public static final ThreadLocal<Boolean> SHARED_PAIN_REENTRANT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    // 89 个缺失 mapColor 方块的精确颜色映射表（按注册名 path 查表）
    private static final Map<String, MapColor> MISSING_MAP_COLORS = new HashMap<>();

    // 已记录的噪声器种子，避免重复重建与客户端覆写
    private static volatile long activeWorldSeed = Long.MIN_VALUE;
    private static volatile double safeNoiseSliceY = 0.0;
    private static final AtomicBoolean LOGGED_SEED_INIT = new AtomicBoolean(false);

    // 6 个旧版 HexMilkProcedure 持久化计时键
    private static final String[] HEX_MILK_NBT_KEYS = {
            "cowardTicks", "decayTicks", "perplexTicks", "dirtTicks", "truthTicks", "weightTicks"
    };

    static {
        // Arkan 系列（与 ArkanBlock 的 MapColor.DEEPSLATE 对齐）
        putColor(MapColor.DEEPSLATE,
                "altar_podium_spawn", "arkan_bricks", "arkan_brick_slab", "arkan_brick_stairs",
                "arkan_brick_wall", "arkan_ruin_spawn", "arkan_slab", "arkan_stairs", "arkan_wall",
                "chiseled_arkan_bricks", "cracked_arkan_bricks", "encrusted_arkan", "gilded_arkan",
                "polished_arkan", "polished_arkan_button", "polished_arkan_pressure_plate",
                "resistive_arkan", "vwooper");
        putColor(MapColor.TERRACOTTA_BLUE,
                "arkan_glass", "encased_radon", "penumbral_fungus", "penumbra_stem", "ruinous_altar");
        putColor(MapColor.SAND, "cracked_end_stone_bricks");
        putColor(MapColor.COLOR_BLACK,
                "end_altar", "penumbra_hyphae", "perished_twisted_canopy", "perished_twisted_coral",
                "resistive_obsidian", "shattered_obsidian", "black_radon_lamp");
        // 16 色氡灯（black 已在上文添加）
        MISSING_MAP_COLORS.put("blue_radon_lamp", MapColor.COLOR_BLUE);
        MISSING_MAP_COLORS.put("brown_radon_lamp", MapColor.COLOR_BROWN);
        MISSING_MAP_COLORS.put("cyan_radon_lamp", MapColor.COLOR_CYAN);
        MISSING_MAP_COLORS.put("gray_radon_lamp", MapColor.COLOR_GRAY);
        MISSING_MAP_COLORS.put("green_radon_lamp", MapColor.COLOR_GREEN);
        MISSING_MAP_COLORS.put("light_blue_radon_lamp", MapColor.COLOR_LIGHT_BLUE);
        MISSING_MAP_COLORS.put("light_gray_radon_lamp", MapColor.COLOR_LIGHT_GRAY);
        MISSING_MAP_COLORS.put("lime_radon_lamp", MapColor.COLOR_LIGHT_GREEN);
        MISSING_MAP_COLORS.put("magenta_radon_lamp", MapColor.COLOR_MAGENTA);
        MISSING_MAP_COLORS.put("orange_radon_lamp", MapColor.COLOR_ORANGE);
        MISSING_MAP_COLORS.put("pink_radon_lamp", MapColor.COLOR_PINK);
        MISSING_MAP_COLORS.put("purple_radon_lamp", MapColor.COLOR_PURPLE);
        MISSING_MAP_COLORS.put("red_radon_lamp", MapColor.COLOR_RED);
        MISSING_MAP_COLORS.put("white_radon_lamp", MapColor.SNOW);
        MISSING_MAP_COLORS.put("yellow_radon_lamp", MapColor.COLOR_YELLOW);

        // 植物与末地菌类
        MISSING_MAP_COLORS.put("ender_ferns", MapColor.WARPED_NYLIUM);
        MISSING_MAP_COLORS.put("ender_fern_sprouts", MapColor.WARPED_STEM);
        putColor(MapColor.TERRACOTTA_PURPLE,
                "ender_roots", "ender_root_spindles", "reaching_vines", "reaching_vines_end");
        putColor(MapColor.COLOR_BLUE,
                "penumbra_door", "penumbra_fence", "penumbra_fence_gate", "penumbral_bulb",
                "penumbral_button", "penumbral_leaves", "penumbral_pressure_plate",
                "penumbral_spring_pad_compressed", "penumbral_spring_pad_extended",
                "penumbral_vines", "penumbral_vines_end", "penumbra_slab", "penumbra_stairs",
                "penumbra_trapdoor", "stripped_penumbra_hyphae", "stripped_penumbra_stem");
        putColor(MapColor.COLOR_CYAN, "penumbral_roots", "penumbral_shoal_lamp", "reaching_marula");
        MISSING_MAP_COLORS.put("phantom_block", MapColor.TERRACOTTA_WHITE);
        MISSING_MAP_COLORS.put("radon", MapColor.COLOR_MAGENTA);
        MISSING_MAP_COLORS.put("riftite", MapColor.WARPED_WART_BLOCK);

        // 扭曲木质与珊瑚系（与 TwistedPlanksBlock 对齐）
        putColor(MapColor.TERRACOTTA_LIGHT_GREEN,
                "twisted_button", "twisted_door", "twisted_fence", "twisted_fence_gate",
                "twisted_pressure_plate", "twisted_slab", "twisted_stairs", "twisted_trapdoor");
        putColor(MapColor.TERRACOTTA_CYAN,
                "stripped_twisted_hyphae", "stripped_twisted_stem", "twisted_canopy",
                "twisted_coral", "twisted_roots", "twisted_stem");
        MISSING_MAP_COLORS.put("twisted_hyphae", MapColor.TERRACOTTA_GREEN);
    }

    private static void putColor(MapColor color, String... paths) {
        for (String p : paths) {
            MISSING_MAP_COLORS.put(p, color);
        }
    }

    private EndlessBiomesBugFixHelper() {
    }

    public static void registerServerStopHook(Runnable hook) {
        synchronized (SERVER_STOP_HOOKS) {
            SERVER_STOP_HOOKS.add(hook);
        }
    }

    public static void registerClientLogoutHook(Runnable hook) {
        synchronized (CLIENT_LOGOUT_HOOKS) {
            CLIENT_LOGOUT_HOOKS.add(hook);
        }
    }

    public static void onServerStopped() {
        activeWorldSeed = Long.MIN_VALUE;
        safeNoiseSliceY = 0.0;
        LOGGED_SEED_INIT.set(false);
        synchronized (SERVER_STOP_HOOKS) {
            for (Runnable hook : SERVER_STOP_HOOKS) {
                try {
                    hook.run();
                } catch (Throwable t) {
                    EndlessBiomesBugFixMod.LOGGER.error("Error running server stop cleanup hook", t);
                }
            }
        }
    }

    public static void onClientLoggedOut() {
        synchronized (CLIENT_LOGOUT_HOOKS) {
            for (Runnable hook : CLIENT_LOGOUT_HOOKS) {
                try {
                    hook.run();
                } catch (Throwable t) {
                    EndlessBiomesBugFixMod.LOGGER.error("Error running client logout cleanup hook", t);
                }
            }
        }
    }

    // 按方块注册名查补齐后的地图色
    @Nullable
    public static MapColor getFallbackMapColor(Block block) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        if (id == null || !"endlessbiomes".equals(id.getNamespace())) {
            return null;
        }
        return MISSING_MAP_COLORS.get(id.getPath());
    }

    public static int getMissingMapColorCount() {
        return MISSING_MAP_COLORS.size();
    }

    // 纯双端安全的“是否为生存/冒险模式（非创造且非旁观）”判定，彻底替代 MCR-03 checkGamemode
    public static boolean isSurvivalOrAdventure(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return false;
    }

    // 纯双端安全的“受效果/伤害影响实体”（非玩家生物均受影响，玩家则排除创造与旁观）
    public static boolean isVulnerableToEffects(@Nullable Entity entity) {
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return entity != null;
    }

    // 纯双端安全的创造模式判定
    public static boolean isCreativePlayer(@Nullable Entity entity) {
        return entity instanceof Player player && player.getAbilities().instabuild;
    }

    // 安全发放进度（防 MCR-31 进度被整合包裁剪后 NPE 崩服）
    public static void grantAdvancementSafely(@Nullable Entity entity, String advancementId) {
        if (!(entity instanceof ServerPlayer player) || player.server == null) {
            return;
        }
        Advancement adv = player.server.getAdvancements().getAdvancement(new ResourceLocation(advancementId));
        if (adv == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criteria : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criteria);
            }
        }
    }

    // 清理旧版 HexMilkProcedure 遗留在实体 NBT 中的卡死计时键
    public static void clearStaleHexMilkTags(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        for (String key : HEX_MILK_NBT_KEYS) {
            if (data.contains(key)) {
                data.remove(key);
            }
        }
    }

    // 判断是否为 Endless Biomes 的 6 种诅咒效果之一
    public static boolean isEndlessBiomesHex(MobEffect effect) {
        return effect == EndlessbiomesModMobEffects.COWARDICE.get()
                || effect == EndlessbiomesModMobEffects.DECAY.get()
                || effect == EndlessbiomesModMobEffects.PERPLEXION.get()
                || effect == EndlessbiomesModMobEffects.TOUGH_DIRT.get()
                || effect == EndlessbiomesModMobEffects.TRUTH.get()
                || effect == EndlessbiomesModMobEffects.WEIGHT.get();
    }

    // 精确清除全部 6 种诅咒效果（保留玩家所有正面 Buff）并清理旧 NBT 键
    public static int clearOnlyHexes(LivingEntity entity) {
        clearStaleHexMilkTags(entity);
        MobEffect[] hexes = {
                EndlessbiomesModMobEffects.COWARDICE.get(),
                EndlessbiomesModMobEffects.DECAY.get(),
                EndlessbiomesModMobEffects.PERPLEXION.get(),
                EndlessbiomesModMobEffects.TOUGH_DIRT.get(),
                EndlessbiomesModMobEffects.TRUTH.get(),
                EndlessbiomesModMobEffects.WEIGHT.get()
        };
        int removed = 0;
        for (MobEffect hex : hexes) {
            if (entity.hasEffect(hex) && entity.removeEffect(hex)) {
                removed++;
            }
        }
        return removed;
    }

    // 校验玩家背包是否持有指定物品（按 Item 类型而非整栈严格 NBT，修复 MCR-24）
    public static boolean hasItemInInventory(Player player, Item targetItem) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(targetItem)) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (!stack.isEmpty() && stack.is(targetItem)) {
                return true;
            }
        }
        return false;
    }

    // 从玩家背包扣除 1 个指定物品（优先主背包，其次副手）
    public static boolean consumeOneItem(Player player, Item targetItem) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(targetItem)) {
                stack.shrink(1);
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (!stack.isEmpty() && stack.is(targetItem)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    // 服务端统一更新世界噪声种子（防客户端覆盖与 64 位种子 SimplexNoise 截断死循环）
    public static void ensureWorldSeedInitialized(LevelAccessor world) {
        if (world == null || world.isClientSide()) {
            return;
        }
        if (!(world instanceof ServerLevel serverLevel)) {
            return;
        }
        long seed = serverLevel.getSeed();
        if (seed == activeWorldSeed && SetEndlessBiomeSeedProcedure.generator != null) {
            return;
        }
        synchronized (EndlessBiomesBugFixHelper.class) {
            if (seed == activeWorldSeed && SetEndlessBiomeSeedProcedure.generator != null) {
                return;
            }
            activeWorldSeed = seed;
            // 将 64 位种子映射到安全有界范围 [-4096, 4096]，彻底避免 SimplexNoise 内部 Mth.floor int 饱和恒返回 0.0
            long mixed = seed ^ (seed >>> 32);
            double boundedSlice = ((mixed & 0x1FFF) - 4096L) * 0.5;
            safeNoiseSliceY = boundedSlice;
            SetEndlessBiomeSeedProcedure.generator = new SimplexNoise(new LegacyRandomSource(seed));
            GetVoidRiseChanceProcedure.localSeedCopy = boundedSlice;
            if (LOGGED_SEED_INIT.compareAndSet(false, true)) {
                EndlessBiomesBugFixMod.LOGGER.debug("Initialized Endless Biomes noise seed safely (slice={})", boundedSlice);
            }
        }
    }

    public static double getSafeNoiseSliceY() {
        return safeNoiseSliceY;
    }

    // 基于 LevelChunkSection.maybeHas 的超高速方块查找（替代 587,520 格三层循环查找最近 End Altar）
    @Nullable
    public static BlockPos findNearestBlockFast(ServerLevel level, Block targetBlock, double cx, double cy, double cz, int horizontalRadius) {
        int minBlockX = Mth.floor(cx) - horizontalRadius;
        int maxBlockX = Mth.floor(cx) + horizontalRadius;
        int minBlockZ = Mth.floor(cz) - horizontalRadius;
        int maxBlockZ = Mth.floor(cz) + horizontalRadius;
        int minChunkX = minBlockX >> 4;
        int maxChunkX = maxBlockX >> 4;
        int minChunkZ = minBlockZ >> 4;
        int maxChunkZ = maxBlockZ >> 4;

        BlockPos bestPos = null;
        double bestDistSqr = Double.POSITIVE_INFINITY;
        int minSection = level.getMinSection();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                // 仅在目标区块周围必要范围内读取区块，避免无界强制生成
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                LevelChunkSection[] sections = chunk.getSections();
                for (int secIdx = 0; secIdx < sections.length; secIdx++) {
                    LevelChunkSection section = sections[secIdx];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(state -> state.is(targetBlock))) {
                        continue;
                    }
                    int baseY = (minSection + secIdx) << 4;
                    int baseX = chunkX << 4;
                    int baseZ = chunkZ << 4;
                    int lxStart = Math.max(0, minBlockX - baseX);
                    int lxEnd = Math.min(15, maxBlockX - baseX);
                    int lzStart = Math.max(0, minBlockZ - baseZ);
                    int lzEnd = Math.min(15, maxBlockZ - baseZ);
                    for (int ly = 0; ly < 16; ly++) {
                        int wy = baseY + ly;
                        for (int lx = lxStart; lx <= lxEnd; lx++) {
                            int wx = baseX + lx;
                            for (int lz = lzStart; lz <= lzEnd; lz++) {
                                int wz = baseZ + lz;
                                if (section.getBlockState(lx, ly, lz).is(targetBlock)) {
                                    double dx = (wx + 0.5) - cx;
                                    double dy = (wy + 0.5) - cy;
                                    double dz = (wz + 0.5) - cz;
                                    double distSqr = dx * dx + dy * dy + dz * dz;
                                    if (distSqr < bestDistSqr) {
                                        bestDistSqr = distSqr;
                                        bestPos = new BlockPos(wx, wy, wz);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return bestPos;
    }

    // 基于 LevelChunkSection.maybeHas 极速唤醒周围已加载区块内的 RADON 方块（替代 262,144 格同步扫描）
    public static int wakeNearbyRadonBlocks(ServerLevel level, double cx, double cy, double cz, int radius) {
        Block radonBlock = EndlessbiomesModBlocks.RADON.get();
        int minX = Mth.floor(cx) - radius;
        int maxX = Mth.floor(cx) + radius;
        int minY = Math.max(level.getMinBuildHeight(), Mth.floor(cy) - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(cy) + radius);
        int minZ = Mth.floor(cz) - radius;
        int maxZ = Mth.floor(cz) + radius;
        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;

        int woken = 0;
        int minSection = level.getMinSection();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                LevelChunkSection[] sections = chunk.getSections();
                for (int secIdx = 0; secIdx < sections.length; secIdx++) {
                    int baseY = (minSection + secIdx) << 4;
                    if (baseY + 15 < minY || baseY > maxY) {
                        continue;
                    }
                    LevelChunkSection section = sections[secIdx];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(state -> state.is(radonBlock))) {
                        continue;
                    }
                    int baseX = chunkX << 4;
                    int baseZ = chunkZ << 4;
                    int lxStart = Math.max(0, minX - baseX);
                    int lxEnd = Math.min(15, maxX - baseX);
                    int lyStart = Math.max(0, minY - baseY);
                    int lyEnd = Math.min(15, maxY - baseY);
                    int lzStart = Math.max(0, minZ - baseZ);
                    int lzEnd = Math.min(15, maxZ - baseZ);
                    for (int ly = lyStart; ly <= lyEnd; ly++) {
                        int wy = baseY + ly;
                        for (int lx = lxStart; lx <= lxEnd; lx++) {
                            int wx = baseX + lx;
                            for (int lz = lzStart; lz <= lzEnd; lz++) {
                                if (section.getBlockState(lx, ly, lz).is(radonBlock)) {
                                    mutable.set(wx, wy, baseZ + lz);
                                    level.scheduleTick(mutable.immutable(), radonBlock, 10);
                                    woken++;
                                }
                            }
                        }
                    }
                }
            }
        }
        return woken;
    }

    // 检查目标方块坐标是否适合实体安全站立（脚下实心非岩浆/仙人掌/火焰，上方 2 格无碰撞）
    public static boolean isSafeStandingSpot(Level level, BlockPos floorPos) {
        if (floorPos.getY() < level.getMinBuildHeight() || floorPos.getY() >= level.getMaxBuildHeight() - 2) {
            return false;
        }
        BlockState floor = level.getBlockState(floorPos);
        if (!floor.canOcclude() || !floor.getFluidState().isEmpty()) {
            return false;
        }
        if (floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS) || floor.is(Blocks.SWEET_BERRY_BUSH) || floor.is(Blocks.POWDER_SNOW)) {
            return false;
        }
        BlockPos feet = floorPos.above();
        BlockPos head = feet.above();
        BlockState feetState = level.getBlockState(feet);
        BlockState headState = level.getBlockState(head);
        return feetState.getFluidState().isEmpty()
                && headState.getFluidState().isEmpty()
                && feetState.getCollisionShape(level, feet).isEmpty()
                && headState.getCollisionShape(level, head).isEmpty();
    }

    // 在指定坐标周围按螺旋柱查找安全站立点；若在虚空上方找不到则在安全高度搭建 3x3 兜底黑曜石平台
    public static Vec3 findOrBuildSafeLanding(ServerLevel level, double targetX, double targetZ, int maxRadius, boolean allowPlatformFallback) {
        int originX = Mth.floor(targetX);
        int originZ = Mth.floor(targetZ);
        int minY = level.getMinBuildHeight();
        int maxY = level.getMaxBuildHeight() - 3;

        // 按步长 4 螺旋向外搜索，兼顾速度与覆盖率
        for (int r = 0; r <= maxRadius; r += 4) {
            for (int dx = -r; dx <= r; dx += (r == 0 ? 1 : 4)) {
                for (int dz = -r; dz <= r; dz += (r == 0 ? 1 : 4)) {
                    if (r > 0 && Math.abs(dx) != r && Math.abs(dz) != r) {
                        continue;
                    }
                    int bx = originX + dx;
                    int bz = originZ + dz;
                    if (!level.hasChunk(bx >> 4, bz >> 4) && r > 16) {
                        continue;
                    }
                    int topY = Math.min(maxY, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
                    for (int by = topY; by >= minY; by--) {
                        BlockPos floor = new BlockPos(bx, by, bz);
                        if (isSafeStandingSpot(level, floor)) {
                            return new Vec3(bx + 0.5, by + 1.0, bz + 0.5);
                        }
                    }
                }
            }
        }

        // 兜底：若目标区域全是虚空，建造 3x3 黑曜石平台并清理上方 3 格空间，绝不把玩家丢进虚空摔死
        int safeY = Math.max(minY + 16, Math.min(64, maxY - 4));
        if (allowPlatformFallback) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos base = new BlockPos(originX + dx, safeY - 1, originZ + dz);
                    level.setBlock(base, Blocks.OBSIDIAN.defaultBlockState(), 2);
                    for (int dy = 0; dy <= 2; dy++) {
                        BlockPos airPos = base.above(dy + 1);
                        if (!level.getBlockState(airPos).getCollisionShape(level, airPos).isEmpty()
                                || !level.getBlockState(airPos).getFluidState().isEmpty()) {
                            level.setBlock(airPos, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        return new Vec3(originX + 0.5, safeY, originZ + 0.5);
    }

    // 安全的跨维度切维（主世界 <-> 末地），彻底移除 MCR-46 WIN_GAME 发包并直接一步到达安全坐标
    public static boolean switchOverworldEndSafely(LevelAccessor world, Entity entity, boolean searchEndAltar) {
        if (world == null || world.isClientSide() || !(entity instanceof ServerPlayer player) || player.server == null) {
            return false;
        }
        ResourceKey<Level> currentDim = player.level().dimension();
        ResourceKey<Level> destDim;
        if (currentDim == Level.OVERWORLD) {
            destDim = Level.END;
        } else if (currentDim == Level.END) {
            destDim = Level.OVERWORLD;
        } else {
            return false;
        }
        ServerLevel destLevel = player.server.getLevel(destDim);
        if (destLevel == null) {
            return false;
        }

        // 先解绑骑乘关系避免切维异常
        player.stopRiding();
        player.ejectPassengers();

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        Vec3 landing = null;
        if (searchEndAltar) {
            BlockPos altarPos = findNearestBlockFast(destLevel, EndlessbiomesModBlocks.END_ALTAR.get(), x, y, z, 24);
            if (altarPos != null) {
                // 若祭坛上方 2 格被堵，清理出安全站立位置或回退安全点
                BlockPos feet = altarPos.above();
                BlockPos head = feet.above();
                if (destLevel.getBlockState(feet).getCollisionShape(destLevel, feet).isEmpty()
                        && destLevel.getBlockState(head).getCollisionShape(destLevel, head).isEmpty()) {
                    landing = new Vec3(altarPos.getX() + 0.5, altarPos.getY() + 1.0, altarPos.getZ() + 0.5);
                }
            }
        }
        if (landing == null) {
            landing = findOrBuildSafeLanding(destLevel, x, z, 48, true);
        }

        player.fallDistance = 0.0F;
        player.teleportTo(destLevel, landing.x, landing.y, landing.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;

        // 播放切维特效与音效（仅服务端统一发声）
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("endlessbiomes:changedimension"));
        if (sound != null) {
            destLevel.playSound(null, BlockPos.containing(landing), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        grantAdvancementSafely(player, "endlessbiomes:frick_the_portals");
        return true;
    }

    // 校验坐标位置是否可安全传送（避免把实体塞进实心墙窒息）
    public static boolean canOccupyWithoutSuffocation(Level level, Entity entity, double x, double y, double z) {
        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        if (by < level.getMinBuildHeight() || by >= level.getMaxBuildHeight() - 1) {
            return false;
        }
        BlockPos feet = new BlockPos(bx, by, bz);
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) {
            return false;
        }
        int heightBlocks = Math.max(1, Mth.ceil(entity.getBbHeight()));
        for (int dy = 1; dy < heightBlocks; dy++) {
            BlockPos p = feet.above(dy);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // 计算目标穿戴的 Anklor 抗辐射护甲件数
    public static int countAnklorArmorPieces(LivingEntity living) {
        int count = 0;
        for (ItemStack armor : living.getArmorSlots()) {
            if (!armor.isEmpty()) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(armor.getItem());
                if (key != null && "endlessbiomes".equals(key.getNamespace()) && key.getPath().startsWith("anklor_shell_armour_")) {
                    count++;
                }
            }
        }
        return count;
    }

    // 构建安全减半后的诅咒实例（供牛奶治愈保留 1.6.0 设定且根治 1 tick 永久卡死）
    @Nullable
    public static MobEffectInstance createHalvedHex(MobEffectInstance existing) {
        int dur = existing.getDuration();
        // 无限时长(-1)或不足 2 tick 直接允许清除，杜绝永久死循环
        if (dur <= 1) {
            return null;
        }
        int halved = dur / 2;
        if (halved <= 1) {
            return null;
        }
        return new MobEffectInstance(
                existing.getEffect(),
                halved,
                existing.getAmplifier(),
                existing.isAmbient(),
                existing.isVisible(),
                existing.showIcon()
        );
    }
}
