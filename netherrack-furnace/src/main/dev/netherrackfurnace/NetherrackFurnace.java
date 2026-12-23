/*
 * Decompiled with CFR 0.152.
 */
package dev.netherrackfurnace;

import dev.netherrackfurnace.CreativeTabHook;
import dev.netherrackfurnace.NetherrackFurnaceBlock;
import dev.netherrackfurnace.NetherrackFurnaceBlockEntity;
import dev.netherrackfurnace.SmeltingTable;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NetherrackFurnace
implements ModInitializer {
    public static final String MOD_ID = "netherrack_furnace";
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"netherrack_furnace");
    public static Block NETHERRACK_FURNACE;
    public static BlockEntityType<NetherrackFurnaceBlockEntity> BLOCK_ENTITY;

    public void onInitialize() {
        Identifier identifier = Identifier.fromNamespaceAndPath((String)MOD_ID, (String)MOD_ID);
        ResourceKey resourceKey = ResourceKey.create((ResourceKey)Registries.BLOCK, (Identifier)identifier);
        NETHERRACK_FURNACE = (Block)Registry.register((Registry)BuiltInRegistries.BLOCK, (ResourceKey)resourceKey, (new NetherrackFurnaceBlock(BlockBehaviour.Properties.of().setId(resourceKey).mapColor(MapColor.NETHER).strength(0.5f).sound(SoundType.STONE).lightLevel(blockState -> (Boolean)blockState.getValue((Property)BlockStateProperties.LIT) != false ? 15 : 0))));
        ResourceKey resourceKey2 = ResourceKey.create((ResourceKey)Registries.ITEM, (Identifier)identifier);
        Registry.register((Registry)BuiltInRegistries.ITEM, (ResourceKey)resourceKey2, new BlockItem(NETHERRACK_FURNACE, new Item.Properties().setId(resourceKey2).useBlockDescriptionPrefix()));
        BLOCK_ENTITY = (BlockEntityType)Registry.register((Registry)BuiltInRegistries.BLOCK_ENTITY_TYPE, (Identifier)identifier, new BlockEntityType(NetherrackFurnaceBlockEntity::new, Set.of(NETHERRACK_FURNACE)));
        SmeltingTable.init();
        try {
            CreativeTabHook.register();
        }
        catch (Throwable throwable) {
            LOGGER.warn("Could not add the Netherrack Furnace to the creative tab (Fabric API mismatch?)", throwable);
        }
    }
}

