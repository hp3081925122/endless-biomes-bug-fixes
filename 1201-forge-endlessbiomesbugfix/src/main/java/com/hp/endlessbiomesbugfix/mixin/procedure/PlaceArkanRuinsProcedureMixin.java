package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.procedures.GetRandomRadonLampProcedure;
import net.mcreator.endlessbiomes.procedures.GetRandomShrineBlockProcedure;
import net.mcreator.endlessbiomes.procedures.PlaceArkanRuinsProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

// 修复 Arkan 遗迹放置：兼容 WorldGenRegion、限制悬浮尖塔高度不超建筑上限、使用 get() 防空模板污染并统一标志位 2
@Mixin(value = PlaceArkanRuinsProcedure.class, remap = false)
public abstract class PlaceArkanRuinsProcedureMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safePlaceArkanRuins(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevelAccessor sla)) {
            return;
        }
        ServerLevel serverLevel = world instanceof ServerLevel sl ? sl : (world instanceof WorldGenLevel wgl ? wgl.getLevel() : null);
        if (serverLevel == null || serverLevel.getServer() == null) {
            return;
        }
        MinecraftServer server = serverLevel.getServer();

        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        world.setBlock(new BlockPos(bx, by, bz), Blocks.AIR.defaultBlockState(), 2);

        BlockState lampColor = GetRandomRadonLampProcedure.execute();
        BlockState shrineBlock = GetRandomShrineBlockProcedure.execute();
        RandomSource random = world.getRandom();
        int maxAllowedY = world.getMaxBuildHeight() - 24;
        double chance = random.nextDouble();

        if (chance <= 0.15) {
            ebFix$place(server, sla, "arkan_ruin_lamp", bx, by, bz, Rotation.NONE, random);
            ebFix$setSafe(world, new BlockPos(bx, by + 3, bz), lampColor);
        } else if (chance <= 0.30) {
            if (random.nextBoolean()) {
                ebFix$place(server, sla, "arkan_ruin_shrine", bx - 1, by - 1, bz - 2, Rotation.NONE, random);
            } else {
                ebFix$place(server, sla, "arkan_ruin_shrine", bx + 2, by - 1, bz - 1, Rotation.CLOCKWISE_90, random);
            }
            ebFix$setSafe(world, new BlockPos(bx, by + 3, bz), shrineBlock);
        } else if (chance <= 0.40) {
            int h = Math.min(maxAllowedY, by + Mth.nextInt(random, 8, 32));
            ebFix$place(server, sla, "arkan_ruin_needle", bx - 1, h, bz - 1, Rotation.NONE, random);
            ebFix$setSafe(world, new BlockPos(bx, h + 10, bz), lampColor);
        } else if (chance <= 0.50) {
            int h = Math.min(maxAllowedY, by + Mth.nextInt(random, 8, 32));
            ebFix$place(server, sla, "arkan_ruin_floating_shrine", bx - 2, h, bz - 2, Rotation.NONE, random);
            ebFix$setSafe(world, new BlockPos(bx, h + 7, bz), shrineBlock);
        } else if (chance <= 0.65) {
            ebFix$place(server, sla, "arkan_ruin_hidden_barrel", bx - 1, by, bz - 1, Rotation.NONE, random);
        } else if (chance <= 0.80) {
            ebFix$placeRotated4(server, sla, "arkan_ruin_ground_spire", bx, by - 1, bz, 3, random);
            ebFix$setSafe(world, new BlockPos(bx, by + 9, bz), lampColor);
        } else if (chance <= 0.835) {
            ebFix$placeRotated4(server, sla, "arkan_ruin_vwooper_tower", bx, by - 2, bz, 2, random);
        } else if (chance <= 0.87) {
            ebFix$placeRotated4(server, sla, "arkan_ruin_ender_chest_tower", bx, by - 3, bz, 2, random);
        } else if (chance <= 0.905) {
            int h = Math.min(maxAllowedY, by + Mth.nextInt(random, 16, 40));
            ebFix$placeRotated4(server, sla, "arkan_spire_1", bx, h, bz, 1, random);
        } else if (chance <= 0.94) {
            int h = Math.min(maxAllowedY, by + Mth.nextInt(random, 16, 40));
            ebFix$placeRotated4(server, sla, "arkan_spire_2", bx, h, bz, 1, random);
            ebFix$setSafe(world, new BlockPos(bx, Math.min(h + 17, world.getMaxBuildHeight() - 2), bz), lampColor);
        } else if (chance <= 0.975) {
            int h = Math.min(maxAllowedY, by + Mth.nextInt(random, 16, 40));
            ebFix$placeRotated4(server, sla, "arkan_spire_3", bx, h, bz, 1, random);
        } else {
            int h = Math.min(maxAllowedY, by + Mth.nextInt(random, 24, 86));
            ebFix$placeRotated4(server, sla, "arkan_ruin_spire_giant", bx, h, bz, 2, random);
            ebFix$setSafe(world, new BlockPos(bx, Math.min(h + 7, world.getMaxBuildHeight() - 2), bz), lampColor);
        }
    }

    @Unique
    private static void ebFix$placeRotated4(MinecraftServer server, ServerLevelAccessor sla, String name, int bx, int by, int bz, int r, RandomSource random) {
        int dir = random.nextInt(4);
        switch (dir) {
            case 0 -> ebFix$place(server, sla, name, bx - r, by, bz - r, Rotation.NONE, random);
            case 1 -> ebFix$place(server, sla, name, bx + r, by, bz - r, Rotation.CLOCKWISE_90, random);
            case 2 -> ebFix$place(server, sla, name, bx + r, by, bz + r, Rotation.CLOCKWISE_180, random);
            default -> ebFix$place(server, sla, name, bx - r, by, bz + r, Rotation.COUNTERCLOCKWISE_90, random);
        }
    }

    @Unique
    private static void ebFix$place(MinecraftServer server, ServerLevelAccessor sla, String name, int px, int py, int pz, Rotation rotation, RandomSource random) {
        Optional<StructureTemplate> opt = server.getStructureManager().get(new ResourceLocation("endlessbiomes", name));
        if (opt.isEmpty()) {
            return;
        }
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(Mirror.NONE)
                .setIgnoreEntities(false);
        if (sla instanceof WorldGenRegion region) {
            ChunkPos cp = region.getCenter();
            settings.setBoundingBox(new BoundingBox(
                    (cp.x - 1) << 4, sla.getMinBuildHeight(), (cp.z - 1) << 4,
                    ((cp.x + 1) << 4) + 15, sla.getMaxBuildHeight() - 1, ((cp.z + 1) << 4) + 15
            ));
        }
        BlockPos pos = new BlockPos(px, py, pz);
        opt.get().placeInWorld(sla, pos, pos, settings, random, 2);
    }

    @Unique
    private static void ebFix$setSafe(LevelAccessor world, BlockPos pos, BlockState state) {
        if (pos.getY() < world.getMinBuildHeight() || pos.getY() >= world.getMaxBuildHeight()) {
            return;
        }
        if (world instanceof WorldGenRegion region && !region.ensureCanWrite(pos)) {
            return;
        }
        world.setBlock(pos, state, 2);
    }
}
