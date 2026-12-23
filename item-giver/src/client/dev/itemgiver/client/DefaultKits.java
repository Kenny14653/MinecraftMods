package dev.itemgiver.client;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;

/** Starter kits created the first time the Kits page is used. They can be edited or deleted. */
final class DefaultKits {
    private DefaultKits() {}

    private static Kit kit(String name, ItemStack... stacks) {
        Kit k = new Kit(name);
        for (ItemStack s : stacks) k.items.add(s);
        return k;
    }

    private static ItemStack s(net.minecraft.world.level.ItemLike i, int n) { return new ItemStack(i, n); }

    static List<Kit> create() {
        return List.of(
                kit("Survival Kit", s(Items.IRON_SWORD, 1), s(Items.IRON_PICKAXE, 1), s(Items.IRON_AXE, 1), s(Items.IRON_SHOVEL, 1),
                        s(Items.IRON_HELMET, 1), s(Items.IRON_CHESTPLATE, 1), s(Items.IRON_LEGGINGS, 1), s(Items.IRON_BOOTS, 1),
                        s(Items.COOKED_BEEF, 32), s(Items.TORCH, 64), s(Items.CRAFTING_TABLE, 1), s(Items.CHEST, 1)),
                kit("Nether Kit", PotionContents.createItemStack(Items.POTION, Potions.LONG_FIRE_RESISTANCE),
                        PotionContents.createItemStack(Items.POTION, Potions.LONG_FIRE_RESISTANCE),
                        s(Items.DIAMOND_SWORD, 1), s(Items.GOLDEN_HELMET, 1), s(Items.COBBLESTONE, 64), s(Items.FLINT_AND_STEEL, 1),
                        s(Items.COOKED_PORKCHOP, 32), s(Items.BOW, 1), s(Items.ARROW, 64)),
                kit("Building Kit", s(Items.STONE_BRICKS, 64), s(Items.OAK_PLANKS, 64), s(Items.GLASS, 64), s(Items.OAK_LOG, 64),
                        s(Items.STONE_BRICK_STAIRS, 64), s(Items.OAK_STAIRS, 64), s(Items.LANTERN, 32), s(Items.SCAFFOLDING, 64)),
                kit("Redstone Kit", s(Items.REDSTONE, 64), s(Items.REDSTONE_TORCH, 64), s(Items.REPEATER, 64), s(Items.COMPARATOR, 64),
                        s(Items.PISTON, 64), s(Items.STICKY_PISTON, 64), s(Items.OBSERVER, 64), s(Items.LEVER, 32),
                        s(Items.STONE_BUTTON, 32), s(Items.HOPPER, 32), s(Items.REDSTONE_LAMP, 32)),
                kit("Combat Kit", s(Items.DIAMOND_SWORD, 1), s(Items.BOW, 1), s(Items.ARROW, 64), s(Items.SHIELD, 1),
                        s(Items.DIAMOND_HELMET, 1), s(Items.DIAMOND_CHESTPLATE, 1), s(Items.DIAMOND_LEGGINGS, 1), s(Items.DIAMOND_BOOTS, 1),
                        s(Items.GOLDEN_APPLE, 16), PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING),
                        PotionContents.createItemStack(Items.POTION, Potions.STRONG_SWIFTNESS)),
                kit("Creative Kit", s(Items.COMMAND_BLOCK, 1), s(Items.STRUCTURE_BLOCK, 1), s(Items.BARRIER, 64), s(Items.LIGHT, 64),
                        s(Items.DEBUG_STICK, 1), s(Items.ELYTRA, 1), s(Items.FIREWORK_ROCKET, 64), s(Items.ENDER_PEARL, 16)));
    }
}
