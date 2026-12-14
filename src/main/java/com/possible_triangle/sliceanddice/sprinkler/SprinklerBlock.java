package com.possible_triangle.sliceanddice.sprinkler;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.blockEntity.ComparatorUtil;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SprinklerBlock extends Block
    implements IWrenchable, IBE<SprinklerBlockEntity>, FluidInventoryProvider<SprinklerBlockEntity> {

    public static final EnumProperty<SprinklerType> TYPE = EnumProperty.create("type", SprinklerType.class);

    private static final VoxelShape CEILING_SHAPE = box(2, 10, 2, 14, 16, 14);
    private static final VoxelShape FLOOR_SHAPE = Shapes.or(box(3, 0, 3, 13, 13, 13), box(1, 8, 1, 15, 13, 15));

    public SprinklerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TYPE, SprinklerType.CEILING));
    }

    @Override
    public Class<SprinklerBlockEntity> getBlockEntityClass() {
        return SprinklerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SprinklerBlockEntity> getBlockEntityType() {
        return SliceAndDice.SPRINKLER_ENTITY;
    }

    @Override
    public @Nullable FluidInventory getFluidInventory(LevelAccessor world, BlockPos pos, BlockState state,
                                                      SprinklerBlockEntity blockEntity, @Nullable Direction side) {
        return side == null || side == state.getValue(TYPE).input ? blockEntity.tank.getCapability() : null;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TYPE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TYPE) == SprinklerType.FLOOR ? FLOOR_SHAPE : CEILING_SHAPE;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return ComparatorUtil.levelOfSmartFluidTank(level, pos);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            context.getLevel().setBlockAndUpdate(context.getClickedPos(), state.cycle(TYPE));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(state.getValue(TYPE) == SprinklerType.FLOOR
            ? SliceAndDice.FLOOR_SPRINKLER_ITEM : SliceAndDice.SPRINKLER_ITEM);
    }
}
