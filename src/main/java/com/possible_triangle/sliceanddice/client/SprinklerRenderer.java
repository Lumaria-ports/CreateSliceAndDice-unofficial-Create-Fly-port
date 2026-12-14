package com.possible_triangle.sliceanddice.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlockEntity;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerType;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The fluid seen in a ceiling sprinkler, and the spinning head of a floor one. */
public class SprinklerRenderer implements BlockEntityRenderer<SprinklerBlockEntity, SprinklerRenderer.State> {

    private final FluidStateModelSet fluidModels;

    public SprinklerRenderer(BlockEntityRendererProvider.Context context) {
        fluidModels = context.blockModelResolver().modelManager.getFluidStateModelSet();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SprinklerBlockEntity be, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(be, state, crumbling);
        state.fluid = null;
        state.head = null;
        if (be.type() == SprinklerType.FLOOR) {
            state.angle = be.spray.active() ? (AnimationTickHolder.getRenderTime(level) * 15) % 360 : 0;
            state.head = CachedBuffers.partial(SliceAndDiceClient.FLOOR_SPRINKLER_HEAD, state.blockState)
                .cardinalLighting(SmartBlockEntityRenderer.getCardinalLighting(level))
                .light(state.lightCoords).extractRenderState();
            return;
        }
        FluidStack fluid = be.tank.getPrimaryTank().getRenderedFluid();
        if (!fluid.isEmpty()) {
            state.fluid = FluidRenderHelper.extractFluidRenderState(
                level instanceof BlockAndTintGetter tinted ? tinted : null, state.blockPos, fluidModels,
                fluid.getFluid(), fluid.getComponentChanges(),
                4 / 16f, 11 / 16f, 4 / 16f, 12 / 16f, 12 / 16f, 12 / 16f,
                state.lightCoords, true, false);
        }
    }

    @Override
    public void submit(State state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
        if (state.fluid != null) {
            state.fluid.submit(matrices, queue);
        }
        if (state.head != null) {
            matrices.pushPose();
            matrices.rotateCentered(Axis.YP, Mth.DEG_TO_RAD * state.angle);
            state.head.submit(matrices, queue);
            matrices.popPose();
        }
    }

    public static class State extends BlockEntityRenderState {
        FluidRenderHelper.@Nullable FluidRenderState fluid;
        @Nullable SuperByteBufferRenderState head;
        float angle;
    }
}
