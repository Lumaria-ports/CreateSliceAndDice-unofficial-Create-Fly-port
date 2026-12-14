package com.possible_triangle.sliceanddice.slicer;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.press.PressingBehaviour;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinOperatingBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinRecipe;
import com.zurrtum.create.foundation.recipe.RecipeApplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class SlicerBlockEntity extends BasinOperatingBlockEntity implements PressingBehaviour.PressingBehaviourSpecifics {

    private static final Object BASIN_KEY = new Object();

    public PressingBehaviour cutting;
    private ItemStack heldItem = ItemStack.EMPTY;
    public final SlicerInventory inventory = new SlicerInventory(this);

    public SlicerBlockEntity(BlockPos pos, BlockState state) {
        super(SliceAndDice.SLICER_ENTITY, pos, state);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -1.5, 0).expandTowards(0, 1, 0);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        cutting = new PressingBehaviour(this);
        behaviours.add(cutting);
    }

    public ItemStack getHeldItem() {
        return heldItem;
    }

    public void setHeldItem(ItemStack stack) {
        heldItem = stack;
        basinChecker.scheduleUpdate();
        setChanged();
        sendData();
    }

    public boolean correctDirection() {
        return SliceAndDice.CONFIG.ignoreRotation() || getSpeed() < 0;
    }

    private boolean canProcess() {
        return correctDirection() && isSpeedRequirementFulfilled();
    }

    // Recipes

    private Optional<SlicingRecipe> recipeFor(ItemStack stack) {
        if (heldItem.isEmpty() || !heldItem.is(SliceAndDice.ALLOWED_TOOLS) || !(level instanceof ServerLevel server)) {
            return Optional.empty();
        }
        // Sequenced assembly steps are registered as ordinary recipes, and go first
        return server.recipeAccess().getRecipes().stream()
            .filter(holder -> holder.value() instanceof SlicingRecipe recipe && recipe.fits(stack, heldItem))
            .sorted(Comparator.comparing((RecipeHolder<?> holder) ->
                !holder.id().identifier().getPath().startsWith("sequenced_assembly")))
            .map(holder -> (SlicingRecipe) holder.value())
            .findFirst();
    }

    /** The slicer's recipes are not basin recipes, so the basin is given one made on the spot. */
    @Override
    protected @Nullable Recipe<?> getMatchingRecipes() {
        Optional<BasinBlockEntity> basin = getBasin();
        if (basin.isEmpty() || basin.get().isEmpty()) {
            return null;
        }
        var items = basin.get().itemCapability;
        for (int slot = 0; slot < items.getContainerSize(); slot++) {
            ItemStack stack = items.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Optional<BasinRecipe> match = recipeFor(stack).<BasinRecipe>map(SlicingInBasin::new)
                .filter(recipe -> matchBasinRecipe(recipe));
            if (match.isPresent()) {
                return match.get();
            }
        }
        return null;
    }

    @Override
    protected void applyBasinRecipe() {
        if (currentRecipe instanceof SlicingInBasin in && !in.slicing().tool().test(heldItem)) {
            return;
        }
        super.applyBasinRecipe();
        damageTool();
    }

    @Override
    protected boolean matchStaticFilters(RecipeHolder<? extends Recipe<?>> recipe) {
        return recipe.value() instanceof SlicingRecipe;
    }

    @Override
    protected Object getRecipeCacheKey() {
        return BASIN_KEY;
    }

    private void damageTool() {
        if (level instanceof ServerLevel server && SliceAndDice.CONFIG.consumeDurability()) {
            heldItem.hurtAndBreak(1, server, null, item -> {
            });
            if (heldItem.isEmpty()) {
                heldItem = ItemStack.EMPTY;
            }
            setChanged();
            sendData();
        }
    }

    // Pressing behaviour

    @Override
    public boolean tryProcessInBasin(boolean simulate) {
        if (!canProcess()) {
            return false;
        }
        applyBasinRecipe();
        getBasin().ifPresent(basin -> {
            var items = basin.itemCapability;
            for (int slot = 0; slot < items.getContainerSize(); slot++) {
                if (!items.getItem(slot).isEmpty()) {
                    cutting.particleItems.add(items.getItem(slot));
                }
            }
        });
        return true;
    }

    @Override
    public boolean tryProcessOnBelt(TransportedItemStack input, @Nullable List<ItemStack> outputList) {
        if (!canProcess()) {
            return false;
        }
        Optional<SlicingRecipe> recipe = recipeFor(input.stack);
        if (recipe.isEmpty()) {
            return false;
        }
        if (outputList == null) {
            return true;
        }
        cutting.particleItems.add(input.stack);
        outputList.addAll(RecipeApplier.applyRecipeOn(level.getRandom(), 1, new SingleRecipeInput(input.stack),
            recipe.get()));
        damageTool();
        return true;
    }

    @Override
    public boolean tryProcessInWorld(ItemEntity itemEntity, boolean simulate) {
        return false;
    }

    @Override
    public boolean canProcessInBulk() {
        return false;
    }

    @Override
    public void startProcessingBasin() {
        if (cutting.running && cutting.runningTicks <= PressingBehaviour.CYCLE / 2) {
            return;
        }
        super.startProcessingBasin();
        cutting.start(PressingBehaviour.Mode.BASIN);
    }

    @Override
    public void onPressingCompleted() {
        basinChecker.scheduleUpdate();
    }

    @Override
    public int getParticleAmount() {
        return 10;
    }

    @Override
    public float getKineticSpeed() {
        return getSpeed();
    }

    @Override
    protected void onBasinRemoved() {
        cutting.particleItems.clear();
        cutting.running = false;
        cutting.runningTicks = 0;
        sendData();
    }

    @Override
    protected boolean isRunning() {
        return cutting.running;
    }

    public void playSound() {
        if (level != null) {
            level.playSound(null, worldPosition, SliceAndDice.cuttingSound(), SoundSource.BLOCKS, 1f,
                level.getRandom().nextFloat() * 0.2f + 0.9f);
        }
    }

    // Saving

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.store("HeldItem", ItemStack.OPTIONAL_CODEC, heldItem);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        heldItem = view.read("HeldItem", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        super.read(view, clientPacket);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        super.preRemoveSideEffects(pos, oldState);
        if (level != null && !heldItem.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), heldItem);
        }
    }
}
