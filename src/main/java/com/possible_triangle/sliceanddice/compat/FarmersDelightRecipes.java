package com.possible_triangle.sliceanddice.compat;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.zurrtum.create.AllFluids;
import com.zurrtum.create.content.fluids.transfer.EmptyingRecipe;
import com.zurrtum.create.content.kinetics.mixer.MixingRecipe;
import com.zurrtum.create.content.processing.recipe.HeatCondition;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.content.processing.recipe.SizedIngredient;
import com.zurrtum.create.foundation.fluid.FluidIngredient;
import com.zurrtum.create.foundation.fluid.FluidStackIngredient;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Cutting board recipes for the slicer, and cooking pot recipes for a heated mixer. */
final class FarmersDelightRecipes {

    private static final int BUCKET = 81000;

    private FarmersDelightRecipes() {
    }

    static void convert(Map<ResourceKey<Recipe<?>>, Recipe<?>> recipes, BiConsumer<String, Recipe<?>> add) {
        List<EmptyingRecipe> emptying = recipes.values().stream()
            .filter(EmptyingRecipe.class::isInstance).map(EmptyingRecipe.class::cast).toList();

        recipes.forEach((key, recipe) -> {
            Identifier id = key.identifier();
            if (id.getPath().endsWith("_manual_only")) {
                return;
            }
            String source = id.getNamespace() + "/" + id.getPath();
            if (recipe instanceof CuttingBoardRecipe cutting) {
                add.accept("slicing/" + source, slicing(cutting));
            } else if (recipe instanceof CookingPotRecipe cooking && SliceAndDice.CONFIG.basinCooking()) {
                mixing(cooking, emptying, "cooking/" + source, add);
            }
        });
    }

    private static SlicingRecipe slicing(CuttingBoardRecipe recipe) {
        List<ProcessingOutput> results = recipe.getRollableResults().stream()
            .limit(4)
            .map(result -> output(result.stack(), result.chance()))
            .toList();
        return new SlicingRecipe(results, recipe.getInput(), recipe.getTool());
    }

    private static ProcessingOutput output(ItemStackTemplate stack, float chance) {
        return new ProcessingOutput(stack.typeHolder(), stack.count(), stack.components(), chance);
    }

    private static void mixing(CookingPotRecipe recipe, List<EmptyingRecipe> emptying, String path,
                               BiConsumer<String, Recipe<?>> add) {
        List<Ingredient> ingredients = new ArrayList<>(recipe.input());
        ItemStackTemplate container = recipe.container();
        if (container != null) {
            ingredients.add(Ingredient.of(container.typeHolder().value()));
        }

        add.accept(path + "_0", mixer(recipe, ingredients, List.of()));

        if (!SliceAndDice.CONFIG.replaceFluidContainers()) {
            return;
        }
        // A second version taking the fluid from a tank instead of the bucket or bottle
        List<Ingredient> solids = new ArrayList<>();
        Map<Fluid, FluidStackIngredient> fluids = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            FluidStackIngredient fluid = fluidFor(ingredient, emptying);
            if (fluid == null) {
                solids.add(ingredient);
            } else {
                fluids.merge(fluid.fluid(), fluid, (a, b) ->
                    new FluidStackIngredient(a.fluid(), a.components(), a.amount() + b.amount()));
            }
        }
        if (!fluids.isEmpty() && fluids.size() <= 2) {
            add.accept(path + "_1", mixer(recipe, solids, List.copyOf(fluids.values())));
        }
    }

    private static FluidStackIngredient fluidFor(Ingredient ingredient, List<EmptyingRecipe> emptying) {
        if (ingredient.test(new ItemStack(Items.WATER_BUCKET))) {
            return new FluidStackIngredient(Fluids.WATER, DataComponentPatch.EMPTY, BUCKET);
        }
        if (ingredient.test(new ItemStack(Items.MILK_BUCKET))) {
            return new FluidStackIngredient(AllFluids.MILK, DataComponentPatch.EMPTY, BUCKET);
        }
        for (EmptyingRecipe recipe : emptying) {
            boolean matches = recipe.ingredient().items()
                .anyMatch(item -> ingredient.test(new ItemStack((Item) item.value())));
            if (matches) {
                var fluid = recipe.fluidResult();
                return new FluidStackIngredient(fluid.getFluid(), fluid.getComponentChanges(), fluid.getAmount());
            }
        }
        return null;
    }

    private static MixingRecipe mixer(CookingPotRecipe recipe, List<Ingredient> solids,
                                      List<? extends FluidIngredient> fluids) {
        return new MixingRecipe(
            recipe.getCookTime(),
            List.of(output(recipe.result(), 1)),
            List.of(),
            HeatCondition.HEATED,
            List.copyOf(fluids),
            solids.stream().map(ingredient -> new SizedIngredient(ingredient, 1)).toList()
        );
    }
}
