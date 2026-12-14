package com.possible_triangle.sliceanddice.sprinkler;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** What a sprinkled fluid does. Other mods can add their own with {@link #register}. */
public interface SprinkleAction {

    Map<Identifier, MapCodec<? extends SprinkleAction>> TYPES = new HashMap<>();

    Codec<SprinkleAction> CODEC = Identifier.CODEC.dispatch(SprinkleAction::type, TYPES::get);

    static void register(Identifier id, MapCodec<? extends SprinkleAction> codec) {
        TYPES.put(id, codec);
    }

    Identifier type();

    /** Called each time the sprinkler draws fluid. */
    default void consume(Area area) {
    }

    /** Called every tick while the sprinkler is spraying. */
    default void tick(Area area) {
    }
}
