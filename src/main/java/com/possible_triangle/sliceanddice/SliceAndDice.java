package com.possible_triangle.sliceanddice;

import com.possible_triangle.sliceanddice.recipe.SlicingRecipe;
import com.possible_triangle.sliceanddice.slicer.SlicerArmPoint;
import com.possible_triangle.sliceanddice.slicer.SlicerBlock;
import com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity;
import com.possible_triangle.sliceanddice.sprinkler.Actions;
import com.possible_triangle.sliceanddice.sprinkler.FloorSprinklerItem;
import com.possible_triangle.sliceanddice.sprinkler.Sprinkler;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlock;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlockEntity;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerMovement;
import com.zurrtum.create.AllCreativeModeTabs;
import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.api.stress.BlockStressValues;
import com.zurrtum.create.content.processing.AssemblyOperatorBlockItem;
import com.zurrtum.create.infrastructure.fluids.FluidEntry;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.function.Function;

public class SliceAndDice implements ModInitializer {

    public static final String MOD_ID = "sliceanddice";
    public static final Logger LOGGER = LoggerFactory.getLogger("Slice & Dice");
    public static final Config CONFIG = Config.load();

    public static final TagKey<Item> ALLOWED_TOOLS = TagKey.create(Registries.ITEM, id("allowed_tools"));
    public static final TagKey<Block> FERTILIZER_BLACKLIST = TagKey.create(Registries.BLOCK, id("fertilizer_blacklist"));

    public static final ResourceKey<Registry<Sprinkler>> SPRINKLERS = ResourceKey.createRegistryKey(id("sprinkler"));

    public static final RecipeType<SlicingRecipe> SLICING_TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return MOD_ID + ":cutting";
        }
    };
    public static final RecipeSerializer<SlicingRecipe> SLICING_SERIALIZER =
        new RecipeSerializer<>(SlicingRecipe.MAP_CODEC, SlicingRecipe.STREAM_CODEC);

    public static final SlicerBlock SLICER = block("slicer", SlicerBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE).mapColor(MapColor.PODZOL).noOcclusion());
    public static final SprinklerBlock SPRINKLER = block("sprinkler", SprinklerBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK.weathering().unaffected()).noOcclusion());

    public static final Item SLICER_ITEM = item("slicer",
        p -> new AssemblyOperatorBlockItem(SLICER, p.useBlockDescriptionPrefix()));
    public static final Item SPRINKLER_ITEM = item("sprinkler",
        p -> new BlockItem(SPRINKLER, p.useBlockDescriptionPrefix()));
    public static final Item FLOOR_SPRINKLER_ITEM = item("floor_sprinkler",
        p -> new FloorSprinklerItem(SPRINKLER, p));

    public static final FluidEntry FERTILIZER = new FluidEntry();
    public static final Item FERTILIZER_BUCKET;

    static {
        Registry.register(BuiltInRegistries.FLUID, id("fertilizer"), FERTILIZER.still);
        Registry.register(BuiltInRegistries.FLUID, id("flowing_fertilizer"), FERTILIZER.flowing);
        FERTILIZER.block = block("fertilizer", p -> new FluidBlock(FERTILIZER.still, p),
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER));
        FERTILIZER_BUCKET = item("fertilizer_bucket", p -> {
            FERTILIZER.bucket = new BucketItem(FERTILIZER.still, p.stacksTo(1).craftRemainder(Items.BUCKET));
            return FERTILIZER.bucket;
        });
    }

    public static final BlockEntityType<SlicerBlockEntity> SLICER_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, id("slicer"), new BlockEntityType<>(SlicerBlockEntity::new, Set.of(SLICER)));
    public static final BlockEntityType<SprinklerBlockEntity> SPRINKLER_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, id("sprinkler"),
        new BlockEntityType<>(SprinklerBlockEntity::new, Set.of(SPRINKLER)));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory,
                                             BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }

    private static <T extends Item> Item item(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        Item item = factory.apply(new Item.Properties().setId(key));
        if (item instanceof BlockItem blockItem) {
            blockItem.registerBlocks(Item.BY_BLOCK, item);
        }
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    /** Farmer's Delight's knife, if it is installed. */
    public static ItemStack harvesterTool() {
        return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("farmersdelight", "iron_knife"))
            .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    public static SoundEvent cuttingSound() {
        return BuiltInRegistries.SOUND_EVENT
            .getOptional(Identifier.fromNamespaceAndPath("farmersdelight", "block.cutting_board.knife"))
            .orElse(SoundEvents.SHEEP_SHEAR);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.RECIPE_TYPE, id("cutting"), SLICING_TYPE);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("cutting"), SLICING_SERIALIZER);
        RecipeSynchronization.synchronizeRecipeSerializer(SLICING_SERIALIZER);
        Registry.register(CreateRegistries.ARM_INTERACTION_POINT_TYPE, id("slicer"), new SlicerArmPoint());

        BlockStressValues.IMPACTS.register(SLICER, () -> 4.0);
        MovementBehaviour.REGISTRY.register(SPRINKLER, new SprinklerMovement());

        Actions.register();
        DynamicRegistries.register(SPRINKLERS, Sprinkler.CODEC);

        CreativeModeTabEvents.modifyOutputEvent(
            AllCreativeModeTabs.BASE_GROUP
        ).register(output -> {
            output.accept(SLICER_ITEM);
            output.accept(SPRINKLER_ITEM);
            output.accept(FLOOR_SPRINKLER_ITEM);
            output.accept(FERTILIZER_BUCKET);
        });
    }
}
