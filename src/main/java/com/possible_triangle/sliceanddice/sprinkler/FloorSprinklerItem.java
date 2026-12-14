package com.possible_triangle.sliceanddice.sprinkler;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** A second item for the sprinkler block that places it standing on the floor. */
public class FloorSprinklerItem extends BlockItem {

    public FloorSprinklerItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void registerBlocks(Map<Block, Item> map, Item item) {
        // The block already maps to the ceiling sprinkler's item
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(SprinklerBlock.TYPE, SprinklerType.FLOOR);
    }
}
