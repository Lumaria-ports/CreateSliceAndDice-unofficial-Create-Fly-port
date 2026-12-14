package com.possible_triangle.sliceanddice.client;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.audio.KineticAudioBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.sprite.Material;

import java.util.function.Function;

public class SliceAndDiceClient implements ClientModInitializer {

    public static final PartialModel SLICER_HEAD = PartialModel.of(SliceAndDice.id("block/slicer/head"));
    public static final PartialModel FLOOR_SPRINKLER_HEAD =
        PartialModel.of(SliceAndDice.id("block/sprinkler/floor/head"));

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        BlockEntityRenderers.register(SliceAndDice.SLICER_ENTITY, SlicerRenderer::new);
        BlockEntityRenderers.register(SliceAndDice.SPRINKLER_ENTITY, SprinklerRenderer::new);
        ((MovementBehaviour) MovementBehaviour.REGISTRY.get(SliceAndDice.SPRINKLER)).attachRender =
            new SprinklerMovementRender();

        Function<SmartBlockEntity, BlockEntityBehaviour<?>> audio =
            be -> new KineticAudioBehaviour<>((com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity) be);
        Function<SmartBlockEntity, BlockEntityBehaviour<?>> tooltip =
            be -> new SlicerTooltip((com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity) be);
        BlockEntityBehaviour.CLIENT_REGISTRY.add(SliceAndDice.SLICER_ENTITY, audio);
        BlockEntityBehaviour.CLIENT_REGISTRY.add(SliceAndDice.SLICER_ENTITY, tooltip);

        FluidRenderingRegistry.register(SliceAndDice.FERTILIZER.still, SliceAndDice.FERTILIZER.flowing,
            new FluidModel.Unbaked(
                new Material(SliceAndDice.id("block/fluid/fertilizer_still")),
                new Material(SliceAndDice.id("block/fluid/fertilizer_flowing")),
                null, null));
    }
}
