package net.anas.maxenchantmod;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Slot numbers shared by client and server: 0-35 inventory, then hands and armor. */
public final class Slots {
    public static final int MAIN_HAND = 100, OFF_HAND = 101, HEAD = 102, CHEST = 103, LEGS = 104, FEET = 105;
    public static final int[] EQUIPMENT = {MAIN_HAND, OFF_HAND, HEAD, CHEST, LEGS, FEET};
    public static final String[] EQUIPMENT_NAMES = {"Main hand", "Off hand", "Helmet", "Chestplate", "Leggings", "Boots"};

    private Slots() {}

    private static EquipmentSlot equipment(int slot) {
        return switch (slot) {
            case MAIN_HAND -> EquipmentSlot.MAINHAND;
            case OFF_HAND -> EquipmentSlot.OFFHAND;
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    public static ItemStack get(Player p, int slot) {
        EquipmentSlot e = equipment(slot);
        if (e != null) return p.getItemBySlot(e);
        if (slot >= 0 && slot < 36) return p.getInventory().getItem(slot);
        return ItemStack.EMPTY;
    }

    public static void set(Player p, int slot, ItemStack stack) {
        EquipmentSlot e = equipment(slot);
        if (e != null) p.setItemSlot(e, stack);
        else if (slot >= 0 && slot < 36) p.getInventory().setItem(slot, stack);
    }

    public static String name(int slot) {
        for (int i = 0; i < EQUIPMENT.length; i++) if (EQUIPMENT[i] == slot) return EQUIPMENT_NAMES[i];
        return slot < 9 ? "Hotbar " + (slot + 1) : "Inventory " + (slot - 8);
    }
}
