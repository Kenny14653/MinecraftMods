package dev.itemgiver;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** An item that places a block that normally has no item, like an end portal or a lava source. */
public class BlockPlacerItem extends Item {
    public BlockPlacerItem(Properties properties) {
        super(properties);
    }

    public static Block blockOf(ItemStack stack) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (data == null) return null;
        String id = data.getString(0);
        if (id == null || id.isEmpty()) return null;
        try {
            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
            return block == Blocks.AIR ? null : block;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        Block block = blockOf(stack);
        if (block == null) return super.getName(stack);
        return Component.empty().append(block.getName()).append(" (Block)");
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        ItemStack stack = ctx.getItemInHand();
        Block block = blockOf(stack);
        if (block == null) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!level.getBlockState(pos).canBeReplaced()) {
            pos = pos.relative(ctx.getClickedFace());
        }
        if (!level.getBlockState(pos).canBeReplaced()) return InteractionResult.FAIL;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        BlockState state = block.defaultBlockState();
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        Player player = ctx.getPlayer();
        if (player == null || !player.hasInfiniteMaterials()) stack.shrink(1);
        return InteractionResult.SUCCESS_SERVER;
    }
}
