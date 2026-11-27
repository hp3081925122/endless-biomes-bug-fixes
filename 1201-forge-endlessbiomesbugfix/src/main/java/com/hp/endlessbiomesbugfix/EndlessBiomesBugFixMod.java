package com.hp.endlessbiomesbugfix;

import com.hp.endlessbiomesbugfix.helper.EndlessBiomesBugFixHelper;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;

// 模组主入口：注册配置、顶层内置客户端覆盖资源包与生命周期清理监听
@Mod(EndlessBiomesBugFixMod.MOD_ID)
public class EndlessBiomesBugFixMod {
    public static final String MOD_ID = "endlessbiomesbugfix";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EndlessBiomesBugFixMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, EndlessBiomesBugFixConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, EndlessBiomesBugFixConfig.CLIENT_SPEC);

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::onAddPackFinders);

        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(this::onLivingDeath);
    }

    // 注册 Pack.Position.TOP 内置客户端资源包，防止被原模组 mod_resources 反覆盖
    private void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        ModList.get().getModContainerById(MOD_ID).ifPresent(container -> {
            Path packPath = container.getModInfo().getOwningFile().getFile()
                    .findResource("resourcepacks/endlessbiomesbugfix_overrides");
            if (Files.exists(packPath)) {
                Pack pack = Pack.readMetaAndCreate(
                        MOD_ID + ":client_overrides",
                        Component.literal("Endless Biomes Bug Fixes Overrides"),
                        true,
                        id -> new PathPackResources(id, packPath, true),
                        PackType.CLIENT_RESOURCES,
                        Pack.Position.TOP,
                        PackSource.BUILT_IN
                );
                if (pack != null) {
                    event.addRepositorySource(consumer -> consumer.accept(pack));
                }
            }
        });
    }

    // 停服/切档时清理延迟队列与静态状态，防止跨存档泄漏
    private void onServerStopped(ServerStoppedEvent event) {
        EndlessBiomesBugFixHelper.onServerStopped();
    }

    // 玩家登录时清理旧版 HexMilkProcedure 遗留在存档 NBT 中的卡死计时键
    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS) && event.getEntity() != null) {
            EndlessBiomesBugFixHelper.clearStaleHexMilkTags(event.getEntity());
        }
    }

    // 实体死亡时顺带清理可能残留的诅咒 NBT 计时键
    private void onLivingDeath(LivingDeathEvent event) {
        if (EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.FIX_CORE_AND_EVENTS) && event.getEntity() != null) {
            EndlessBiomesBugFixHelper.clearStaleHexMilkTags(event.getEntity());
        }
    }

    // 客户端登出清理网络变量静态残留
    @Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ClientLifecycleEvents {
        private ClientLifecycleEvents() {
        }

        @SubscribeEvent
        public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            EndlessBiomesBugFixHelper.onClientLoggedOut();
        }
    }
}
