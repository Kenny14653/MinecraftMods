package dev.itemgiver;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side mob spawning, build tools (with undo) and inventory tools. */
public final class ServerOps {
    private ServerOps() {}

    private static final Map<UUID, Deque<Map<BlockPos, BlockState>>> UNDO = new HashMap<>();
    private static final int UNDO_STEPS = 5;

    static void msg(ServerPlayer p, String s, ChatFormatting color) {
        p.sendSystemMessage(Component.literal("[Item Giver] " + s).withStyle(color));
    }

    // ---------- Mobs ----------

    static void spawn(ServerPlayer player, SpawnPayload p) {
        ServerConfig cfg = ServerConfig.INSTANCE;
        Identifier id;
        try { id = Identifier.parse(p.entity()); } catch (Exception e) { return; }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
        if (type == null || id.toString().equals("minecraft:player") || !type.canSummon()) {
            msg(player, "Can't spawn " + id + ".", ChatFormatting.RED);
            return;
        }
        int count = Math.max(1, Math.min(p.count(), cfg.maxSpawnCount));
        ServerLevel level = player.level();
        Vec3 base = player.position();
        if (p.where() == 1) {
            HitResult hit = player.pick(64.0, 1.0F, false);
            if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
                BlockPos at = bh.getBlockPos().relative(bh.getDirection());
                base = new Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            } else {
                base = player.getEyePosition().add(player.getLookAngle().scale(6));
            }
        }
        RandomSource rnd = level.getRandom();
        int made = 0;
        for (int i = 0; i < count; i++) {
            Entity e = type.create(level, EntitySpawnReason.COMMAND);
            if (e == null) break;
            double ox = count > 1 ? (rnd.nextDouble() - 0.5) * Math.min(6, 1 + count / 8.0) : 0;
            double oz = count > 1 ? (rnd.nextDouble() - 0.5) * Math.min(6, 1 + count / 8.0) : 0;
            e.snapTo(base.x + ox, base.y, base.z + oz, rnd.nextFloat() * 360F, 0F);
            if (e instanceof Mob m) {
                m.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), EntitySpawnReason.COMMAND, null);
                m.setPersistenceRequired();
                if ((p.flags() & SpawnPayload.BABY) != 0) m.setBaby(true);
                if ((p.flags() & SpawnPayload.NO_AI) != 0) m.setNoAi(true);
            }
            if (e instanceof LivingEntity le) {
                if ((p.flags() & SpawnPayload.HELD) != 0) {
                    le.setItemSlot(EquipmentSlot.MAINHAND, player.getMainHandItem().copy());
                    le.setItemSlot(EquipmentSlot.OFFHAND, player.getOffhandItem().copy());
                }
                if ((p.flags() & SpawnPayload.ARMOR) != 0) {
                    for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                        le.setItemSlot(s, player.getItemBySlot(s).copy());
                    }
                }
            }
            if ((p.flags() & SpawnPayload.GLOWING) != 0) e.setGlowingTag(true);
            if ((p.flags() & SpawnPayload.SILENT) != 0) e.setSilent(true);
            if ((p.flags() & SpawnPayload.INVULNERABLE) != 0) e.setInvulnerable(true);
            if (!p.name().isBlank()) {
                e.setCustomName(Component.literal(p.name().replace('&', '\u00a7')));
                e.setCustomNameVisible(true);
            }
            if (level.tryAddFreshEntityWithPassengers(e)) made++;
        }
        msg(player, "Spawned " + made + " x " + type.getDescription().getString()
                + (count < p.count() ? " (server limit is " + cfg.maxSpawnCount + ")" : ""), ChatFormatting.GREEN);
        ItemGiver.log(player, "spawned " + made + " x " + id);
    }

    // ---------- Build tools ----------

    static void build(ServerPlayer player, BuildPayload p) {
        ServerLevel level = player.level();
        if (p.shape() < 0) {
            Deque<Map<BlockPos, BlockState>> stack = UNDO.get(player.getUUID());
            if (stack == null || stack.isEmpty()) {
                msg(player, "Nothing to undo.", ChatFormatting.YELLOW);
                return;
            }
            Map<BlockPos, BlockState> old = stack.pop();
            for (Map.Entry<BlockPos, BlockState> e : old.entrySet()) level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_CLIENTS);
            msg(player, "Undid " + old.size() + " blocks (" + stack.size() + " more undo steps left).", ChatFormatting.GREEN);
            return;
        }
        BuildShape shape = BuildShape.byId(p.shape());
        long est = shape.estimate(p.a(), p.b(), p.radius(), p.height());
        int max = ServerConfig.INSTANCE.maxBuildVolume;
        if (est > max) {
            msg(player, "That's about " + est + " blocks; the limit is " + max + ". Make it smaller (or raise the limit on the Admin page).", ChatFormatting.RED);
            return;
        }
        BlockState state = Blocks.AIR.defaultBlockState();
        if (shape != BuildShape.CLEAR) {
            state = parse(player, p.block());
            if (state == null) return;
        }
        Block onlyReplace = null;
        if (shape == BuildShape.REPLACE && !p.replace().isBlank()) {
            BlockState r = parse(player, p.replace());
            if (r == null) return;
            onlyReplace = r.getBlock();
        }
        List<BlockPos> list = shape.positions(p.a(), p.b(), p.radius(), p.height());
        if (list.size() > max) {
            msg(player, "That's " + list.size() + " blocks; the limit is " + max + ".", ChatFormatting.RED);
            return;
        }
        Map<BlockPos, BlockState> undo = new LinkedHashMap<>();
        int changed = 0;
        for (BlockPos pos : list) {
            if (!level.isInWorldBounds(pos)) continue;
            BlockState cur = level.getBlockState(pos);
            if (shape == BuildShape.REPLACE) {
                if (onlyReplace != null ? !cur.is(onlyReplace) : cur.isAir()) continue;
            }
            if (cur == state) continue;
            undo.putIfAbsent(pos.immutable(), cur);
            if (level.setBlock(pos, state, Block.UPDATE_CLIENTS)) changed++;
        }
        if (!undo.isEmpty()) {
            Deque<Map<BlockPos, BlockState>> stack = UNDO.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
            stack.push(undo);
            while (stack.size() > UNDO_STEPS) stack.removeLast();
        }
        msg(player, shape.label + ": changed " + changed + " blocks. Use Undo to reverse it.", ChatFormatting.GREEN);
        ItemGiver.log(player, "build " + shape + " changed " + changed + " blocks");
    }

    private static BlockState parse(ServerPlayer player, String s) {
        try {
            return BlockStateParser.parseForBlock(player.level().registryAccess().lookupOrThrow(Registries.BLOCK), s.trim(), false).blockState();
        } catch (CommandSyntaxException e) {
            msg(player, "Unknown block \"" + s + "\": " + e.getMessage(), ChatFormatting.RED);
            return null;
        }
    }

    // ---------- Inventory tools ----------

    public static final int SORT_MAIN = 0, SORT_ALL = 1, STACK = 2, SORT_ENDER = 3, CLEAR_ALL = 4, CLEAR_HOTBAR = 5, CLEAR_MAIN = 6,
            SORT_OPEN = 7, STACK_OPEN = 8, SORT_LOOK = 9, SORT_CARRIED = 10;
    /** The sort order is sent together with the action: action + ORDER_STEP * order. */
    public static final int ORDER_STEP = 100;
    private static final double REACH = 6;

    static void inventory(ServerPlayer player, int packed) {
        if (packed < 0) return;
        int action = packed % ORDER_STEP, order = packed / ORDER_STEP;
        var inv = player.getInventory();
        switch (action) {
            case SORT_MAIN -> { Sorter.sort(Sorter.of(inv, 9, 36), true, order); msg(player, "Sorted your inventory (hotbar kept).", ChatFormatting.GREEN); }
            case SORT_ALL -> { Sorter.sort(Sorter.of(inv, 0, 36), true, order); msg(player, "Sorted your whole inventory.", ChatFormatting.GREEN); }
            case STACK -> { Sorter.sort(Sorter.of(inv, 0, 36), false, order); msg(player, "Stacked duplicate items together.", ChatFormatting.GREEN); }
            case SORT_ENDER -> sortEnder(player, order);
            case CLEAR_ALL -> { for (int i = 0; i < 36; i++) inv.setItem(i, ItemStack.EMPTY); msg(player, "Cleared your inventory (armor and offhand kept).", ChatFormatting.GREEN); }
            case CLEAR_HOTBAR -> { for (int i = 0; i < 9; i++) inv.setItem(i, ItemStack.EMPTY); msg(player, "Cleared your hotbar.", ChatFormatting.GREEN); }
            case CLEAR_MAIN -> { for (int i = 9; i < 36; i++) inv.setItem(i, ItemStack.EMPTY); msg(player, "Cleared your inventory (hotbar kept).", ChatFormatting.GREEN); }
            case SORT_OPEN -> sortOpen(player, true, order);
            case STACK_OPEN -> sortOpen(player, false, order);
            case SORT_LOOK -> sortLookedAt(player, order);
            case SORT_CARRIED -> sortCarried(player, order);
            default -> { return; }
        }
        inv.setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static void sortEnder(ServerPlayer player, int order) {
        var ec = player.getEnderChestInventory();
        Sorter.sort(Sorter.of(ec, 0, ec.getContainerSize()), true, order);
        ec.setChanged();
        bar(player, "Sorted your ender chest", ChatFormatting.GREEN);
    }

    /** Sorts whatever storage the player has open. */
    private static void sortOpen(ServerPlayer player, boolean reorder, int order) {
        if (player.isSpectator()) return;
        var menu = player.containerMenu;
        List<net.minecraft.world.inventory.Slot> slots = Sorter.storageSlots(menu, player);
        if (slots.isEmpty() || !menu.stillValid(player)) { bar(player, "This can't be sorted", ChatFormatting.YELLOW); return; }
        if (!Sorter.sort(Sorter.of(slots), reorder, order)) { bar(player, "This one only allows certain items in certain slots, so it wasn't changed", ChatFormatting.YELLOW); return; }
        bar(player, reorder ? "Sorted" : "Stacked duplicates", ChatFormatting.GREEN);
    }

    /** Sorts the chest, barrel, shulker box, chest minecart... the player is looking at, without opening it. */
    private static void sortLookedAt(ServerPlayer player, int order) {
        if (player.isSpectator()) return;
        ServerLevel level = player.level();
        HitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getHitResultOnViewVector(player,
                e -> e instanceof Container && e.isPickable(), REACH);
        Container c = null;
        if (hit instanceof net.minecraft.world.phys.EntityHitResult eh && eh.getEntity() instanceof Container ec) {
            if (ec instanceof net.minecraft.world.entity.vehicle.ContainerEntity v) v.unpackChestVehicleLootTable(player);
            c = ec;
        } else if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bh.getBlockPos();
            if (level.getBlockState(pos).is(Blocks.ENDER_CHEST)) { sortEnder(player, order); return; }
            var be = level.getBlockEntity(pos);
            if (be instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity
                    || be instanceof net.minecraft.world.level.block.entity.BrewingStandBlockEntity
                    || be instanceof net.minecraft.world.level.block.entity.CrafterBlockEntity
                    || be instanceof net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity) be = null;
            if (be instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity base && !base.canOpen(player)) {
                bar(player, "That container is locked", ChatFormatting.RED);
                return;
            }
            if (be instanceof net.minecraft.world.RandomizableContainer r) r.unpackLootTable(player);
            // Gives both halves of a double chest as one container.
            if (be instanceof Container) c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(level, pos);
        }
        if (c == null || c.getContainerSize() < Sorter.MIN_SIZE) {
            bar(player, "Look at a chest, barrel, shulker box or other storage first (or open it and press Sort)", ChatFormatting.YELLOW);
            return;
        }
        if (!Sorter.sort(Sorter.of(c, 0, c.getContainerSize()), true, order)) {
            bar(player, "This one only allows certain items in certain slots, so it wasn't changed", ChatFormatting.YELLOW);
            return;
        }
        c.setChanged();
        bar(player, "Sorted it", ChatFormatting.GREEN);
    }

    /** Sorts the insides of every shulker box and bundle the player carries. */
    private static void sortCarried(ServerPlayer player, int order) {
        var inv = player.getInventory();
        int found = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !Sorter.holdsItems(s)) continue;
            found++;
            ItemStack copy = s.copy();
            if (Sorter.sortInside(copy, order)) inv.setItem(i, copy);
        }
        if (found == 0) msg(player, "You aren't carrying a shulker box or bundle with items in it.", ChatFormatting.YELLOW);
        else msg(player, "Sorted inside " + found + (found == 1 ? " box or bundle." : " boxes and bundles."), ChatFormatting.GREEN);
    }

    /** Message above the hotbar, for things you might do many times in a row. */
    private static void bar(ServerPlayer p, String s, ChatFormatting color) {
        p.sendSystemMessage(Component.literal("[Item Giver] " + s).withStyle(color), true);
    }
}
