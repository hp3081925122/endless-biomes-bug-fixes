package com.hp.endlessbiomesbugfix.mixin.core;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixMod;
import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import net.mcreator.endlessbiomes.EndlessbiomesMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

// 修复 MCR-01：workQueue 的 tick<=0 永久泄漏、无异常捕获打崩主循环、O(N*M) removeAll 与停服不清
@Mixin(value = EndlessbiomesMod.class, remap = false)
public abstract class EndlessbiomesModMixin {
    @Shadow
    @Final
    private static Collection<AbstractMap.SimpleEntry<Runnable, Integer>> workQueue;

    @Unique
    private static boolean ebFix$stopHookRegistered = false;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void ebFix$registerStopHook(CallbackInfo ci) {
        if (!ebFix$stopHookRegistered) {
            ebFix$stopHookRegistered = true;
            EndlessBiomesBugFixHelper.registerServerStopHook(() -> workQueue.clear());
        }
    }

    @Inject(method = "queueServerWork", at = @At("HEAD"), cancellable = true)
    private static void ebFix$safeQueueServerWork(int tick, Runnable action, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (action == null) {
            return;
        }
        if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER) {
            // 将 <=0 钳位为 1，杜绝首次减 1 变负后永不到期泄漏
            workQueue.add(new AbstractMap.SimpleEntry<>(action, Math.max(1, tick)));
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void ebFix$safeTick(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS)) {
            return;
        }
        ci.cancel();
        if (event.phase != TickEvent.Phase.END || workQueue.isEmpty()) {
            return;
        }
        List<Runnable> ready = new ArrayList<>();
        Iterator<AbstractMap.SimpleEntry<Runnable, Integer>> it = workQueue.iterator();
        while (it.hasNext()) {
            AbstractMap.SimpleEntry<Runnable, Integer> entry = it.next();
            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                it.remove();
                if (entry.getKey() != null) {
                    ready.add(entry.getKey());
                }
            } else {
                entry.setValue(remaining);
            }
        }
        for (Runnable task : ready) {
            try {
                task.run();
            } catch (Throwable t) {
                EndlessBiomesBugFixMod.LOGGER.error("Exception in Endless Biomes scheduled server work", t);
            }
        }
    }
}
