package com.hp.endlessbiomesbugfix.helper;

import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixConfig;
import com.hp.endlessbiomesbugfix.EndlessBiomesBugFixMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 统一将 Endless Biomes 物品/方块中全部 45 处硬编码英文 Tooltip 替换为可本地化翻译键（MCR-43）
@Mod.EventBusSubscriber(modid = EndlessBiomesBugFixMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TooltipLocalizationHandler {
    private static final Map<String, String> LITERAL_TO_KEY = new HashMap<>();

    static {
        LITERAL_TO_KEY.put("Absorbs radiation", "tooltip.endlessbiomes.absorbs_radiation");
        LITERAL_TO_KEY.put("Teleports you between the End and the Overworld", "tooltip.endlessbiomes.end_altar.line1");
        LITERAL_TO_KEY.put("Will 'link' up to the nearest altar when changing dimension", "tooltip.endlessbiomes.end_altar.line2");
        LITERAL_TO_KEY.put("Absorbs water and dye from the block below it as it grows", "tooltip.endlessbiomes.ender_fern_sprouts");
        LITERAL_TO_KEY.put("Mend the cracks of blocks below it as it grows", "tooltip.endlessbiomes.ender_root_spindles");
        LITERAL_TO_KEY.put("Tough like iron", "tooltip.endlessbiomes.penumbra_stem");
        LITERAL_TO_KEY.put("Regrows naturally", "tooltip.endlessbiomes.perished_twisted_canopy");
        LITERAL_TO_KEY.put("Regrows if adjacent to alive coral", "tooltip.endlessbiomes.perished_twisted_coral.line1");
        LITERAL_TO_KEY.put("Has a chance to regrow with roots", "tooltip.endlessbiomes.perished_twisted_coral.line2");
        LITERAL_TO_KEY.put("Damages nearby entities", "tooltip.endlessbiomes.radon");
        LITERAL_TO_KEY.put("An objectively cooler crystal than amethyst", "tooltip.endlessbiomes.riftite");
        LITERAL_TO_KEY.put("Used to craft End Altars", "tooltip.endlessbiomes.shattered_obsidian");
        LITERAL_TO_KEY.put("VERY slippery", "tooltip.endlessbiomes.slipstone");
        LITERAL_TO_KEY.put("Dislikes water", "tooltip.endlessbiomes.dislikes_water");
        LITERAL_TO_KEY.put("Teleports entities to the block the vwooper is facing when powered", "tooltip.endlessbiomes.vwooper");
        LITERAL_TO_KEY.put("Can always be eaten", "tooltip.endlessbiomes.anklor_flesh");
        LITERAL_TO_KEY.put("Makes you lighter", "tooltip.endlessbiomes.anklor_shell_armour.line1");
        LITERAL_TO_KEY.put("Used to craft Anklor Shell Plates", "tooltip.endlessbiomes.anklor_shell_fragments");
        LITERAL_TO_KEY.put("Used to smith Anklor Shell Armour", "tooltip.endlessbiomes.anklor_shell_plate");
        LITERAL_TO_KEY.put("Used to upgrade iron armor", "tooltip.endlessbiomes.anklor_upgrade_template");
        LITERAL_TO_KEY.put("Ranged and melee weapon", "tooltip.endlessbiomes.battle_frisbee");
        LITERAL_TO_KEY.put("Drinking will change dimensions", "tooltip.endlessbiomes.bottle_of_void");
        LITERAL_TO_KEY.put("Can be crafted into loaded core", "tooltip.endlessbiomes.empty_core");
        LITERAL_TO_KEY.put("Very tough fruit", "tooltip.endlessbiomes.endurian.line1");
        LITERAL_TO_KEY.put("Gives resistance", "tooltip.endlessbiomes.endurian.line2");
        LITERAL_TO_KEY.put("EXPLODING FRISBEE!", "tooltip.endlessbiomes.frisboom");
        LITERAL_TO_KEY.put("Teleports you to safety if you fall in the void", "tooltip.endlessbiomes.loaded_core.line1");
        LITERAL_TO_KEY.put("Must be in hand to work", "tooltip.endlessbiomes.loaded_core.line2");
        LITERAL_TO_KEY.put("Gives levitation", "tooltip.endlessbiomes.marula_slice");
        LITERAL_TO_KEY.put("Throwable further than snowballs or eggs", "tooltip.endlessbiomes.penumbral_disk");
        LITERAL_TO_KEY.put("Teleports you upwards if possible", "tooltip.endlessbiomes.riftite_shard");
        LITERAL_TO_KEY.put("Used to craft vwoopers", "tooltip.endlessbiomes.shiftling_antenna");
        LITERAL_TO_KEY.put("Can strike entities from the off-hand", "tooltip.endlessbiomes.void_touched_blade");
        LITERAL_TO_KEY.put("Fall much slower than normal", "tooltip.endlessbiomes.void_touched_boots.line1");
        LITERAL_TO_KEY.put("Hold SHIFT to fall normally", "tooltip.endlessbiomes.void_touched_boots.line2");
    }

    private TooltipLocalizationHandler() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (!EndlessBiomesBugFixConfig.isEnabled(EndlessBiomesBugFixConfig.LOCALIZE_HARDCODED_TEXTS)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !"endlessbiomes".equals(id.getNamespace())) {
            return;
        }
        List<Component> lines = event.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            if (line.getContents() instanceof LiteralContents literal && line.getSiblings().isEmpty()) {
                String key = LITERAL_TO_KEY.get(literal.text());
                if (key != null) {
                    MutableComponent translated = Component.translatable(key).withStyle(line.getStyle());
                    lines.set(i, translated);
                }
            }
        }
    }
}
