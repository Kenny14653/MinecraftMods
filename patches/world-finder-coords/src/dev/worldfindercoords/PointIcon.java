package dev.worldfindercoords;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Draws a waypoint's icon: its item in a colored frame, or a colored square with its first letter. */
final class PointIcon {
    /** Icon choices: letter, home, storage, cave, treasure, portal, stronghold, fight, farm, water, danger, camp, village. */
    static final String[] CHOICES = {"", "minecraft:red_bed", "minecraft:chest", "minecraft:iron_pickaxe", "minecraft:diamond",
            "minecraft:obsidian", "minecraft:ender_eye", "minecraft:iron_sword", "minecraft:wheat", "minecraft:oak_boat",
            "minecraft:skeleton_skull", "minecraft:campfire", "minecraft:emerald"};
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    private PointIcon() {}

    static ItemStack stackFor(String id) {
        return STACKS.computeIfAbsent(id, k -> {
            Identifier rl = Identifier.tryParse(k);
            Item item = rl == null ? Items.AIR : BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        });
    }

    /** Draws an 18x18 icon centered on cx, cy. */
    static void draw(GuiGraphicsExtractor g, Font font, String name, String icon, int color, int cx, int cy, boolean bright) {
        int c = 0xFF000000 | color;
        ItemStack s = icon.isEmpty() ? ItemStack.EMPTY : stackFor(icon);
        if (s.isEmpty()) {
            g.fill(cx - 7, cy - 7, cx + 7, cy + 7, bright ? 0xFFFFFFFF : 0xFF000000);
            g.fill(cx - 6, cy - 6, cx + 6, cy + 6, c);
            String letter = name.isBlank() ? "?" : new String(Character.toChars(Character.toUpperCase(name.strip().codePointAt(0))));
            g.text(font, letter, cx - font.width(letter) / 2, cy - 4, 0xFF000000, false);
        } else {
            g.fill(cx - 10, cy - 10, cx + 10, cy + 10, bright ? 0xFFFFFFFF : 0xFF000000);
            g.fill(cx - 9, cy - 9, cx + 9, cy + 9, c);
            g.fill(cx - 8, cy - 8, cx + 8, cy + 8, 0xFF20242C);
            g.item(s, cx - 8, cy - 8);
        }
    }
}
