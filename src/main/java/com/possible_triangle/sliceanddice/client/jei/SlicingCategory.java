package com.possible_triangle.sliceanddice.client.jei;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.zurrtum.create.client.compat.jei.CreateCategory;
import com.zurrtum.create.client.compat.jei.renderer.TwoIconRenderer;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class SlicingCategory extends CreateCategory<RecipeHolder<SlicingRecipe>> {

    @Override
    public IRecipeType<RecipeHolder<SlicingRecipe>> getRecipeType() {
        return SliceAndDiceJei.SLICING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("sliceanddice.recipe.slicer");
    }

    @Override
    public IDrawable getIcon() {
        return new TwoIconRenderer(SliceAndDice.SLICER_ITEM, Items.IRON_AXE);
    }

    @Override
    public int getHeight() {
        return 70;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<SlicingRecipe> entry, IFocusGroup focuses) {
        SlicingRecipe recipe = entry.value();
        builder.addInputSlot(15, 51).setBackground(SLOT, -1, -1).add(recipe.ingredient());
        builder.addInputSlot(34, 51).setBackground(SLOT, -1, -1).add(recipe.tool());
        List<ProcessingOutput> results = recipe.results();
        for (int i = 0; i < results.size(); i++) {
            addChanceSlot(builder, 131 + 19 * (i % 2), 51 - 19 * (i / 2), results.get(i));
        }
    }

    @Override
    public void draw(RecipeHolder<SlicingRecipe> entry, IRecipeSlotsView slots, GuiGraphicsExtractor graphics,
                     double mouseX, double mouseY) {
        AllGuiTextures.JEI_SHADOW.render(graphics, 61, 41);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 54, 54);
        graphics.item(new ItemStack(SliceAndDice.SLICER_ITEM), 79, 26);
    }
}
