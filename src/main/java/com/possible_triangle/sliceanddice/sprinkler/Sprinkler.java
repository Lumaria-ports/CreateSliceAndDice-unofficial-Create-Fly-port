package com.possible_triangle.sliceanddice.sprinkler;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** One entry of the {@code sliceanddice:sprinkler} data pack registry. */
public record Sprinkler(HolderSet<Fluid> fluid, int rangeBonus, SprinkleAction action) {

    public static final Codec<Sprinkler> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        RegistryCodecs.holderSet(Registries.FLUID).fieldOf("fluid").forGetter(Sprinkler::fluid),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("rangeBonus", 0).forGetter(Sprinkler::rangeBonus),
        SprinkleAction.CODEC.fieldOf("action").forGetter(Sprinkler::action)
    ).apply(instance, Sprinkler::new));

    public static List<Sprinkler> matching(RegistryAccess registries, FluidStack fluid) {
        return registries.lookupOrThrow(SliceAndDice.SPRINKLERS).stream()
            .filter(sprinkler -> sprinkler.fluid().stream().anyMatch(holder -> fluid.isOf(holder.value())))
            .toList();
    }
}
