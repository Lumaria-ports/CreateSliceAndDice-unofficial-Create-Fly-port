package com.possible_triangle.sliceanddice.slicer;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.AllShapes;
import com.zurrtum.create.content.kinetics.base.KineticBlock;
import com.zurrtum.create.content.kinetics.simpleRelays.ICogWheel;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.items.ItemInventoryProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SlicerBlock extends KineticBlock
    implements IBE<SlicerBlockEntity>, ICogWheel, ItemInventoryProvider<SlicerBlockEntity> {

    public SlicerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<SlicerBlockEntity> getBlockEntityClass() {
        return SlicerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SlicerBlockEntity> getBlockEntityType() {
        return SliceAndDice.SLICER_ENTITY;
    }

    @Override
    public @Nullable Container getInventory(LevelAccessor world, BlockPos pos, BlockState state,
                                            SlicerBlockEntity blockEntity, @Nullable Direction context) {
        return blockEntity.inventory;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (stack.is(AllItems.WRENCH) || !stack.is(SliceAndDice.ALLOWED_TOOLS)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            withBlockEntityDo(level, pos, be -> {
                ItemStack previous = be.getHeldItem().copy();
                be.setHeldItem(stack.copy());
                player.setItemInHand(hand, previous);
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide()) {
            withBlockEntityDo(level, pos, be -> {
                player.getInventory().placeItemBackInInventory(be.getHeldItem().copy(),
                    net.minecraft.util.Prediction.SERVER_ONLY);
                be.setHeldItem(ItemStack.EMPTY);
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !BasinBlock.isBasin(level, pos.below());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entity && entity.getEntity() instanceof Player) {
            return AllShapes.CASING_14PX.get(Direction.DOWN);
        }
        return AllShapes.MECHANICAL_PROCESSOR_SHAPE;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return false;
    }

    @Override
    public float getParticleTargetRadius() {
        return 0.85f;
    }

    @Override
    public float getParticleInitialRadius() {
        return 0.75f;
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.MEDIUM;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
