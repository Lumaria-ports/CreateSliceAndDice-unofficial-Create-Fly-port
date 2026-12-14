package com.possible_triangle.sliceanddice.client.jei;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.jei.category.SequencedAssemblyCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.common.Internal;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public class SliceAndDiceJei implements IModPlugin {

    @SuppressWarnings("unchecked")
    public static final IRecipeType<RecipeHolder<SlicingRecipe>> SLICING = (IRecipeType<RecipeHolder<SlicingRecipe>>)
        (IRecipeType<?>) IRecipeType.create(SliceAndDice.id("slicing"), RecipeHolder.class);

    @Override
    public Identifier getPluginUid() {
        return SliceAndDice.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new SlicingCategory());
        SequencedAssemblyCategory.registerRenderer(SliceAndDice.SLICING_TYPE, new SlicingStep());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(SLICING,
            Internal.getClientSyncedRecipes().byType(SliceAndDice.SLICING_TYPE).stream().toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(SLICING, SliceAndDice.SLICER_ITEM);
        registration.addCraftingStation(SLICING, AllItems.BASIN);
    }
}
