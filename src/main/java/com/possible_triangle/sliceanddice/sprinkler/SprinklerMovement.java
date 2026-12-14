package com.possible_triangle.sliceanddice.sprinkler;

import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.server.level.ServerLevel;

/** Sprinklers on contraptions draw from the contraption's tanks. */
public class SprinklerMovement extends MovementBehaviour {

    private static Spray spray(MovementContext context) {
        if (!(context.temporaryData instanceof Spray)) {
            context.temporaryData = new Spray(80);
        }
        return (Spray) context.temporaryData;
    }

    @Override
    public void tick(MovementContext context) {
        if (context.position == null) {
            return;
        }
        SprinklerType type = context.state.getValue(SprinklerBlock.TYPE);
        var tanks = context.contraption.getStorage().getFluids();
        if (context.world instanceof ServerLevel level) {
            spray(context).tick(level, context.position, type, tanks);
            return;
        }
        Spray spray = spray(context);
        spray.sprayed = Spray.peek(tanks);
        spray.particles(context.world, context.position, type);
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }
}
