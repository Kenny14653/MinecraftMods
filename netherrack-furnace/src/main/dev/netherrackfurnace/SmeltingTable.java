/*
 * Decompiled with CFR 0.152.
 */
package dev.netherrackfurnace;

import dev.netherrackfurnace.NetherrackFurnace;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SmeltingTable {
    private static final Map<Item, Item> RESULTS = new HashMap<Item, Item>();

    private SmeltingTable() {
    }

    public static void init() {
        RESULTS.clear();
        SmeltingTable.add("raw_gold", "gold_ingot");
        SmeltingTable.add("raw_copper", "copper_ingot");
        SmeltingTable.add("raw_iron", "iron_ingot");
        SmeltingTable.add("copper_ore", "copper_ingot");
        SmeltingTable.add("iron_ore", "iron_ingot");
        SmeltingTable.add("gold_ore", "gold_ingot");
        SmeltingTable.add("lapis_ore", "lapis_lazuli");
        SmeltingTable.add("redstone_ore", "redstone");
        SmeltingTable.add("coal_ore", "coal");
        SmeltingTable.add("deepslate_copper_ore", "copper_ingot");
        SmeltingTable.add("deepslate_iron_ore", "iron_ingot");
        SmeltingTable.add("deepslate_gold_ore", "gold_ingot");
        SmeltingTable.add("deepslate_lapis_ore", "lapis_lazuli");
        SmeltingTable.add("deepslate_redstone_ore", "redstone");
        SmeltingTable.add("deepslate_coal_ore", "coal");
        SmeltingTable.add("nether_quartz_ore", "quartz");
        SmeltingTable.add("nether_gold_ore", "gold_ingot");
        SmeltingTable.add("sand", "glass");
        SmeltingTable.add("red_sand", "glass");
        SmeltingTable.add("cobblestone", "stone");
        SmeltingTable.add("sandstone", "smooth_sandstone");
        SmeltingTable.add("red_sandstone", "smooth_red_sandstone");
        SmeltingTable.add("stone", "smooth_stone");
        SmeltingTable.add("quartz_block", "smooth_quartz");
        SmeltingTable.add("clay_ball", "brick");
        SmeltingTable.add("netherrack", "nether_brick");
        SmeltingTable.add("nether_bricks", "cracked_nether_bricks");
        SmeltingTable.add("basalt", "smooth_basalt");
        SmeltingTable.add("clay", "terracotta");
        SmeltingTable.add("stone_bricks", "cracked_stone_bricks");
        SmeltingTable.add("polished_blackstone_bricks", "cracked_polished_blackstone_bricks");
        SmeltingTable.add("cobbled_deepslate", "deepslate");
        SmeltingTable.add("deepslate_bricks", "cracked_deepslate_bricks");
        SmeltingTable.add("deepslate_tiles", "cracked_deepslate_tiles");
        SmeltingTable.add("cactus", "green_dye");
        SmeltingTable.add("oak_log", "charcoal");
        SmeltingTable.add("stripped_oak_log", "charcoal");
        SmeltingTable.add("oak_wood", "charcoal");
        SmeltingTable.add("stripped_oak_wood", "charcoal");
        SmeltingTable.add("spruce_log", "charcoal");
        SmeltingTable.add("stripped_spruce_log", "charcoal");
        SmeltingTable.add("spruce_wood", "charcoal");
        SmeltingTable.add("stripped_spruce_wood", "charcoal");
        SmeltingTable.add("birch_log", "charcoal");
        SmeltingTable.add("stripped_birch_log", "charcoal");
        SmeltingTable.add("birch_wood", "charcoal");
        SmeltingTable.add("stripped_birch_wood", "charcoal");
        SmeltingTable.add("jungle_log", "charcoal");
        SmeltingTable.add("stripped_jungle_log", "charcoal");
        SmeltingTable.add("jungle_wood", "charcoal");
        SmeltingTable.add("stripped_jungle_wood", "charcoal");
        SmeltingTable.add("acacia_log", "charcoal");
        SmeltingTable.add("stripped_acacia_log", "charcoal");
        SmeltingTable.add("acacia_wood", "charcoal");
        SmeltingTable.add("stripped_acacia_wood", "charcoal");
        SmeltingTable.add("dark_oak_log", "charcoal");
        SmeltingTable.add("stripped_dark_oak_log", "charcoal");
        SmeltingTable.add("dark_oak_wood", "charcoal");
        SmeltingTable.add("stripped_dark_oak_wood", "charcoal");
        SmeltingTable.add("cherry_log", "charcoal");
        SmeltingTable.add("stripped_cherry_log", "charcoal");
        SmeltingTable.add("cherry_wood", "charcoal");
        SmeltingTable.add("stripped_cherry_wood", "charcoal");
        SmeltingTable.add("mangrove_log", "charcoal");
        SmeltingTable.add("stripped_mangrove_log", "charcoal");
        SmeltingTable.add("mangrove_wood", "charcoal");
        SmeltingTable.add("stripped_mangrove_wood", "charcoal");
        SmeltingTable.add("chorus_fruit", "popped_chorus_fruit");
        SmeltingTable.add("sea_pickle", "lime_dye");
        SmeltingTable.add("black_terracotta", "black_glazed_terracotta");
        SmeltingTable.add("blue_terracotta", "blue_glazed_terracotta");
        SmeltingTable.add("brown_terracotta", "brown_glazed_terracotta");
        SmeltingTable.add("cyan_terracotta", "cyan_glazed_terracotta");
        SmeltingTable.add("gray_terracotta", "gray_glazed_terracotta");
        SmeltingTable.add("green_terracotta", "green_glazed_terracotta");
        SmeltingTable.add("light_blue_terracotta", "light_blue_glazed_terracotta");
        SmeltingTable.add("lime_terracotta", "lime_glazed_terracotta");
        SmeltingTable.add("magenta_terracotta", "magenta_glazed_terracotta");
        SmeltingTable.add("orange_terracotta", "orange_glazed_terracotta");
        SmeltingTable.add("pink_terracotta", "pink_glazed_terracotta");
        SmeltingTable.add("purple_terracotta", "purple_glazed_terracotta");
        SmeltingTable.add("red_terracotta", "red_glazed_terracotta");
        SmeltingTable.add("light_gray_terracotta", "light_gray_glazed_terracotta");
        SmeltingTable.add("white_terracotta", "white_glazed_terracotta");
        SmeltingTable.add("yellow_terracotta", "yellow_glazed_terracotta");
        SmeltingTable.add("wet_sponge", "sponge");
        SmeltingTable.add("resin_clump", "resin_brick");
        SmeltingTable.add("acacia_leaves", "leaf_litter");
        SmeltingTable.add("azalea_leaves", "leaf_litter");
        SmeltingTable.add("flowering_azalea_leaves", "leaf_litter");
        SmeltingTable.add("birch_leaves", "leaf_litter");
        SmeltingTable.add("cherry_leaves", "leaf_litter");
        SmeltingTable.add("dark_oak_leaves", "leaf_litter");
        SmeltingTable.add("jungle_leaves", "leaf_litter");
        SmeltingTable.add("mangrove_leaves", "leaf_litter");
        SmeltingTable.add("oak_leaves", "leaf_litter");
        SmeltingTable.add("pale_oak_leaves", "leaf_litter");
        SmeltingTable.add("spruce_leaves", "leaf_litter");
        SmeltingTable.add("iron_shovel", "iron_nugget");
        SmeltingTable.add("iron_pickaxe", "iron_nugget");
        SmeltingTable.add("iron_axe", "iron_nugget");
        SmeltingTable.add("iron_hoe", "iron_nugget");
        SmeltingTable.add("iron_sword", "iron_nugget");
        SmeltingTable.add("iron_boots", "iron_nugget");
        SmeltingTable.add("iron_chestplate", "iron_nugget");
        SmeltingTable.add("iron_helmet", "iron_nugget");
        SmeltingTable.add("iron_leggings", "iron_nugget");
        SmeltingTable.add("chainmail_boots", "iron_nugget");
        SmeltingTable.add("chainmail_chestplate", "iron_nugget");
        SmeltingTable.add("chainmail_helmet", "iron_nugget");
        SmeltingTable.add("chainmail_leggings", "iron_nugget");
        SmeltingTable.add("iron_horse_armor", "iron_nugget");
        SmeltingTable.add("golden_shovel", "gold_nugget");
        SmeltingTable.add("golden_pickaxe", "gold_nugget");
        SmeltingTable.add("golden_axe", "gold_nugget");
        SmeltingTable.add("golden_hoe", "gold_nugget");
        SmeltingTable.add("golden_sword", "gold_nugget");
        SmeltingTable.add("golden_boots", "gold_nugget");
        SmeltingTable.add("golden_chestplate", "gold_nugget");
        SmeltingTable.add("golden_helmet", "gold_nugget");
        SmeltingTable.add("golden_leggings", "gold_nugget");
        SmeltingTable.add("golden_horse_armor", "gold_nugget");
        SmeltingTable.add("potato", "baked_potato");
        SmeltingTable.add("kelp", "dried_kelp");
        SmeltingTable.add("beef", "cooked_beef");
        SmeltingTable.add("chicken", "cooked_chicken");
        SmeltingTable.add("cod", "cooked_cod");
        SmeltingTable.add("mutton", "cooked_mutton");
        SmeltingTable.add("porkchop", "cooked_porkchop");
        SmeltingTable.add("rabbit", "cooked_rabbit");
        SmeltingTable.add("salmon", "cooked_salmon");
        NetherrackFurnace.LOGGER.info("Netherrack Furnace: {} smelting recipes loaded", RESULTS.size());
    }

    private static void add(String string, String string2) {
        Identifier identifier = Identifier.withDefaultNamespace((String)string);
        Identifier identifier2 = Identifier.withDefaultNamespace((String)string2);
        if (!BuiltInRegistries.ITEM.containsKey(identifier) || !BuiltInRegistries.ITEM.containsKey(identifier2)) {
            NetherrackFurnace.LOGGER.warn("Netherrack Furnace: skipping unknown item in {} -> {}", identifier, identifier2);
            return;
        }
        RESULTS.put((Item)BuiltInRegistries.ITEM.getValue(identifier), (Item)BuiltInRegistries.ITEM.getValue(identifier2));
    }

    public static Item resultFor(ItemStack itemStack) {
        return itemStack.isEmpty() ? null : RESULTS.get(itemStack.getItem());
    }
}

