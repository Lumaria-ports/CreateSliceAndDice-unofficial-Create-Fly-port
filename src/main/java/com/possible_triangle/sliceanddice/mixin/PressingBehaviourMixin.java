package com.possible_triangle.sliceanddice.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.content.kinetics.press.PressingBehaviour;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The slicer borrows the press's movement, but not its sound. */
@Mixin(PressingBehaviour.class)
public class PressingBehaviourMixin {

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/AllSoundEvents$SoundEntry;playOnServer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Vec3i;)V"))
    private void sliceanddice$beltSound(AllSoundEvents.SoundEntry entry, Level level, Vec3i pos,
                                        Operation<Void> original) {
        if (((PressingBehaviour) (Object) this).specifics instanceof SlicerBlockEntity slicer) {
            slicer.playSound();
        } else {
            original.call(entry, level, pos);
        }
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/AllSoundEvents$SoundEntry;playOnServer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Vec3i;FF)V"))
    private void sliceanddice$sound(AllSoundEvents.SoundEntry entry, Level level, Vec3i pos, float volume, float pitch,
                                    Operation<Void> original) {
        if (((PressingBehaviour) (Object) this).specifics instanceof SlicerBlockEntity slicer) {
            slicer.playSound();
        } else {
            original.call(entry, level, pos, volume, pitch);
        }
    }
}
