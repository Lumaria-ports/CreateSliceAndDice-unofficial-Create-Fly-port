package com.possible_triangle.sliceanddice.test;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlockEntity;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerBlock;
import com.possible_triangle.sliceanddice.sprinkler.SprinklerType;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Builds one of everything and takes pictures of it. */
public class SliceAndDiceClientTest implements FabricClientGameTest {

    private static final int Y = -60;

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static void slicer(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, SliceAndDice.SLICER.defaultBlockState());
        level.setBlockAndUpdate(pos.north(), AllBlocks.COGWHEEL.defaultBlockState()
            .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        level.setBlockAndUpdate(pos.north().above(), AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.DOWN));
        ((SlicerBlockEntity) level.getBlockEntity(pos)).setHeldItem(new ItemStack(item("farmersdelight:iron_knife")));
    }

    private static void tank(ServerLevel level, BlockPos pos, SprinklerType type, Fluid fluid) {
        level.setBlockAndUpdate(pos, SliceAndDice.SPRINKLER.defaultBlockState().setValue(SprinklerBlock.TYPE, type));
        ((SprinklerBlockEntity) level.getBlockEntity(pos)).tank.getCapability()
            .insert(new FluidStack(fluid, 24300), 24300);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            var server = world.getServer();
            context.waitTicks(40);
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set day");
            server.runCommand("tp @p 4 -57 7 180 28");
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(new BlockPos(1, Y, 0), AllBlocks.DEPOT.defaultBlockState());
                slicer(level, new BlockPos(1, Y + 2, 0));
                level.setBlockAndUpdate(new BlockPos(3, Y, 0), AllBlocks.BASIN.defaultBlockState());
                slicer(level, new BlockPos(3, Y + 2, 0));
                tank(level, new BlockPos(5, Y + 2, 0), SprinklerType.CEILING, Fluids.WATER);
                level.setBlockAndUpdate(new BlockPos(5, Y + 3, 0), AllBlocks.FLUID_PIPE.defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(7, Y, 0), Blocks.STONE.defaultBlockState());
                tank(level, new BlockPos(7, Y + 1, 0), SprinklerType.FLOOR, SliceAndDice.FERTILIZER.still);
                level.setBlockAndUpdate(new BlockPos(4, Y - 1, 3), SliceAndDice.FERTILIZER.block.defaultBlockState());
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (int x : new int[]{1, 3}) {
                    BlockPos above = new BlockPos(x, Y + 3, -1);
                    var motor = (CreativeMotorBlockEntity) level.getBlockEntity(above);
                    if (((SlicerBlockEntity) level.getBlockEntity(new BlockPos(x, Y + 2, 0))).getSpeed() > 0) {
                        level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
                        BlockPos below = new BlockPos(x, Y + 1, -1);
                        level.setBlockAndUpdate(below, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
                            .setValue(BlockStateProperties.FACING, Direction.UP));
                        motor = (CreativeMotorBlockEntity) level.getBlockEntity(below);
                    }
                    motor.generatedSpeed.setValue(motor.generatedSpeed.getValue() * 4);
                }
            });
            context.waitTicks(60);
            context.takeScreenshot("machines");
            server.runOnServer(s -> ((DepotBlockEntity) s.overworld().getBlockEntity(new BlockPos(1, Y, 0)))
                .setHeldItem(new TransportedItemStack(new ItemStack(item("farmersdelight:cabbage"), 16))));
            context.waitTicks(25);
            context.takeScreenshot("cutting");
            server.runCommand("tp @p 2.5 -58 3 180 15");
            context.waitTicks(20);
            context.takeScreenshot("slicers_close");
            server.runCommand("tp @p 6.5 -58 2.5 180 20");
            context.waitTicks(20);
            context.takeScreenshot("sprinklers_close");
            server.runOnServer(s -> SliceAndDiceTests.spinningSprinkler(s.overworld(), new BlockPos(11, Y, 0)));
            context.waitTicks(10);
            server.runCommand("tp @p 11.5 -57 4.5 180 25");
            context.waitTicks(30);
            context.takeScreenshot("contraption");
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p 4 -59 9 180 0");
            for (String id : new String[]{"slicer", "sprinkler", "floor_sprinkler", "fertilizer_bucket"}) {
                server.runCommand("give @p sliceanddice:" + id);
            }
            context.waitTicks(20);
            context.takeScreenshot("items");
        }
    }
}
