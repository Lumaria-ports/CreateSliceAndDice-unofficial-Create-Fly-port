package com.possible_triangle.sliceanddice.slicer;

import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.zurrtum.create.AllRecipeSerializers;
import com.zurrtum.create.AllRecipeTypes;
import com.zurrtum.create.content.kinetics.mixer.MixingRecipe;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.content.processing.basin.BasinRecipe;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.content.processing.recipe.SizedIngredient;
import com.zurrtum.create.foundation.fluid.FluidIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** A slicing recipe seen as a basin recipe. It is never registered. */
record SlicingInBasin(SlicingRecipe slicing) implements BasinRecipe {

    @Override
    public int getIngredientSize() {
        return 1;
    }

    @Override
    public List<SizedIngredient> ingredients() {
        return List.of(new SizedIngredient(slicing.ingredient(), 1));
    }

    @Override
    public List<FluidIngredient> fluidIngredients() {
        return List.of();
    }

    @Override
    public boolean matches(BasinInput input, Level level) {
        var filter = input.filter();
        if (filter == null || !filter.test(slicing.results().getFirst().create())) {
            return false;
        }
        List<ItemStack> outputs = BasinRecipe.tryCraft(input, ingredients());
        if (outputs == null) {
            return false;
        }
        ProcessingOutput.rollOutput(input.random(), slicing.results(), outputs::add);
        return input.acceptOutputs(outputs, List.of(), true);
    }

    @Override
    public boolean apply(BasinInput input) {
        Deque<Runnable> changes = new ArrayDeque<>();
        List<ItemStack> outputs = BasinRecipe.prepareCraft(input, ingredients(), changes);
        if (outputs == null) {
            return false;
        }
        ProcessingOutput.rollOutput(input.random(), slicing.results(), outputs::add);
        if (!input.acceptOutputs(outputs, List.of(), true)) {
            return false;
        }
        changes.forEach(Runnable::run);
        return input.acceptOutputs(outputs, List.of(), false);
    }

    @Override
    public RecipeSerializer<MixingRecipe> getSerializer() {
        return AllRecipeSerializers.MIXING;
    }

    @Override
    public RecipeType<MixingRecipe> getType() {
        return AllRecipeTypes.MIXING;
    }
}
