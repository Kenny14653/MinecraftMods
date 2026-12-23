/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.BlockItem
 *  net.minecraft.world.item.BucketItem
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemInstance
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.context.BlockPlaceContext
 *  net.minecraft.world.item.context.UseOnContext
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.entity.BlockEntity
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.material.Fluid
 *  net.minecraft.world.level.material.Fluids
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.Vec3
 */
package nl.requios.effortlessbuilding.network;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.buildmode.BuildSettings;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipeline;
import nl.requios.effortlessbuilding.compat.ae2.AE2Integration;
import nl.requios.effortlessbuilding.config.BuildModeHintStorage;
import nl.requios.effortlessbuilding.config.ServerConfig;
import nl.requios.effortlessbuilding.config.ServerConfigStorage;
import nl.requios.effortlessbuilding.item.RandomizerToolItem;
import nl.requios.effortlessbuilding.mixin.BucketItemAccessor;
import nl.requios.effortlessbuilding.modifier.IModifier;
import nl.requios.effortlessbuilding.modifier.ModifierSerializer;
import nl.requios.effortlessbuilding.modifier.ModifierServerStorage;
import nl.requios.effortlessbuilding.modifier.ModifierSystem;
import nl.requios.effortlessbuilding.network.BreakBuildModePacket;
import nl.requios.effortlessbuilding.network.BuildModeHintC2SPacket;
import nl.requios.effortlessbuilding.network.PlaceBuildModePacket;
import nl.requios.effortlessbuilding.network.QueryAE2CountC2SPacket;
import nl.requios.effortlessbuilding.network.RedoPacket;
import nl.requios.effortlessbuilding.network.SyncAE2CountS2CPacket;
import nl.requios.effortlessbuilding.network.SyncModifiersS2CPacket;
import nl.requios.effortlessbuilding.network.SyncServerConfigS2CPacket;
import nl.requios.effortlessbuilding.network.UndoPacket;
import nl.requios.effortlessbuilding.network.UpdateModifiersC2SPacket;
import nl.requios.effortlessbuilding.network.UpdateServerConfigC2SPacket;
import nl.requios.effortlessbuilding.platform.Services;
import nl.requios.effortlessbuilding.utilities.BlockEntry;
import nl.requios.effortlessbuilding.utilities.BlockSet;
import nl.requios.effortlessbuilding.utilities.InventoryHelper;
import nl.requios.effortlessbuilding.utilities.PlacedBlockTracker;
import nl.requios.effortlessbuilding.utilities.UndoManager;

