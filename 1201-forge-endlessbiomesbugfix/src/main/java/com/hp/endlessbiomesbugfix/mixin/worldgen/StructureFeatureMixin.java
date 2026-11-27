package com.hp.endlessbiomesbugfix.mixin.worldgen;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.world.features.StructureFeature;
import net.mcreator.endlessbiomes.world.features.configurations.StructureFeatureConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

// 修复 MCreator 1.20.1 StructureFeature 模板缺陷（MCR-52）：修正 Mirror 范围、判空 Server、改用 get 防空模板缓存污染、为 WorldGenRegion 加上 3x3 区块边界裁剪
@Mixin(StructureFeature.class)
public abstract class StructureFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void ebFix$safePlaceStructure(FeaturePlaceContext<StructureFeatureConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        WorldGenLevel worldGenLevel = context.level();
        MinecraftServer server = worldGenLevel.getLevel().getServer();
        if (server == null) {
            cir.setReturnValue(false);
            return;
        }

        StructureFeatureConfiguration config = context.config();
        Optional<StructureTemplate> templateOpt = server.getStructureManager().get(config.structure());
        if (templateOpt.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }

        RandomSource random = context.random();
        Rotation rotation = config.randomRotation() ? Rotation.getRandom(random) : Rotation.NONE;
        Mirror[] mirrors = Mirror.values();
        Mirror mirror = config.randomMirror() ? mirrors[random.nextInt(mirrors.length)] : Mirror.NONE;
        BlockPos placePos = context.origin().offset(config.offset());

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(mirror)
                .setRandom(random)
                .setIgnoreEntities(false)
                .addProcessor(new BlockIgnoreProcessor(config.ignoredBlocks().stream().map(Holder::get).toList()));

        // 在区块生成阶段限定 3x3 区块安全写入框，杜绝大型 NBT 越界写入引发级联加载与异常刷屏
        if (worldGenLevel instanceof WorldGenRegion region) {
            ChunkPos center = region.getCenter();
            int minX = (center.x - 1) << 4;
            int maxX = ((center.x + 1) << 4) + 15;
            int minZ = (center.z - 1) << 4;
            int maxZ = ((center.z + 1) << 4) + 15;
            settings.setBoundingBox(new BoundingBox(
                    minX, worldGenLevel.getMinBuildHeight(), minZ,
                    maxX, worldGenLevel.getMaxBuildHeight() - 1, maxZ
            ));
        }

        boolean placed = templateOpt.get().placeInWorld(worldGenLevel, placePos, placePos, settings, random, 4);
        cir.setReturnValue(placed);
    }
}
