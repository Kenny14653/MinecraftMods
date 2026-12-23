/*
 * Decompiled with CFR 0.152.
 */
package dev.netherrackfurnace;

import com.mojang.serialization.MapCodec;
import dev.netherrackfurnace.NetherrackFurnace;
import dev.netherrackfurnace.NetherrackFurnaceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class NetherrackFurnaceBlock
extends AbstractFurnaceBlock {
    public static final MapCodec<NetherrackFurnaceBlock> CODEC = NetherrackFurnaceBlock.simpleCodec(NetherrackFurnaceBlock::new);

    public NetherrackFurnaceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    protected MapCodec<? extends AbstractFurnaceBlock> codec() {
        return CODEC;
    }

    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new NetherrackFurnaceBlockEntity(blockPos, blockState);
    }

    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> blockEntityType) {
        if (!(level instanceof ServerLevel)) {
            return null;
        }
        return NetherrackFurnaceBlock.createTickerHelper(blockEntityType, NetherrackFurnace.BLOCK_ENTITY, NetherrackFurnaceBlockEntity::serverTick);
    }

    protected void openContainer(Level level, BlockPos blockPos, Player player) {
        BlockEntity blockEntity = level.getBlockEntity(blockPos);
        if (blockEntity instanceof NetherrackFurnaceBlockEntity) {
            NetherrackFurnaceBlockEntity netherrackFurnaceBlockEntity = (NetherrackFurnaceBlockEntity)blockEntity;
            player.openMenu((MenuProvider)netherrackFurnaceBlockEntity);
        }
    }

    public void animateTick(BlockState blockState, Level level, BlockPos blockPos, RandomSource randomSource) {
        if (!((Boolean)blockState.getValue((Property)LIT)).booleanValue()) {
            return;
        }
        double d = (double)blockPos.getX() + 0.5;
        double d2 = blockPos.getY();
        double d3 = (double)blockPos.getZ() + 0.5;
        if (randomSource.nextDouble() < 0.1) {
            level.playLocalSound(d, d2, d3, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0f, 1.0f, false);
        }
        Direction direction = (Direction)blockState.getValue((Property)FACING);
        Direction.Axis axis = direction.getAxis();
        double d4 = randomSource.nextDouble() * 0.6 - 0.3;
        double d5 = axis == Direction.Axis.X ? (double)direction.getStepX() * 0.52 : d4;
        double d6 = randomSource.nextDouble() * 6.0 / 16.0;
        double d7 = axis == Direction.Axis.Z ? (double)direction.getStepZ() * 0.52 : d4;
        level.addParticle((ParticleOptions)ParticleTypes.SMOKE, d + d5, d2 + d6, d3 + d7, 0.0, 0.0, 0.0);
        level.addParticle((ParticleOptions)ParticleTypes.FLAME, d + d5, d2 + d6, d3 + d7, 0.0, 0.0, 0.0);
    }
}

