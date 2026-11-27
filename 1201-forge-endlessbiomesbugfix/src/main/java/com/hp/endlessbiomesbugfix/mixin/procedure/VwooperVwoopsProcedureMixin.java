package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.init.EndlessbiomesModParticleTypes;
import net.mcreator.endlessbiomes.procedures.VwooperVwoopsProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// 修复 Vwooper：排除旁观者与无意义排序、缓存免疫标签、目标位置窒息检测、仅在有实体被传送时发声播粒子
@Mixin(value = VwooperVwoopsProcedure.class, remap = false)
public abstract class VwooperVwoopsProcedureMixin {
    private static final TagKey<EntityType<?>> TAG_VWOOPER_IMMUNE = TagKey.create(
            Registries.ENTITY_TYPE, new ResourceLocation("endlessbiomes:vwooper_immune")
    );
    private static final ResourceLocation SOUND_TELEPORT = new ResourceLocation("endlessbiomes:riftiteteleport");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/level/block/state/BlockState;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeVwooper(LevelAccessor world, double x, double y, double z, BlockState blockstate, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_COMBAT_DIM_AND_PERF)) {
            return;
        }
        ci.cancel();
        if (world == null || world.isClientSide() || !(world instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!serverLevel.hasNeighborSignal(pos)) {
            return;
        }

        Direction dir = Direction.NORTH;
        if (blockstate.getBlock().getStateDefinition().getProperty("facing") instanceof DirectionProperty dp) {
            dir = blockstate.getValue(dp);
        } else if (blockstate.getBlock().getStateDefinition().getProperty("axis") instanceof EnumProperty<?> ep) {
            Object val = blockstate.getValue(ep);
            if (val instanceof Direction.Axis axis) {
                dir = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            }
        }

        double tx = x + 0.5 + dir.getStepX();
        double ty = y + 0.5 + dir.getStepY();
        double tz = z + 0.5 + dir.getStepZ();

        Vec3 center = new Vec3(x + 0.5, y + 0.5, z + 0.5);
        List<Entity> targets = serverLevel.getEntitiesOfClass(
                Entity.class,
                new AABB(center, center).inflate(3.25),
                e -> !e.isSpectator()
                        && !EndlessBiomesBugFixHelper.isCreativePlayer(e)
                        && !e.getType().is(TAG_VWOOPER_IMMUNE)
        );
        if (targets.isEmpty()) {
            return;
        }

        boolean movedAny = false;
        for (Entity target : targets) {
            if (!EndlessBiomesBugFixHelper.canOccupyWithoutSuffocation(serverLevel, target, tx, ty, tz)) {
                continue;
            }
            target.teleportTo(tx, ty, tz);
            if (target instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.teleport(tx, ty, tz, target.getYRot(), target.getXRot());
            }
            movedAny = true;
        }

        if (movedAny) {
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_TELEPORT);
            if (sound != null) {
                serverLevel.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            serverLevel.sendParticles(
                    (SimpleParticleType) EndlessbiomesModParticleTypes.TWISTED_FLOAT.get(),
                    tx, ty, tz, 9, 0.5, 0.5, 0.5, 1.0
            );
        }
    }
}
