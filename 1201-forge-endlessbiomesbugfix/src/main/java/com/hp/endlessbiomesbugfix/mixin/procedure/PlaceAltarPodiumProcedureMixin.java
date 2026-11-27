package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.IsArkanBungleProcedure;
import net.mcreator.endlessbiomes.procedures.PlaceAltarPodiumProcedure;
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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

// 修复破败祭坛基座放置：兼容 WorldGenRegion、修复扭曲珊瑚礁 50% 裸祭坛无基座、限制悬浮高度不超出建筑上限、使用 get 防缓存污染
@Mixin(value = PlaceAltarPodiumProcedure.class, remap = false)
public abstract class PlaceAltarPodiumProcedureMixin {
    private static final ResourceLocation BIOME_TWISTED_REEF = new ResourceLocation("endlessbiomes:twisted_reef");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safePlaceAltarPodium(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_WORLDGEN)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevelAccessor sla)) {
            return;
        }
        ServerLevel serverLevel = world instanceof ServerLevel sl ? sl : (world instanceof WorldGenLevel wgl ? wgl.getLevel() : null);
        if (serverLevel == null) {
            return;
        }
        MinecraftServer server = serverLevel.getServer();
        if (server == null) {
            return;
        }

        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        BlockPos origin = new BlockPos(bx, by, bz);
        world.setBlock(origin, Blocks.AIR.defaultBlockState(), 2);

        RandomSource random = world.getRandom();
        boolean isTwistedReef = world.getBiome(origin).is(BIOME_TWISTED_REEF);
        boolean useGround = isTwistedReef || (random.nextDouble() <= 0.5 && !IsArkanBungleProcedure.execute(world, x, y, z));

        int height;
        String templateName;
        int offsetX;
        int offsetY;
        int offsetZ;

        if (useGround) {
            double roll = random.nextDouble();
            if (roll <= 0.33) {
                height = 3;
                templateName = "altar_podium_ground_1";
                offsetX = -3;
                offsetY = height - 10;
                offsetZ = -3;
            } else if (roll <= 0.66) {
                height = 1;
                templateName = "altar_podium_ground_2";
                offsetX = -3;
                offsetY = -4;
                offsetZ = -3;
            } else {
                height = 2;
                templateName = "altar_podium_ground_3";
                offsetX = -3;
                offsetY = -4;
                offsetZ = -3;
            }
        } else {
            double roll = random.nextDouble();
            int maxFloatingDelta = Math.max(8, (world.getMaxBuildHeight() - 16) - by);
            if (roll <= 0.33) {
                height = Math.min(maxFloatingDelta, Mth.nextInt(random, 30, 60));
                templateName = "altar_podium_floating_1";
                offsetX = -3;
                offsetY = height - 3;
                offsetZ = -3;
            } else if (roll <= 0.66) {
                height = Math.min(maxFloatingDelta, Mth.nextInt(random, 40, 90));
                templateName = "altar_podium_floating_2";
                offsetX = -3;
                offsetY = height - 6;
                offsetZ = -3;
            } else {
                height = Math.min(maxFloatingDelta, Mth.nextInt(random, 80, 150));
                templateName = "altar_podium_floating_3";
                offsetX = -5;
                offsetY = height - 4;
                offsetZ = -5;
            }
        }

        Optional<StructureTemplate> opt = server.getStructureManager().get(new ResourceLocation("endlessbiomes", templateName));
        if (opt.isPresent()) {
            StructurePlaceSettings settings = new StructurePlaceSettings()
                    .setRotation(Rotation.NONE)
                    .setMirror(Mirror.NONE)
                    .setIgnoreEntities(false);
            if (world instanceof WorldGenRegion region) {
                ChunkPos cp = region.getCenter();
                settings.setBoundingBox(new BoundingBox(
                        (cp.x - 1) << 4, world.getMinBuildHeight(), (cp.z - 1) << 4,
                        ((cp.x + 1) << 4) + 15, world.getMaxBuildHeight() - 1, ((cp.z + 1) << 4) + 15
                ));
            }
            BlockPos placeAt = new BlockPos(bx + offsetX, by + offsetY, bz + offsetZ);
            opt.get().placeInWorld(sla, placeAt, placeAt, settings, random, 2);
        }

        BlockPos altarPos = new BlockPos(bx, Math.min(by + height, world.getMaxBuildHeight() - 2), bz);
        if (!(world instanceof WorldGenRegion region) || region.ensureCanWrite(altarPos)) {
            world.setBlock(altarPos, EndlessbiomesModBlocks.RUINOUS_ALTAR.get().defaultBlockState(), 2);
        }
    }
}
