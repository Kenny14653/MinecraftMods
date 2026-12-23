package dev.itemgiver.client;

import com.mojang.serialization.DynamicOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Builds a vanilla /give command that recreates an item, components included. */
public final class CommandGen {
    private CommandGen() {}

    public static String give(ItemStack stack, int count, HolderLookup.Provider registries) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        List<String> parts = new ArrayList<>();
        for (Map.Entry<DataComponentType<?>, Optional<?>> e : stack.getComponentsPatch().entrySet()) {
            DataComponentType<?> type = e.getKey();
            if (type.isTransient()) continue;
            Identifier key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (key == null) continue;
            if (e.getValue().isEmpty()) {
                parts.add("!" + key);
            } else {
                String v = encode(type, e.getValue().get(), ops);
                if (v != null) parts.add(key + "=" + v);
            }
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return "/give @s " + id + (parts.isEmpty() ? "" : "[" + String.join(",", parts) + "]") + " " + Math.max(1, count);
    }

    @SuppressWarnings("unchecked")
    private static <T> String encode(DataComponentType<T> type, Object value, DynamicOps<Tag> ops) {
        try {
            return type.codecOrThrow().encodeStart(ops, (T) value).result().map(Tag::toString).orElse(null);
        } catch (Exception ex) {
            return null;
        }
    }
}
