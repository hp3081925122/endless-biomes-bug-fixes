package com.hp.endlessbiomesbugfix.test;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixMod;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import com.hp.endlessbiomesbugfix.helper.TooltipLocalizationHandler;
import net.mcreator.endlessbiomes.entity.BattleFrisbeeProjectileEntity;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.init.EndlessbiomesModEntities;
import net.mcreator.endlessbiomes.init.EndlessbiomesModItems;
import net.mcreator.endlessbiomes.init.EndlessbiomesModMobEffects;
import net.mcreator.endlessbiomes.procedures.ClearHexesProcedure;
import net.mcreator.endlessbiomes.procedures.GetFragmentRangeProcedure;
import net.mcreator.endlessbiomes.procedures.GetRandomRadonLampProcedure;
import net.mcreator.endlessbiomes.procedures.GetVoidRiseChanceProcedure;
import net.mcreator.endlessbiomes.procedures.PenumbralSpringPadCompressedEntityWalksOnTheBlockProcedure;
import net.mcreator.endlessbiomes.procedures.PerplexionOnEffectActiveTickProcedure;
import net.mcreator.endlessbiomes.procedures.SetEndlessBiomeSeedProcedure;
import net.mcreator.endlessbiomes.procedures.ValidVinesPositionProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// 服务端自动化 GameTest 验收套件：全面校验 Mixin 审计、地图色、方块标签/属性、实体/弹射物、诅咒/困惑、战利品表/配方与过程逻辑
@GameTestHolder(EndlessBiomesBugFixMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EndlessBiomesBugFixGameTests {
    private static final String TEMPLATE = "empty";

    private EndlessBiomesBugFixGameTests() {
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void auditAllMixins(GameTestHelper helper) {
        MixinEnvironment.getCurrentEnvironment().audit();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void verifyAllBlockMapColors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        List<String> noneBlocks = new ArrayList<>();
        int checked = 0;

        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
            if (id == null || !"endlessbiomes".equals(id.getNamespace())) {
                continue;
            }
            checked++;
            MapColor color = block.defaultBlockState().getMapColor(level, pos);
            if (color == MapColor.NONE) {
                noneBlocks.add(id.toString());
            }
        }

        if (checked < 99) {
            helper.fail("Expected at least 99 endlessbiomes blocks, found " + checked);
        }
        if (!noneBlocks.isEmpty()) {
            helper.fail("Blocks still returning MapColor.NONE: " + noneBlocks);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void verifyBlockPropertiesAndTags(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));

        // 1. Vwooper 挖掘标签与正确工具门槛
        BlockState vwooper = EndlessbiomesModBlocks.VWOOPER.get().defaultBlockState();
        if (!vwooper.is(BlockTags.MINEABLE_WITH_PICKAXE) || !vwooper.requiresCorrectToolForDrops()) {
            helper.fail("Vwooper missing pickaxe tag or requiresCorrectToolForDrops");
        }

        // 2. 木质双半砖必须像原版 OAK_SLAB 双半砖一样完全遮光（getLightBlock == 15），不再返回硬编码 0
        Block[] doubleSlabs = {
                EndlessbiomesModBlocks.PENUMBRA_SLAB.get(),
                EndlessbiomesModBlocks.TWISTED_SLAB.get()
        };
        for (Block b : doubleSlabs) {
            BlockState doubleState = b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
            if (doubleState.getLightBlock(level, pos) < 15) {
                helper.fail("Wooden double slab still leaking light: " + ForgeRegistries.BLOCKS.getKey(b) + " = " + doubleState.getLightBlock(level, pos));
            }
        }

        // 3. 按钮与压力板无实心碰撞
        Block[] noCollisionBlocks = {
                EndlessbiomesModBlocks.PENUMBRAL_BUTTON.get(),
                EndlessbiomesModBlocks.PENUMBRAL_PRESSURE_PLATE.get(),
                EndlessbiomesModBlocks.POLISHED_ARKAN_BUTTON.get(),
                EndlessbiomesModBlocks.POLISHED_ARKAN_PRESSURE_PLATE.get(),
                EndlessbiomesModBlocks.TWISTED_BUTTON.get(),
                EndlessbiomesModBlocks.TWISTED_PRESSURE_PLATE.get()
        };
        for (Block b : noCollisionBlocks) {
            if (!b.defaultBlockState().getCollisionShape(level, pos).isEmpty()) {
                helper.fail("Button/plate still has solid collision: " + ForgeRegistries.BLOCKS.getKey(b));
            }
        }

        // 4. 门类动态寻路类型
        BlockState openDoor = EndlessbiomesModBlocks.PENUMBRA_DOOR.get().defaultBlockState().setValue(DoorBlock.OPEN, true);
        BlockState closedDoor = EndlessbiomesModBlocks.PENUMBRA_DOOR.get().defaultBlockState().setValue(DoorBlock.OPEN, false);
        if (openDoor.getBlockPathType(level, pos, null) != BlockPathTypes.DOOR_OPEN) {
            helper.fail("Open PenumbraDoor did not return DOOR_OPEN");
        }
        if (closedDoor.getBlockPathType(level, pos, null) != BlockPathTypes.DOOR_WOOD_CLOSED) {
            helper.fail("Closed PenumbraDoor did not return DOOR_WOOD_CLOSED");
        }

        // 5. 关键补齐方块与物品标签（End Altar 对齐黑曜石仅 dragon_immune；不可破坏 Ruinous Altar 加入 wither_immune）
        if (!EndlessbiomesModBlocks.PENUMBRA_STEM.get().defaultBlockState().is(BlockTags.LOGS)
                || !EndlessbiomesModBlocks.TWISTED_STEM.get().defaultBlockState().is(BlockTags.LOGS)
                || !EndlessbiomesModBlocks.STRIPPED_PENUMBRA_STEM.get().defaultBlockState().is(BlockTags.LOGS)
                || !EndlessbiomesModBlocks.STRIPPED_TWISTED_STEM.get().defaultBlockState().is(BlockTags.LOGS)
                || !EndlessbiomesModBlocks.PENUMBRAL_VINES.get().defaultBlockState().is(BlockTags.CLIMBABLE)
                || !EndlessbiomesModBlocks.END_ALTAR.get().defaultBlockState().is(BlockTags.DRAGON_IMMUNE)
                || !EndlessbiomesModBlocks.RUINOUS_ALTAR.get().defaultBlockState().is(BlockTags.WITHER_IMMUNE)) {
            helper.fail("Missing expected block tags");
        }
        if (!new ItemStack(EndlessbiomesModBlocks.PENUMBRA_PLANKS.get()).is(ItemTags.PLANKS)
                || !new ItemStack(EndlessbiomesModBlocks.TWISTED_PLANKS.get()).is(ItemTags.PLANKS)) {
            helper.fail("Missing expected item planks tags");
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void verifyEntityTypesAndProjectileFixes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        if (EndlessbiomesModEntities.FALLING_FRISBEE.get().getCategory() != MobCategory.MISC) {
            helper.fail("FALLING_FRISBEE should be MobCategory.MISC");
        }
        if (EndlessbiomesModEntities.BLOCK_TICKER.get().getCategory() != MobCategory.MISC) {
            helper.fail("BLOCK_TICKER should be MobCategory.MISC");
        }
        if (EndlessbiomesModEntities.PERISHED_SHIFTLING.get().getCategory() != MobCategory.MONSTER) {
            helper.fail("PERISHED_SHIFTLING should be MobCategory.MONSTER");
        }
        if (EndlessbiomesModEntities.ANKLOR.get().getCategory() != MobCategory.CREATURE) {
            helper.fail("ANKLOR should be MobCategory.CREATURE");
        }

        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
            if (id != null && "endlessbiomes".equals(id.getNamespace())) {
                if (type.clientTrackingRange() > 10) {
                    helper.fail("Entity tracking range too large (>10 chunks): " + id + " = " + type.clientTrackingRange());
                }
            }
        }

        // 战斗飞盘 getPickupItem 返回独立副本（不直接调仅客户端的 getItem）且非零挖掘速度
        BattleFrisbeeProjectileEntity proj = new BattleFrisbeeProjectileEntity(EndlessbiomesModEntities.BATTLE_FRISBEE_PROJECTILE.get(), level);
        try {
            Method getPickup = ObfuscationReflectionHelper.findMethod(AbstractArrow.class, "m_7941_");
            ItemStack copy1 = (ItemStack) getPickup.invoke(proj);
            ItemStack copy2 = (ItemStack) getPickup.invoke(proj);
            if (copy1 == copy2 || copy1.isEmpty()) {
                helper.fail("BattleFrisbeeProjectileEntity#getPickupItem returned shared singleton or empty ItemStack");
            }
        } catch (Throwable t) {
            helper.fail("Failed invoking getPickupItem: " + t.getMessage());
        }
        proj.discard();

        float speed = EndlessbiomesModItems.BATTLE_FRISBEE.get().getDestroySpeed(
                new ItemStack(EndlessbiomesModItems.BATTLE_FRISBEE.get()), Blocks.STONE.defaultBlockState()
        );
        if (speed <= 0.0F) {
            helper.fail("BattleFrisbeeItem destroy speed still <= 0: " + speed);
        }

        // Anklor Flesh 饱和度修正（0.8F 而非 8.0F）
        FoodProperties food = EndlessbiomesModItems.ANKLOR_FLESH.get().getFoodProperties();
        if (food == null || Math.abs(food.getSaturationModifier() - 0.8F) > 0.01F) {
            helper.fail("Anklor Flesh saturation modifier expected 0.8F, got " + (food == null ? "null" : food.getSaturationModifier()));
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void verifyHexMilkClearAndPerplexionSafety(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));

        // 1. 非玩家实体中困惑诅咒不越界崩溃
        zombie.getPersistentData().putDouble("perplexionTicks", 0.0);
        PerplexionOnEffectActiveTickProcedure.execute(zombie);

        // 2. 牛奶将 200 tick 诅咒减半至 ~100 并正常清除普通正面效果
        zombie.addEffect(new MobEffectInstance(EndlessbiomesModMobEffects.COWARDICE.get(), 200, 0));
        zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
        zombie.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
        MobEffectInstance halved = zombie.getEffect(EndlessbiomesModMobEffects.COWARDICE.get());
        if (halved == null || halved.getDuration() < 90 || halved.getDuration() > 105) {
            helper.fail("Expected milk to halve 200t Cowardice to ~100t, got " + (halved == null ? "removed" : halved.getDuration()));
        }
        if (zombie.hasEffect(MobEffects.MOVEMENT_SPEED)) {
            helper.fail("Expected milk to cure vanilla MOVEMENT_SPEED");
        }

        // 3. 1 tick 残留诅咒喝牛奶必须彻底清除（验证社区无限卡死 0s 根治）
        zombie.removeEffect(EndlessbiomesModMobEffects.COWARDICE.get());
        zombie.addEffect(new MobEffectInstance(EndlessbiomesModMobEffects.COWARDICE.get(), 1, 0));
        zombie.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
        if (zombie.hasEffect(EndlessbiomesModMobEffects.COWARDICE.get())) {
            helper.fail("1-tick Cowardice survived milk cure!");
        }

        // 4. ClearHexesProcedure 只清诅咒、保留正面 Buff
        zombie.addEffect(new MobEffectInstance(EndlessbiomesModMobEffects.COWARDICE.get(), 200, 0));
        zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
        ClearHexesProcedure.execute(zombie);
        if (zombie.hasEffect(EndlessbiomesModMobEffects.COWARDICE.get())) {
            helper.fail("ClearHexesProcedure failed to clear Cowardice");
        }
        if (!zombie.hasEffect(MobEffects.MOVEMENT_SPEED)) {
            helper.fail("ClearHexesProcedure wiped vanilla positive effect MOVEMENT_SPEED");
        }

        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void verifyDataWorldgenSpringAndTooltips(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 1. 配方修正：arkan_wall_recipe_1 输出应为 arkan_wall
        Optional<? extends Recipe<?>> wallRecipe = level.getRecipeManager().byKey(new ResourceLocation("endlessbiomes:arkan_wall_recipe_1"));
        if (wallRecipe.isEmpty() || !wallRecipe.get().getResultItem(level.registryAccess()).is(EndlessbiomesModBlocks.ARKAN_WALL.get().asItem())) {
            helper.fail("arkan_wall_recipe_1 did not output endlessbiomes:arkan_wall");
        }

        // 2. 战利品表覆写非空检查
        String[] tables = {
                "endlessbiomes:blocks/vwooper",
                "endlessbiomes:blocks/penumbral_vines_end",
                "endlessbiomes:blocks/penumbral_vines",
                "endlessbiomes:blocks/penumbra_fence_gate",
                "endlessbiomes:blocks/twisted_fence_gate",
                "endlessbiomes:entities/anklor",
                "endlessbiomes:entities/radon_sentinel"
        };
        for (String t : tables) {
            LootTable table = level.getServer().getLootData().getLootTable(new ResourceLocation(t));
            if (table == LootTable.EMPTY) {
                helper.fail("Loot table is empty: " + t);
            }
        }

        // 3. GetFragmentRangeProcedure 必须严格在 (-4, 4) 之外
        for (int i = 0; i < 100; i++) {
            double v = GetFragmentRangeProcedure.execute();
            if (Math.abs(v) < 4.0) {
                helper.fail("GetFragmentRangeProcedure returned value inside (-4, 4): " + v);
            }
        }

        // 4. GetRandomRadonLampProcedure 必须能生成白色氡灯
        boolean sawWhite = false;
        for (int i = 0; i < 2000; i++) {
            if (GetRandomRadonLampProcedure.execute().is(EndlessbiomesModBlocks.WHITE_RADON_LAMP.get())) {
                sawWhite = true;
                break;
            }
        }
        if (!sawWhite) {
            helper.fail("GetRandomRadonLampProcedure never returned WHITE_RADON_LAMP in 2000 trials");
        }

        // 5. 世界种子与虚空涌动概率安全
        EndlessBiomesBugFixHelper.ensureWorldSeedInitialized(level);
        if (SetEndlessBiomeSeedProcedure.generator == null) {
            helper.fail("SetEndlessBiomeSeedProcedure.generator remained null");
        }
        double chance = GetVoidRiseChanceProcedure.execute(level);
        if (Double.isNaN(chance) || chance < 0.0 || chance > 1.0) {
            helper.fail("GetVoidRiseChanceProcedure returned invalid chance: " + chance);
        }

        // 6. 12 格悬空藤蔓（上方无树叶）必须判定无效
        BlockPos baseVine = helper.absolutePos(new BlockPos(3, 2, 3));
        for (int dy = 0; dy < 12; dy++) {
            level.setBlock(baseVine.above(dy), EndlessbiomesModBlocks.PENUMBRAL_VINES.get().defaultBlockState(), 2);
        }
        level.setBlock(baseVine.above(12), Blocks.AIR.defaultBlockState(), 2);
        if (ValidVinesPositionProcedure.execute(level, baseVine.getX(), baseVine.getY(), baseVine.getZ())) {
            helper.fail("12-block floating vine without leaves anchor was still considered valid");
        }

        // 7. 半影弹簧垫高空高速坠落必须向上弹起（vy > 0）而非向下猛砸
        BlockPos padPos = helper.absolutePos(new BlockPos(5, 3, 5));
        level.setBlock(padPos.below(), EndlessbiomesModBlocks.PENUMBRAL_MOSS.get().defaultBlockState(), 2);
        level.setBlock(padPos, EndlessbiomesModBlocks.PENUMBRAL_SPRING_PAD_COMPRESSED.get().defaultBlockState(), 2);
        Zombie jumper = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 4, 5));
        jumper.setDeltaMovement(new Vec3(0.0, -2.0, 0.0));
        PenumbralSpringPadCompressedEntityWalksOnTheBlockProcedure.execute(level, padPos.getX(), padPos.getY(), padPos.getZ(), jumper);
        if (jumper.getDeltaMovement().y <= 0.5) {
            helper.fail("Spring pad failed to bounce falling entity upwards, vy=" + jumper.getDeltaMovement().y);
        }
        jumper.discard();

        // 8. Tooltip 本地化事件替换硬编码英文
        List<Component> tip = new ArrayList<>();
        tip.add(Component.literal("Absorbs radiation"));
        ItemTooltipEvent tooltipEvent = new ItemTooltipEvent(
                new ItemStack(EndlessbiomesModBlocks.RESISTIVE_ARKAN.get()), null, tip, TooltipFlag.Default.NORMAL
        );
        TooltipLocalizationHandler.onItemTooltip(tooltipEvent);
        if (!(tip.get(0).getContents() instanceof TranslatableContents tc)
                || !"tooltip.endlessbiomes.absorbs_radiation".equals(tc.getKey())) {
            helper.fail("TooltipLocalizationHandler did not replace hardcoded literal tooltip");
        }

        helper.succeed();
    }
}
