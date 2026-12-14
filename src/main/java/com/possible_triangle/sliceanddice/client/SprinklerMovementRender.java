package com.possible_triangle.sliceanddice.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.possible_triangle.sliceanddice.sprinkler.Spray;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlock;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerType;
import com.zurrtum.create.client.api.behaviour.movement.MovementRenderBehaviour;
import com.zurrtum.create.client.api.behaviour.movement.MovementRenderState;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.virtualWorld.VirtualRenderWorld;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/** The block itself is drawn with the contraption; this adds the head of a floor sprinkler. */
public class SprinklerMovementRender implements MovementRenderBehaviour {

    @Override
    public @Nullable MovementRenderState getRenderState(Vec3 camera, Font font, MovementContext context,
                                                        VirtualRenderWorld world, PoseStack.Pose transform,
                                                        Matrix4f worldMatrix) {
        if (context.state.getValue(SprinklerBlock.TYPE) != SprinklerType.FLOOR) {
            return null;
        }
        boolean active = context.temporaryData instanceof Spray spray && !spray.sprayed.isEmpty();
        float angle = active ? (AnimationTickHolder.getRenderTime() * 15) % 360 : 0;
        SuperByteBuffer head = CachedBuffers.partial(SliceAndDiceClient.FLOOR_SPRINKLER_HEAD, context.state)
            .transform(transform).translate(context.localPos);
        SuperByteBufferRenderState state = head.rotateYCentered(Mth.DEG_TO_RAD * angle)
            .light(LightCoordsUtil.getLightCoords(world, context.localPos))
            .useLevelLight(context.world, worldMatrix).extractRenderState();
        return new State(state);
    }

    private record State(SuperByteBufferRenderState head) implements MovementRenderState {
        @Override
        public void submit(PoseStack matrices, SubmitNodeCollector queue) {
            head.submit(matrices, queue);
        }
    }
}
