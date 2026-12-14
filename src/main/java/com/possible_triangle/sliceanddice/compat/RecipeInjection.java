package com.possible_triangle.sliceanddice.compat;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.mixin.HolderReferenceInvoker;
import com.possible_triangle.sliceanddice.mixin.RecipeManagerAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/** Adds the recipes converted from other mods' once data packs have loaded. */
public final class RecipeInjection {

    private RecipeInjection() {
    }

    public static void inject(RecipeManager manager) {
        if (!FabricLoader.getInstance().isModLoaded("farmersdelight")) {
            return;
        }
        Map<ResourceKey<Recipe<?>>, Recipe<?>> recipes = new LinkedHashMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            recipes.put(holder.id(), holder.value());
        }
        int before = recipes.size();

        Map<ResourceKey<Recipe<?>>, Recipe<?>> added = new LinkedHashMap<>();
        BiConsumer<String, Recipe<?>> add = (path, recipe) ->
            added.put(ResourceKey.create(Registries.RECIPE, SliceAndDice.id(path)), recipe);
        FarmersDelightRecipes.convert(recipes, add);
        recipes.putAll(added);

        ((RecipeManagerAccessor) manager).sliceanddice$setRecipes(map(recipes));
        SliceAndDice.LOGGER.info("Added {} recipes converted from Farmer's Delight", recipes.size() - before);
    }

    /** Built through {@link RecipeMap#create}, so that other mods' hooks on it still run. */
    @SuppressWarnings("unchecked")
    private static RecipeMap map(Map<ResourceKey<Recipe<?>>, Recipe<?>> recipes) {
        HolderOwner<Recipe<?>> owner = new HolderOwner<>() {
        };
        Map<ResourceKey<Recipe<?>>, Holder.Reference<Recipe<?>>> references = new LinkedHashMap<>();
        recipes.forEach((key, value) -> {
            Holder.Reference<Recipe<?>> reference = Holder.Reference.createStandAlone(owner, key);
            ((HolderReferenceInvoker<Recipe<?>>) (Object) reference).sliceanddice$bindValue(value);
            references.put(key, reference);
        });
        List<Holder.Reference<Recipe<?>>> elements = new ArrayList<>(references.values());
        return RecipeMap.create(new HolderLookup<Recipe<?>>() {
            @Override
            public Stream<Holder.Reference<Recipe<?>>> listElements() {
                return elements.stream();
            }

            @Override
            public Stream<HolderSet.Named<Recipe<?>>> listTags() {
                return Stream.empty();
            }

            @Override
            public Optional<Holder.Reference<Recipe<?>>> get(ResourceKey<Recipe<?>> key) {
                return Optional.ofNullable(references.get(key));
            }

            @Override
            public Optional<HolderSet.Named<Recipe<?>>> get(TagKey<Recipe<?>> tag) {
                return Optional.empty();
            }
        });
    }
}
