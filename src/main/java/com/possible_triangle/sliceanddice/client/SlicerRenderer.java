package com.possible_triangle.sliceanddice.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.kinetics.press.PressingBehaviour;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Draws every moving part itself, with or without Flywheel. */
public class SlicerRenderer implements BlockEntityRenderer<SlicerBlockEntity, SlicerRenderer.State> {

    private final ItemModelResolver items;

    public SlicerRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SlicerBlockEntity be, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(be, state, crumbling);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        float time = AnimationTickHolder.getRenderTime(level);
        float speed = be.getSpeed();

        state.cogAngle = (time * speed * 3 / 10f) % 360;
        float headSpeed = !be.cutting.running ? speed / 2 : be.cutting.runningTicks <= 20 ? speed * 2 : speed;
        state.headAngle = (time * headSpeed * 6 / 10f) % 360;
        PressingBehaviour.Mode mode = be.cutting.mode;
        float reach = mode == PressingBehaviour.Mode.BASIN ? 0.8f : mode == PressingBehaviour.Mode.BELT ? 0.4f : 1f;
        state.headOffset = -(be.cutting.getRenderedHeadOffset(partialTicks) * reach + 0.4f);

        state.cogwheel = CachedBuffers.partial(AllPartialModels.SHAFTLESS_COGWHEEL, state.blockState)
            .cardinalLighting(lighting).light(state.lightCoords).extractRenderState();
        state.pole = CachedBuffers.partial(AllPartialModels.MECHANICAL_MIXER_POLE, state.blockState)
            .cardinalLighting(lighting).light(state.lightCoords).extractRenderState();
        state.head = CachedBuffers.partial(SliceAndDiceClient.SLICER_HEAD, state.blockState)
            .cardinalLighting(lighting).light(state.lightCoords).extractRenderState();

        state.tool = null;
        if (!be.getHeldItem().isEmpty()) {
            state.tool = new ItemStackRenderState();
            items.updateForTopItem(state.tool, be.getHeldItem(), ItemDisplayContext.FIXED, level, null, 0);
        }
    }

    @Override
    public void submit(State state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
        matrices.pushPose();
        matrices.rotateCentered(Axis.YP, Mth.DEG_TO_RAD * state.cogAngle);
        state.cogwheel.submit(matrices, queue);
        matrices.popPose();

        matrices.pushPose();
        matrices.translate(0, state.headOffset, 0);
        state.pole.submit(matrices, queue);
        matrices.rotateCentered(Axis.YP, Mth.DEG_TO_RAD * state.headAngle);
        state.head.submit(matrices, queue);
        matrices.popPose();

        if (state.tool == null) {
            return;
        }
        matrices.pushPose();
        matrices.translate(0.5, state.headOffset, 0.5);
        matrices.scale(0.7f, 0.7f, 0.7f);
        for (int i = 0; i < 4; i++) {
            matrices.pushPose();
            matrices.rotate(Axis.YP.rotationDegrees(90f * i + state.headAngle));
            matrices.rotate(Axis.ZN.rotationDegrees(200));
            matrices.translate(0, 0, 0.4);
            state.tool.submit(matrices, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            matrices.popPose();
        }
        matrices.popPose();
    }

    public static class State extends BlockEntityRenderState {
        SuperByteBufferRenderState cogwheel;
        SuperByteBufferRenderState pole;
        SuperByteBufferRenderState head;
        @Nullable ItemStackRenderState tool;
        float cogAngle;
        float headAngle;
        float headOffset;
    }
}
