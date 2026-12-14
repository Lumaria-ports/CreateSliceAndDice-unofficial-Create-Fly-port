package com.possible_triangle.sliceanddice.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.foundation.recipe.CreateSingleStackRollableRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

/** Cutting one item with the tool held by the slicer. */
public record SlicingRecipe(List<ProcessingOutput> results, Ingredient ingredient, Ingredient tool)
    implements CreateSingleStackRollableRecipe {

    public static final MapCodec<SlicingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ProcessingOutput.CODEC.listOf(1, 4).fieldOf("results").forGetter(SlicingRecipe::results),
        Ingredient.CODEC.fieldOf("ingredient").forGetter(SlicingRecipe::ingredient),
        Ingredient.CODEC.fieldOf("tool").forGetter(SlicingRecipe::tool)
    ).apply(instance, SlicingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlicingRecipe> STREAM_CODEC = StreamCodec.composite(
        ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), SlicingRecipe::results,
        Ingredient.CONTENTS_STREAM_CODEC, SlicingRecipe::ingredient,
        Ingredient.CONTENTS_STREAM_CODEC, SlicingRecipe::tool,
        SlicingRecipe::new
    );

    public boolean fits(ItemStack input, ItemStack held) {
        return ingredient.test(input) && tool.test(held);
    }

    @Override
    public RecipeSerializer<SlicingRecipe> getSerializer() {
        return SliceAndDice.SLICING_SERIALIZER;
    }

    @Override
    public RecipeType<SlicingRecipe> getType() {
        return SliceAndDice.SLICING_TYPE;
    }
}
