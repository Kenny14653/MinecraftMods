/*
 * Decompiled with CFR 0.152.
 */
package dev.netherrackfurnace;

import dev.netherrackfurnace.NetherrackFurnace;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

final class CreativeTabHook {
    private CreativeTabHook() {
    }

    static void register() {
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("functional_blocks"));
        CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.insertAfter(Items.BLAST_FURNACE, NetherrackFurnace.NETHERRACK_FURNACE));
    }
}

