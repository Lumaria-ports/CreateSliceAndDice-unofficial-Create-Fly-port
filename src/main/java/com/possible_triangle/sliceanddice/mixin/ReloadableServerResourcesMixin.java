package com.possible_triangle.sliceanddice.mixin;

import com.possible_triangle.sliceanddice.compat.RecipeInjection;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableServerResources.class)
public abstract class ReloadableServerResourcesMixin {
    @Shadow
    @Final
    private RecipeManager recipes;

    @Inject(method = "updateComponentsAndStaticRegistryTags()V", at = @At("TAIL"))
    private void sliceanddice$addRecipes(CallbackInfo ci) {
        RecipeInjection.inject(recipes);
    }
}
