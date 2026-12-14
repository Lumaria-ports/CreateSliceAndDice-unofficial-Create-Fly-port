package com.possible_triangle.sliceanddice.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Harvesters cut with a knife, so that crops drop what a knife would get from them. */
@Mixin(HarvesterMovementBehaviour.class)
public class HarvesterMovementBehaviourMixin {

    @ModifyExpressionValue(
        method = "visitNewPosition",
        at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, ordinal = 0,
            target = "Lnet/minecraft/world/item/ItemStack;EMPTY:Lnet/minecraft/world/item/ItemStack;")
    )
    private ItemStack sliceanddice$useKnife(ItemStack original) {
        return SliceAndDice.CONFIG.harvesterUsesKnife() ? SliceAndDice.harvesterTool() : original;
    }
}
