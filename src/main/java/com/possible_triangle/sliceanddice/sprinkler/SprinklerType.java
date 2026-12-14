package com.possible_triangle.sliceanddice.sprinkler;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum SprinklerType implements StringRepresentable {
    CEILING(Direction.UP),
    FLOOR(Direction.DOWN);

    /** The side the pipe connects to. */
    public final Direction input;

    SprinklerType(Direction input) {
        this.input = input;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
