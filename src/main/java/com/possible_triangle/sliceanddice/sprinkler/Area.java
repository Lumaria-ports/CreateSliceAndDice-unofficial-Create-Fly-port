package com.possible_triangle.sliceanddice.sprinkler;

import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** What one sprinkler reaches, and the fluid it is spraying there. */
public record Area(ServerLevel level, AABB box, FluidStack fluid) {

    private static final int HEIGHT = 7;

    public static Area of(ServerLevel level, Vec3 pos, SprinklerType type, int range, FluidStack fluid) {
        double top = pos.y + (type == SprinklerType.FLOOR ? 3 : 0);
        return new Area(level, new AABB(pos.x - range / 2.0, top - HEIGHT, pos.z - range / 2.0,
            pos.x + range / 2.0, top, pos.z + range / 2.0), fluid);
    }

    public <T extends Entity> List<T> entities(Class<T> type, Predicate<? super T> predicate) {
        return level.getEntitiesOfClass(type, box, predicate);
    }

    public void forEachBlock(Consumer<BlockPos> consumer) {
        for (BlockPos pos : BlockPos.betweenClosed(Mth.ceil(box.minX), Mth.ceil(box.minY), Mth.ceil(box.minZ),
            Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            consumer.accept(pos.immutable());
        }
    }

    /** The first full block under the sprinkler in every column, or the lowest one in reach. */
    public void forEachGroundBlock(Consumer<BlockPos> consumer) {
        int minY = Mth.ceil(box.minY);
        for (int x = Mth.ceil(box.minX); x <= Mth.floor(box.maxX); x++) {
            for (int z = Mth.ceil(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                for (int y = Mth.floor(box.maxY); y >= minY; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.empty());
                    if (y == minY || shape.equals(Shapes.block())) {
                        consumer.accept(pos);
                        break;
                    }
                }
            }
        }
    }
}
