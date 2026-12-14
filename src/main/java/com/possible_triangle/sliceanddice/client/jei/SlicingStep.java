package com.possible_triangle.sliceanddice.client.jei;

import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.zurrtum.create.client.compat.jei.category.SequencedAssemblyCategory.SequencedRenderer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;

/** A slicing step of a sequenced assembly shows its tool. */
class SlicingStep extends SequencedRenderer<SlicingRecipe> {

    @Override
    public IRecipeSlotBuilder addSlot(IRecipeLayoutBuilder builder, int x, int y, SlicingRecipe recipe) {
        IRecipeSlotBuilder slot = builder.addInputSlot(x, y);
        slot.add(recipe.tool());
        return slot;
    }
}
