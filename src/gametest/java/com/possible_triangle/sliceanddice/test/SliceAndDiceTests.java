package com.possible_triangle.sliceanddice.test;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlockEntity;
import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class SliceAndDiceTests {

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    @GameTest
    public void recipesAndData(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var recipes = server.getRecipeManager().getRecipes();
        long slicing = recipes.stream().filter(h -> h.value().getType() == SliceAndDice.SLICING_TYPE).count();
        long cooking = recipes.stream().filter(h -> h.id().identifier().getNamespace().equals("sliceanddice")
            && h.id().identifier().getPath().startsWith("cooking/")).count();
        SliceAndDice.LOGGER.info("TEST: {} slicing recipes, {} cooking conversions", slicing, cooking);
        recipes.stream().map(h -> h.id().identifier()).filter(id -> id.getNamespace().equals("sliceanddice")
                && !id.getPath().startsWith("cooking/") && !id.getPath().startsWith("slicing/"))
            .forEach(id -> SliceAndDice.LOGGER.info("TEST: recipe {}", id));
        var sprinklers = helper.getLevel().registryAccess().lookupOrThrow(SliceAndDice.SPRINKLERS);
        sprinklers.keySet().forEach(id -> SliceAndDice.LOGGER.info("TEST: sprinkler entry {}", id));
        helper.assertTrue(slicing > 10, "cutting board recipes were not converted");
        helper.assertTrue(cooking > 10, "cooking pot recipes were not converted");
        helper.assertTrue(sprinklers.size() == 4, "expected 4 sprinkler entries, got " + sprinklers.size());
        helper.assertTrue(new ItemStack(Items.IRON_AXE).is(SliceAndDice.ALLOWED_TOOLS), "axes not allowed");
        helper.assertTrue(new ItemStack(item("farmersdelight:iron_knife")).is(SliceAndDice.ALLOWED_TOOLS),
            "knives not allowed");
        helper.succeed();
    }

    /** A slicer at (2,3,2) turned by a cogwheel beside it, in the direction it wants. */
    private static SlicerBlockEntity slicer(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 3, 2);
        helper.setBlock(pos, SliceAndDice.SLICER);
        helper.setBlock(pos.east(), AllBlocks.COGWHEEL.defaultBlockState()
            .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        helper.setBlock(pos.east().above(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.DOWN));
        SlicerBlockEntity slicer = helper.getBlockEntity(pos, SlicerBlockEntity.class);
        slicer.setHeldItem(new ItemStack(item("farmersdelight:iron_knife")));
        helper.runAfterDelay(5, () -> {
            if (slicer.getSpeed() > 0) {
                helper.setBlock(pos.east().above(), Blocks.AIR);
                helper.setBlock(pos.east().below(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.UP));
            }
        });
        helper.runAfterDelay(10, () -> {
            for (BlockPos motor : new BlockPos[]{pos.east().above(), pos.east().below()}) {
                if (helper.getLevel().getBlockState(helper.absolutePos(motor)).is(AllBlocks.CREATIVE_MOTOR)) {
                    var be = helper.getBlockEntity(motor,
                        com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity.class);
                    be.generatedSpeed.setValue(be.generatedSpeed.getValue() * 8);
                }
            }
        });
        return slicer;
    }

    @GameTest(maxTicks = 300)
    public void slicesOnDepot(GameTestHelper helper) {
        BlockPos depot = new BlockPos(2, 1, 2);
        helper.setBlock(depot, AllBlocks.DEPOT);
        SlicerBlockEntity slicer = slicer(helper);
        helper.runAfterDelay(20, () -> helper.getBlockEntity(depot, DepotBlockEntity.class)
            .setHeldItem(new TransportedItemStack(new ItemStack(item("farmersdelight:cabbage")))));
        helper.succeedWhen(() -> {
            DepotBlockEntity be = helper.getBlockEntity(depot, DepotBlockEntity.class);
            var out = be.depotBehaviour.processingOutputBuffer;
            boolean sliced = false;
            for (int i = 0; i < out.getContainerSize(); i++) {
                sliced |= out.getItem(i).is(item("farmersdelight:cabbage_leaf"));
            }
            var held = be.getHeldItem();
            sliced |= held != null && held.stack.is(item("farmersdelight:cabbage_leaf"));
            helper.assertTrue(sliced, "no cabbage leaf yet, speed " + slicer.getSpeed());
            helper.assertTrue(slicer.getHeldItem().getDamageValue() > 0, "the knife was not worn");
        });
    }

    @GameTest(maxTicks = 300)
    public void slicesInBasin(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, AllBlocks.BASIN);
        SlicerBlockEntity slicer = slicer(helper);
        helper.runAfterDelay(20, () -> {
            BasinBlockEntity basin = helper.getBlockEntity(pos, BasinBlockEntity.class);
            basin.itemCapability.setItem(0, new ItemStack(item("farmersdelight:cabbage")));
            basin.itemCapability.setChanged();
            basin.notifyChangeOfContents();
        });
        helper.succeedWhen(() -> {
            BasinBlockEntity basin = helper.getBlockEntity(pos, BasinBlockEntity.class);
            boolean sliced = false;
            for (int i = 0; i < basin.itemCapability.getContainerSize(); i++) {
                sliced |= basin.itemCapability.getItem(i).is(item("farmersdelight:cabbage_leaf"));
            }
            sliced |= !helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(3),
                e -> e.getItem().is(item("farmersdelight:cabbage_leaf"))).isEmpty();
            helper.assertTrue(sliced, "basin was not sliced, speed " + slicer.getSpeed());
        });
    }

    private static SprinklerBlockEntity sprinkler(GameTestHelper helper, BlockPos pos, Fluid fluid) {
        helper.setBlock(pos, SliceAndDice.SPRINKLER);
        SprinklerBlockEntity be = helper.getBlockEntity(pos, SprinklerBlockEntity.class);
        be.tank.getCapability().insert(new FluidStack(fluid, 24000), 24000);
        return be;
    }

    @GameTest(maxTicks = 100)
    public void waterWetsFarmland(GameTestHelper helper) {
        BlockPos ground = new BlockPos(2, 1, 2);
        helper.setBlock(ground, Blocks.FARMLAND);
        SprinklerBlockEntity be = sprinkler(helper, ground.above(3), Fluids.WATER);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(ground))
                .getValue(FarmlandBlock.MOISTURE) == FarmlandBlock.MAX_MOISTURE, "farmland is dry");
            int left = be.tank.getPrimaryHandler().getFluid().getAmount();
            helper.assertTrue(left == 24000 - 8100, "one dose of water should be gone, tank has " + left);
        });
    }

    @GameTest(maxTicks = 100, skyAccess = true)
    public void lavaBurns(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 1, 2);
        helper.setBlock(floor, Blocks.STONE);
        var pig = helper.spawn(EntityTypes.PIG, floor.above());
        sprinkler(helper, floor.above(4), Fluids.LAVA);
        helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "pig is unhurt"));
    }

    @GameTest(maxTicks = 100)
    public void blocksAndItems(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 1, 2);
        helper.setBlock(floor, Blocks.STONE);
        helper.setBlock(floor.above(), SliceAndDice.FERTILIZER.block);
        var level = helper.getLevel();
        helper.assertTrue(level.getBlockState(helper.absolutePos(floor.above())).is(SliceAndDice.FERTILIZER.block),
            "fertilizer block missing");
        for (Item item : new Item[]{SliceAndDice.SLICER_ITEM, SliceAndDice.SPRINKLER_ITEM,
            SliceAndDice.FLOOR_SPRINKLER_ITEM, SliceAndDice.FERTILIZER_BUCKET}) {
            SliceAndDice.LOGGER.info("TEST: item {} -> {}", BuiltInRegistries.ITEM.getKey(item),
                new ItemStack(item).getHoverName().getString());
        }
        BlockPos slicer = new BlockPos(4, 1, 2);
        helper.setBlock(slicer, SliceAndDice.SLICER);
        level.destroyBlock(helper.absolutePos(slicer), true);
        helper.succeedWhen(() -> helper.assertTrue(!level.getEntitiesOfClass(ItemEntity.class,
            new net.minecraft.world.phys.AABB(helper.absolutePos(slicer)).inflate(2),
            e -> e.getItem().is(SliceAndDice.SLICER_ITEM)).isEmpty(), "the slicer dropped nothing"));
    }

    @GameTest(maxTicks = 300)
    public void pumpFillsSprinkler(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, SliceAndDice.SPRINKLER);
        helper.setBlock(pos.above(), AllBlocks.MECHANICAL_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.DOWN));
        helper.setBlock(pos.above(2), AllBlocks.FLUID_TANK);
        helper.setBlock(pos.above().east(), AllBlocks.COGWHEEL.defaultBlockState()
            .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        helper.setBlock(pos.above(2).east(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.DOWN));
        helper.runAfterDelay(5, () -> helper.getBlockEntity(pos.above(2),
            com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity.class).getTankInventory()
            .insert(new FluidStack(Fluids.WATER, 162000), 162000));
        // A pump only pushes one way; try the other rotation if nothing arrived
        helper.runAfterDelay(100, () -> {
            var be = helper.getBlockEntity(pos, SprinklerBlockEntity.class);
            if (be.spray.sprayed.isEmpty()) {
                helper.setBlock(pos.above(2).east(), Blocks.AIR);
                helper.setBlock(pos.east(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.UP));
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(
            !helper.getBlockEntity(pos, SprinklerBlockEntity.class).spray.sprayed.isEmpty(),
            "no water reached the sprinkler"));
    }

    /** A water tank with a floor sprinkler on it, spun by a bearing. Motor at pos, bearing above. */
    static void spinningSprinkler(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(pos.above(), AllBlocks.MECHANICAL_BEARING.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(pos.above(2), AllBlocks.FLUID_TANK.defaultBlockState());
        level.setBlockAndUpdate(pos.above(3), SliceAndDice.SPRINKLER.defaultBlockState().setValue(
            com.possible_triangle.sliceanddice.sprinkler.SprinklerBlock.TYPE,
            com.possible_triangle.sliceanddice.sprinkler.SprinklerType.FLOOR));
        level.addFreshEntity(new com.zurrtum.create.content.contraptions.glue.SuperGlueEntity(level,
            net.minecraft.world.phys.AABB.encapsulatingFullBlocks(pos.above(2), pos.above(3))));
        var tank = (com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity) level.getBlockEntity(pos.above(2));
        tank.getTankInventory().insert(new FluidStack(Fluids.WATER, 162000), 162000);
    }

    @GameTest(maxTicks = 300)
    public void sprinklerRidesContraption(GameTestHelper helper) {
        BlockPos motor = new BlockPos(3, 1, 3);
        var level = helper.getLevel();
        spinningSprinkler(level, helper.absolutePos(motor));
        helper.succeedWhen(() -> {
            var found = level.getEntitiesOfClass(
                com.zurrtum.create.content.contraptions.AbstractContraptionEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(motor)).inflate(5));
            helper.assertTrue(!found.isEmpty(), "nothing was assembled");
            var fluids = found.getFirst().getContraption().getStorage().getFluids();
            int left = com.possible_triangle.sliceanddice.sprinkler.Spray.peek(fluids).getAmount();
            helper.assertTrue(left > 0 && left < 162000, "the sprinkler drew nothing, tank has " + left);
        });
    }
}
