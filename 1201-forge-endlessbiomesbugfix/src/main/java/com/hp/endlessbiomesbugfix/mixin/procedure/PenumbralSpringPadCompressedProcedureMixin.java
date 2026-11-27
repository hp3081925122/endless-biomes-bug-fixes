package com.hp.endlessbiomesbugfix.mixin.procedure;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import net.mcreator.endlessbiomes.init.EndlessbiomesModBlocks;
import net.mcreator.endlessbiomes.procedures.PenumbralSpringPadCompressedEntityWalksOnTheBlockProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 修复半影弹簧垫高空坠落时反向向下猛砸的公式错误（vy < -1 时负开方），改为安全向上弹起并同步速度且仅服务端改方块
@Mixin(value = PenumbralSpringPadCompressedEntityWalksOnTheBlockProcedure.class, remap = false)
public abstract class PenumbralSpringPadCompressedProcedureMixin {
    private static final ResourceLocation SOUND_EXTEND = new ResourceLocation("endlessbiomes:penumbralpadextends");

    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeSpringBounce(LevelAccessor world, double x, double y, double z, Entity entity, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_BLOCKS_AND_BE)) {
            return;
        }
        ci.cancel();
        if (world == null || entity == null || entity.isShiftKeyDown()) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockPos below = pos.below();
        if (!world.getBlockState(below).canOcclude()) {
            return;
        }

        entity.fallDistance = 0.0F;
        Vec3 cur = entity.getDeltaMovement();
        // 统一将下坠动能转为合理上限内的向上反弹速度，修复高空落入被向下砸穿的错误
        double bounceY = Math.min(2.5, Math.sqrt(1.0 + Math.abs(cur.y)));
        entity.setDeltaMovement(cur.x, bounceY, cur.z);
        entity.hurtMarked = true;

        if (world.isClientSide() || !(world instanceof Level level)) {
            return;
        }

        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(SOUND_EXTEND);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.25F, 0.5F);
        }

        BlockState extended = EndlessbiomesModBlocks.PENUMBRAL_SPRING_PAD_EXTENDED.get().defaultBlockState();
        level.setBlock(pos, extended, 3);
        if (!level.getBlockState(below).is(EndlessbiomesModBlocks.PENUMBRAL_MOSS.get())) {
            Block.dropResources(level.getBlockState(pos), level, pos, null);
            level.destroyBlock(pos, false);
        }
    }
}
