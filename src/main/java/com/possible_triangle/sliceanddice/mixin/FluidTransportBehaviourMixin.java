package com.possible_triangle.sliceanddice.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.content.fluids.FluidTransportBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pipe meeting a sprinkler gets a plain rim rather than a drain spout. */
@Mixin(FluidTransportBehaviour.class)
public class FluidTransportBehaviourMixin {

    @ModifyReturnValue(method = "getRenderedRimAttachment", at = @At("RETURN"))
    private FluidTransportBehaviour.AttachmentTypes sliceanddice$rim(FluidTransportBehaviour.AttachmentTypes original,
                                                                    BlockAndLightGetter world, BlockPos pos,
                                                                    BlockState state, Direction direction) {
        if (original == FluidTransportBehaviour.AttachmentTypes.DRAIN
            && world.getBlockState(pos.relative(direction)).is(SliceAndDice.SPRINKLER)) {
            return FluidTransportBehaviour.AttachmentTypes.RIM;
        }
        return original;
    }
}