public class PacketHandler {
    public static void sendToServer(PlaceBuildModePacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToServer(BreakBuildModePacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToServer(UndoPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToServer(RedoPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToServer(UpdateModifiersC2SPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToClient(ServerPlayer player, SyncModifiersS2CPacket packet) {
        Services.NETWORK.sendToClient(player, packet);
    }

    public static void sendToServer(UpdateServerConfigC2SPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToClient(ServerPlayer player, SyncServerConfigS2CPacket packet) {
        Services.NETWORK.sendToClient(player, packet);
    }

    public static void sendToServer(QueryAE2CountC2SPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToServer(BuildModeHintC2SPacket packet) {
        Services.NETWORK.sendToServer(packet);
    }

    public static void sendToClient(ServerPlayer player, SyncAE2CountS2CPacket packet) {
        Services.NETWORK.sendToClient(player, packet);
    }

    public static void handleQueryAE2Count(QueryAE2CountC2SPacket packet, ServerPlayer player) {
        int count = AE2Integration.countOnNetwork((Player)player, packet.item());
        PacketHandler.sendToClient(player, new SyncAE2CountS2CPacket(packet.item(), count));
    }

    public static void handleSyncAE2Count(SyncAE2CountS2CPacket packet) {
        AE2Integration.setCachedCount(packet.item(), packet.count());
    }

    public static void handleBuildModeHint(ServerPlayer player) {
        BuildModeHintStorage.showIfNeeded(player);
    }

    public static void handlePlaceBuildMode(PlaceBuildModePacket packet, ServerPlayer player) {
        ServerLevel level = player.level();
        BlockSet blockSet = BuildPipeline.SERVER.runServerPipeline(packet.buildMode(), packet.firstPos(), packet.secondPos(), packet.thirdPos(), (Player)player, BuildPipeline.BuildState.PLACING, packet.fill(), packet.cubeFill(), packet.raisedEdge(), packet.circleStart(), packet.protectTileEntities());
        if (blockSet == null) {
            Constants.LOG.warn("[EffortlessBuilding] Received PlaceBuildModePacket but mode {} returned no blocks", (Object)packet.buildMode());
            return;
        }
        blockSet.sortByDistance();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack offHand = player.getItemInHand(InteractionHand.OFF_HAND);
        boolean creative = player.isCreative();
        BuildSettings.ReplaceMode replaceMode = packet.replaceMode();
        LinkedHashMap<BlockPos, UndoManager.BlockChange> undoChanges = new LinkedHashMap<BlockPos, UndoManager.BlockChange>();
        int placed = 0;
        if (held.getItem() instanceof RandomizerToolItem) {
            LinkedHashMap<Item, Integer> required = new LinkedHashMap<Item, Integer>();
            for (Map.Entry<BlockPos, BlockEntry> mapEntry : blockSet.validEntries()) {
                Item item;
                if (!BuildSettings.canPlaceAt((Level)level, mapEntry.getKey(), replaceMode, offHand) || !((item = ((BlockEntry)mapEntry.getValue()).item) instanceof BlockItem)) continue;
                required.merge(item, 1, Integer::sum);
            }
            HashMap<Item, Integer> available = new HashMap<Item, Integer>();
            for (Map.Entry entry : required.entrySet()) {
                if (creative) {
                    available.put((Item)entry.getKey(), Integer.MAX_VALUE);
                    continue;
                }
                int inventoryCount = InventoryHelper.findTotalItemsInInventory((Player)player, (Item)entry.getKey());
                int networkNeeded = Math.max(0, (Integer)entry.getValue() - inventoryCount);
                int n = InventoryHelper.supplementFromNetwork((Player)player, (Item)entry.getKey(), networkNeeded);
                available.put((Item)entry.getKey(), inventoryCount + n);
            }
            HashMap<Item, Integer> used = new HashMap<Item, Integer>();
            double d = packet.hitLocation().y - Math.floor(packet.hitLocation().y);
            for (Map.Entry<BlockPos, BlockEntry> entry : blockSet.validEntries()) {
                BlockPos pos = entry.getKey();
                BlockEntry entry2 = entry.getValue();
                Item item = entry2.item;
                if (!(item instanceof BlockItem)) continue;
                BlockItem blockItem = (BlockItem)item;
                if (!creative && used.getOrDefault(entry2.item, 0) >= available.getOrDefault(entry2.item, 0) || !BuildSettings.canPlaceAt((Level)level, pos, replaceMode, offHand)) continue;
                BlockState oldState = level.getBlockState(pos);
                if (!creative && !oldState.canBeReplaced()) {
                    ItemStack toolForDrops = ServerConfig.INSTANCE.survivalRequireTools ? InventoryHelper.findCorrectTool((Player)player, oldState) : player.getMainHandItem();
                    List drops = Block.getDrops((BlockState)oldState, (ServerLevel)level, (BlockPos)pos, (BlockEntity)level.getBlockEntity(pos), (Entity)player, (ItemInstance)toolForDrops);
                    for (ItemStack drop : drops) {
                        InventoryHelper.giveOrDropItems((Player)player, drop.getItem(), drop.getCount());
                    }
                    if (ServerConfig.INSTANCE.survivalUseDurability) {
                        InventoryHelper.damageCorrectTool((Player)player, oldState);
                    }
                }
                ItemStack placementStack = new ItemStack((ItemLike)entry2.item);
                Vec3 localHit = new Vec3(packet.hitLocation().x, (double)pos.getY() + d, packet.hitLocation().z);
                BlockHitResult serverHit = new BlockHitResult(localHit, packet.hitFace(), pos, false);
                OpenBlockPlaceContext ctx = new OpenBlockPlaceContext((Level)level, (Player)player, InteractionHand.MAIN_HAND, placementStack, serverHit);
                BlockState state = blockItem.getBlock().getStateForPlacement((BlockPlaceContext)ctx);
                if (state == null) {
                    state = blockItem.getBlock().defaultBlockState();
                }
                state = entry2.applyTransforms(state);
                level.setBlock(pos, state, 3);
                undoChanges.put(pos.immutable(), new UndoManager.BlockChange(oldState, state));
                used.merge(entry2.item, 1, Integer::sum);
                ++placed;
            }
            if (!creative) {
                for (Map.Entry<Object, BlockEntry> entry : used.entrySet()) {
                    InventoryHelper.consumeItems((Player)player, (Item)entry.getKey(), (Integer)((Object)entry.getValue()));
                }
            }
        } else {
            Item required = held.getItem();
            if (required instanceof BlockItem) {
                int available;
                boolean hasStackData;
                BlockItem blockItem = (BlockItem)required;
                heldItem = held.getItem();
                boolean bl = hasStackData = !held.getComponentsPatch().isEmpty();
                if (creative) {
                    available = Integer.MAX_VALUE;
                } else if (hasStackData) {
                    available = held.getCount();
                } else {
                    int n;
                    int n2 = InventoryHelper.findTotalItemsInInventory((Player)player, heldItem);
                    int validCount = blockSet.validEntries().size();
                    int neededFromNetwork = Math.max(0, validCount - n2);
                    boolean bl2 = false;
                    if (neededFromNetwork > 0) {
                        n = InventoryHelper.supplementFromNetwork((Player)player, heldItem, neededFromNetwork);
                    }
                    available = n2 + n;
                }
                double d = packet.hitLocation().y - Math.floor(packet.hitLocation().y);
                for (Map.Entry<BlockPos, BlockEntry> entry : blockSet.validEntries()) {
                    BlockEntry entry3;
                    BlockPos pos = entry.getKey();
                    if (!creative && placed >= available) break;
                    if (!BuildSettings.canPlaceAt((Level)level, pos, replaceMode, offHand)) continue;
                    BlockState oldState = level.getBlockState(pos);
                    if (!creative && !oldState.canBeReplaced()) {
                        ItemStack toolForDrops = ServerConfig.INSTANCE.survivalRequireTools ? InventoryHelper.findCorrectTool((Player)player, oldState) : player.getMainHandItem();
                        List drops = Block.getDrops((BlockState)oldState, (ServerLevel)level, (BlockPos)pos, (BlockEntity)level.getBlockEntity(pos), (Entity)player, (ItemInstance)toolForDrops);
                        for (ItemStack drop : drops) {
                            InventoryHelper.giveOrDropItems((Player)player, drop.getItem(), drop.getCount());
                        }
                        if (ServerConfig.INSTANCE.survivalUseDurability) {
                            InventoryHelper.damageCorrectTool((Player)player, oldState);
                        }
                    }
                    Vec3 localHit = new Vec3(packet.hitLocation().x, (double)pos.getY() + d, packet.hitLocation().z);
                    BlockHitResult serverHit = new BlockHitResult(localHit, packet.hitFace(), pos, false);
                    OpenBlockPlaceContext ctx = new OpenBlockPlaceContext((Level)level, (Player)player, InteractionHand.MAIN_HAND, held, serverHit);
                    BlockState state = blockItem.getBlock().getStateForPlacement((BlockPlaceContext)ctx);
                    if (state == null) {
                        state = blockItem.getBlock().defaultBlockState();
                    }
                    if ((entry3 = (BlockEntry)blockSet.get(pos)) != null) {
                        state = entry3.applyTransforms(state);
                    }
                    level.setBlock(pos, state, 3);
                    PacketHandler.transferBlockItemData(level, player, pos, held);
                    undoChanges.put(pos.immutable(), new UndoManager.BlockChange(oldState, state));
                    ++placed;
                }
                if (!creative && placed > 0) {
                    if (hasStackData) {
                        held.shrink(placed);
                    } else {
                        InventoryHelper.consumeItems((Player)player, heldItem, placed);
                        InventoryHelper.restockFromNetwork((Player)player);
                    }
                }
            } else {
                heldItem = held.getItem();
                if (heldItem instanceof BucketItem) {
                    BucketItem bucketItem = (BucketItem)heldItem;
                    Fluid fluid = ((BucketItemAccessor)bucketItem).effortlessbuilding$getFluid();
                    if (!fluid.isSame(Fluids.EMPTY)) {
                        BlockState fluidState = fluid.defaultFluidState().createLegacyBlock();
                        int maxPlace = creative ? Integer.MAX_VALUE : 1;
                        for (Map.Entry<BlockPos, BlockEntry> mapEntry : blockSet.validEntries()) {
                            BlockPos pos = mapEntry.getKey();
                            if (placed >= maxPlace) break;
                            if (!BuildSettings.canPlaceAt((Level)level, pos, replaceMode, offHand)) continue;
                            BlockState blockState = level.getBlockState(pos);
                            if (!creative && !blockState.canBeReplaced()) {
                                ItemStack toolForDrops = ServerConfig.INSTANCE.survivalRequireTools ? InventoryHelper.findCorrectTool((Player)player, blockState) : player.getMainHandItem();
                                List drops = Block.getDrops((BlockState)blockState, (ServerLevel)level, (BlockPos)pos, (BlockEntity)level.getBlockEntity(pos), (Entity)player, (ItemInstance)toolForDrops);
                                for (ItemStack drop : drops) {
                                    InventoryHelper.giveOrDropItems((Player)player, drop.getItem(), drop.getCount());
                                }
                                if (ServerConfig.INSTANCE.survivalUseDurability) {
                                    InventoryHelper.damageCorrectTool((Player)player, blockState);
                                }
                            }
                            level.setBlock(pos, fluidState, 3);
                            undoChanges.put(pos.immutable(), new UndoManager.BlockChange(blockState, fluidState));
                            ++placed;
                        }
                        if (!creative && placed > 0) {
                            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)Items.BUCKET));
                        }
                    }
                } else if (held.has(DataComponents.TOOL)) {
                    ServerLevel worldLevel = level;
                    for (Map.Entry<BlockPos, BlockEntry> mapEntry : blockSet.validEntries()) {
                        BlockState newState;
                        BlockPos blockPos = mapEntry.getKey();
                        BlockState oldState = level.getBlockState(blockPos);
                        Vec3 localHit = new Vec3((double)blockPos.getX() + 0.5, (double)blockPos.getY() + 1.0, (double)blockPos.getZ() + 0.5);
                        BlockHitResult blockHitResult = new BlockHitResult(localHit, packet.hitFace(), blockPos, false);
                        OpenUseOnContext useCtx = new OpenUseOnContext((Level)worldLevel, (Player)player, InteractionHand.MAIN_HAND, held, blockHitResult);
                        InteractionResult result = held.getItem().useOn((UseOnContext)useCtx);
                        if (result.consumesAction() && !oldState.equals((Object)(newState = level.getBlockState(blockPos)))) {
                            undoChanges.put(blockPos.immutable(), new UndoManager.BlockChange(oldState, newState));
                            ++placed;
                        }
                        if (!held.isEmpty()) continue;
                        break;
                    }
                } else {
                    return;
                }
            }
        }
        if (!undoChanges.isEmpty()) {
            UndoManager.recordOperation(player, (ResourceKey<Level>)level.dimension(), undoChanges);
            PlacedBlockTracker.trackAll(player.getUUID(), (ResourceKey<Level>)level.dimension(), undoChanges.keySet());
        }
    }

    private static void transferBlockItemData(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
        Item item = stack.getItem();
        if (!(item instanceof BlockItem)) {
            return;
        }
        BlockItem blockItem = (BlockItem)item;
        BlockState placedState = level.getBlockState(pos);
        if (!placedState.is((Object)blockItem.getBlock())) {
            return;
        }
        BlockItem.updateCustomBlockEntityTag((Level)level, (Player)player, (BlockPos)pos, (ItemStack)stack);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            blockEntity.applyComponentsFromItemStack(stack);
            blockEntity.setChanged();
        }
        placedState.getBlock().setPlacedBy((Level)level, pos, placedState, (LivingEntity)player, stack);
    }

    public static void handleBreakBuildMode(BreakBuildModePacket packet, ServerPlayer player) {
        boolean creative = player.isCreative();
        if (!creative && !ServerConfig.INSTANCE.survivalAllowBreaking) {
            player.sendOverlayMessage((Component)Component.translatable((String)"effortlessbuilding.message.breaking_disabled"));
            return;
        }
        ServerLevel level = player.level();
        BlockSet blockSet = BuildPipeline.SERVER.runServerPipeline(packet.buildMode(), packet.firstPos(), packet.secondPos(), packet.thirdPos(), (Player)player, BuildPipeline.BuildState.BREAKING, packet.fill(), packet.cubeFill(), packet.raisedEdge(), packet.circleStart(), packet.protectTileEntities());
        if (blockSet == null) {
            Constants.LOG.warn("[EffortlessBuilding] Received BreakBuildModePacket but mode {} returned no blocks", (Object)packet.buildMode());
            return;
        }
        LinkedHashMap<BlockPos, UndoManager.BlockChange> undoChanges = new LinkedHashMap<BlockPos, UndoManager.BlockChange>();
        BlockState airState = Blocks.AIR.defaultBlockState();
        int broken = 0;
        for (Map.Entry<BlockPos, BlockEntry> mapEntry : blockSet.validEntries()) {
            BlockPos pos = mapEntry.getKey();
            BlockState oldState = level.getBlockState(pos);
            if (oldState.isAir()) continue;
            if (!creative) {
                ItemStack toolForDrops = ServerConfig.INSTANCE.survivalRequireTools ? InventoryHelper.findCorrectTool((Player)player, oldState) : player.getMainHandItem();
                List drops = Block.getDrops((BlockState)oldState, (ServerLevel)level, (BlockPos)pos, (BlockEntity)level.getBlockEntity(pos), (Entity)player, (ItemInstance)toolForDrops);
                for (ItemStack drop : drops) {
                    InventoryHelper.giveOrDropItems((Player)player, drop.getItem(), drop.getCount());
                }
                if (ServerConfig.INSTANCE.survivalUseDurability) {
                    InventoryHelper.damageCorrectTool((Player)player, oldState);
                }
                level.setBlock(pos, airState, 3);
            } else {
                level.destroyBlock(pos, false, (Entity)player);
            }
            undoChanges.put(pos.immutable(), new UndoManager.BlockChange(oldState, airState));
            ++broken;
        }
        if (!undoChanges.isEmpty()) {
            UndoManager.recordOperation(player, (ResourceKey<Level>)level.dimension(), undoChanges);
        }
    }

    public static void handleUndo(ServerPlayer player) {
        int count = UndoManager.undo(player);
        if (count >= 0) {
            player.sendOverlayMessage((Component)Component.translatable((String)"effortlessbuilding.message.undo", (Object[])new Object[]{count}));
        } else {
            player.sendOverlayMessage((Component)Component.translatable((String)"effortlessbuilding.message.nothing_to_undo"));
        }
    }

    public static void handleRedo(ServerPlayer player) {
        int count = UndoManager.redo(player);
        if (count >= 0) {
            player.sendOverlayMessage((Component)Component.translatable((String)"effortlessbuilding.message.redo", (Object[])new Object[]{count}));
        } else {
            player.sendOverlayMessage((Component)Component.translatable((String)"effortlessbuilding.message.nothing_to_redo"));
        }
    }

    public static void handleUpdateModifiers(UpdateModifiersC2SPacket packet, ServerPlayer player) {
        List<IModifier> modifiers = ModifierSerializer.deserialize(packet.json());
        ModifierServerStorage.setModifiers(player.getUUID(), modifiers);
        ModifierServerStorage.savePlayer(player.level().getServer(), player.getUUID());
        PacketHandler.sendToClient(player, new SyncModifiersS2CPacket(ModifierServerStorage.serializePlayer(player.getUUID())));
    }

    public static void handleSyncModifiers(SyncModifiersS2CPacket packet) {
        List<IModifier> modifiers = ModifierSerializer.deserialize(packet.json());
        ModifierSystem.CLIENT.clearModifiers();
        for (IModifier m : modifiers) {
            ModifierSystem.CLIENT.addModifier(m);
        }
    }

    public static void handleUpdateServerConfig(UpdateServerConfigC2SPacket packet, ServerPlayer player) {
        player.permissions();
        if (!true) {
            player.sendSystemMessage((Component)Component.translatable((String)"effortlessbuilding.message.not_operator"));
            return;
        }
        ServerConfig incoming = ServerConfig.fromJson(packet.json());
        ServerConfig.INSTANCE.copyFrom(incoming);
        ServerConfigStorage.save(player.level().getServer());
        String json = ServerConfig.INSTANCE.toJson();
        for (ServerPlayer p : player.level().getServer().getPlayerList().getPlayers()) {
            PacketHandler.sendToClient(p, new SyncServerConfigS2CPacket(json));
        }
    }

    public static void handleSyncServerConfig(SyncServerConfigS2CPacket packet) {
        ServerConfig incoming = ServerConfig.fromJson(packet.json());
        ServerConfig.INSTANCE.copyFrom(incoming);
    }

    private static final class OpenBlockPlaceContext
    extends BlockPlaceContext {
        OpenBlockPlaceContext(Level level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
            super(level, player, hand, stack, hit);
        }
    }

    private static final class OpenUseOnContext
    extends UseOnContext {
        OpenUseOnContext(Level level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
            super(level, player, hand, stack, hit);
        }
    }
}
