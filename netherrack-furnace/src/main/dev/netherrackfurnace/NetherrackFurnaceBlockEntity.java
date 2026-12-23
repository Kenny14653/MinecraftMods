/*
 * Decompiled with CFR 0.152.
 */
package dev.netherrackfurnace;

import dev.netherrackfurnace.NetherrackFurnace;
import dev.netherrackfurnace.NetherrackFurnaceMenu;
import dev.netherrackfurnace.SmeltingTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class NetherrackFurnaceBlockEntity
extends BaseContainerBlockEntity
implements WorldlyContainer {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int COOK_TIME = 118;
    private static final int[] SLOTS_UP = new int[]{0};
    private static final int[] SLOTS_DOWN = new int[]{2};
    private static final int[] SLOTS_SIDE = new int[]{1};
    private NonNullList<ItemStack> items = NonNullList.withSize((int)3, ItemStack.EMPTY);
    private int cookProgress;
    private boolean primed;
    private boolean burning;
    private final ContainerData dataAccess = new ContainerData(){

        public int get(int n) {
            return switch (n) {
                case 0 -> {
                    if (NetherrackFurnaceBlockEntity.this.burning) {
                        yield 1;
                    }
                    yield 0;
                }
                case 1 -> 1;
                case 2 -> NetherrackFurnaceBlockEntity.this.cookProgress;
                case 3 -> 118;
                default -> 0;
            };
        }

        public void set(int n, int n2) {
        }

        public int getCount() {
            return 4;
        }
    };

    public NetherrackFurnaceBlockEntity(BlockPos blockPos, BlockState blockState) {
        super(NetherrackFurnace.BLOCK_ENTITY, blockPos, blockState);
    }

    public static void serverTick(Level level, BlockPos blockPos, BlockState blockState, NetherrackFurnaceBlockEntity netherrackFurnaceBlockEntity) {
        boolean bl;
        boolean bl2;
        boolean bl3 = false;
        ItemStack itemStack = (ItemStack)netherrackFurnaceBlockEntity.items.get(0);
        ItemStack itemStack2 = (ItemStack)netherrackFurnaceBlockEntity.items.get(1);
        ItemStack itemStack3 = (ItemStack)netherrackFurnaceBlockEntity.items.get(2);
        Item item = SmeltingTable.resultFor(itemStack);
        boolean bl4 = bl2 = item != null && netherrackFurnaceBlockEntity.canAccept(itemStack3, item);
        if (!netherrackFurnaceBlockEntity.primed && bl2 && !itemStack2.isEmpty() && level.fuelValues().isFuel(itemStack2)) {
            netherrackFurnaceBlockEntity.primed = true;
            bl3 = true;
        }
        boolean bl5 = bl = bl2 && netherrackFurnaceBlockEntity.primed;
        if (bl) {
            ++netherrackFurnaceBlockEntity.cookProgress;
            bl3 = true;
            if (netherrackFurnaceBlockEntity.cookProgress >= 118) {
                netherrackFurnaceBlockEntity.cookProgress = 0;
                itemStack.shrink(1);
                if (itemStack.isEmpty()) {
                    netherrackFurnaceBlockEntity.items.set(0, ItemStack.EMPTY);
                }
                if (itemStack3.isEmpty()) {
                    netherrackFurnaceBlockEntity.items.set(2, new ItemStack((ItemLike)item));
                } else {
                    itemStack3.grow(1);
                }
            }
        } else if (netherrackFurnaceBlockEntity.cookProgress != 0) {
            netherrackFurnaceBlockEntity.cookProgress = 0;
            bl3 = true;
        }
        if ((Boolean)blockState.getValue((Property)BlockStateProperties.LIT) != bl) {
            blockState = (BlockState)blockState.setValue((Property)BlockStateProperties.LIT, (Comparable)Boolean.valueOf(bl));
            level.setBlock(blockPos, blockState, 3);
            bl3 = true;
        }
        if (netherrackFurnaceBlockEntity.burning != bl) {
            netherrackFurnaceBlockEntity.burning = bl;
            bl3 = true;
        }
        if (bl3) {
            NetherrackFurnaceBlockEntity.setChanged((Level)level, (BlockPos)blockPos, (BlockState)blockState);
        }
    }

    private boolean canAccept(ItemStack itemStack, Item item) {
        return itemStack.isEmpty() || itemStack.is(item) && itemStack.getCount() < itemStack.getMaxStackSize();
    }

    protected Component getDefaultName() {
        return Component.translatable((String)"block.netherrack_furnace.netherrack_furnace");
    }

    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    protected void setItems(NonNullList<ItemStack> nonNullList) {
        this.items = nonNullList;
    }

    public int getContainerSize() {
        return this.items.size();
    }

    protected AbstractContainerMenu createMenu(int n, Inventory inventory) {
        return new NetherrackFurnaceMenu(n, inventory, (Container)this, this.dataAccess);
    }

    public void setItem(int n, ItemStack itemStack) {
        boolean bl = n == 0 && !itemStack.isEmpty() && ItemStack.isSameItemSameComponents((ItemStack)((ItemStack)this.items.get(n)), (ItemStack)itemStack);
        super.setItem(n, itemStack);
        if (n == 0 && !bl) {
            this.cookProgress = 0;
            this.setChanged();
        }
    }

    public boolean canPlaceItem(int n, ItemStack itemStack) {
        return switch (n) {
            case 2 -> false;
            case 1 -> {
                if (this.level != null && this.level.fuelValues().isFuel(itemStack)) {
                    yield true;
                }
                yield false;
            }
            default -> true;
        };
    }

    public int[] getSlotsForFace(Direction direction) {
        return switch (direction) {
            case Direction.UP -> SLOTS_UP;
            case Direction.DOWN -> SLOTS_DOWN;
            default -> SLOTS_SIDE;
        };
    }

    public boolean canPlaceItemThroughFace(int n, ItemStack itemStack, Direction direction) {
        return this.canPlaceItem(n, itemStack);
    }

    public boolean canTakeItemThroughFace(int n, ItemStack itemStack, Direction direction) {
        return n == 2;
    }

    protected void loadAdditional(ValueInput valueInput) {
        super.loadAdditional(valueInput);
        this.items = NonNullList.withSize((int)3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems((ValueInput)valueInput, this.items);
        this.cookProgress = valueInput.getIntOr("CookProgress", 0);
        this.primed = valueInput.getBooleanOr("Primed", false);
    }

    protected void saveAdditional(ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        ContainerHelper.saveAllItems((ValueOutput)valueOutput, this.items);
        valueOutput.putInt("CookProgress", this.cookProgress);
        valueOutput.putBoolean("Primed", this.primed);
    }

    public void preRemoveSideEffects(BlockPos blockPos, BlockState blockState) {
        int n = ((ItemStack)this.items.get(2)).getCount();
        super.preRemoveSideEffects(blockPos, blockState);
        Level level = this.level;
        if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            if (n >= 2) {
                ExperienceOrb.award((ServerLevel)serverLevel, (Vec3)Vec3.atCenterOf((Vec3i)blockPos), (int)Math.min(8, n / 2));
            }
        }
    }
}

