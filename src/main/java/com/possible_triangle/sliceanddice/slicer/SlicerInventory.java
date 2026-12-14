package com.possible_triangle.sliceanddice.slicer;

import com.possible_triangle.sliceanddice.SliceAndDice;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The one tool slot, for arms, funnels and hoppers. */
public class SlicerInventory implements Container {

    private final SlicerBlockEntity slicer;

    SlicerInventory(SlicerBlockEntity slicer) {
        this.slicer = slicer;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return slicer.getHeldItem().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? slicer.getHeldItem() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return removeItemNoUpdate(slot);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack held = getItem(slot);
        if (!held.isEmpty()) {
            slicer.setHeldItem(ItemStack.EMPTY);
        }
        return held;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            slicer.setHeldItem(stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && slicer.getHeldItem().isEmpty() && stack.is(SliceAndDice.ALLOWED_TOOLS);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        slicer.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        slicer.setHeldItem(ItemStack.EMPTY);
    }
}
