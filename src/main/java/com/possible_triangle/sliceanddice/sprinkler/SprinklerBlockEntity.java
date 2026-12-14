package com.possible_triangle.sliceanddice.sprinkler;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class SprinklerBlockEntity extends SmartBlockEntity {

    public SmartFluidTankBehaviour tank;
    public final Spray spray = new Spray(40);

    public SprinklerBlockEntity(BlockPos pos, BlockState state) {
        super(SliceAndDice.SPRINKLER_ENTITY, pos, state);
    }

    public SprinklerType type() {
        return getBlockState().getValueOrElse(SprinklerBlock.TYPE, SprinklerType.CEILING);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        tank = SmartFluidTankBehaviour.single(this, SliceAndDice.CONFIG.sprinklerCapacity()).allowInsertion();
        behaviours.add(tank);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        SprinklerType type = type();
        // Nothing comes out when the nozzle is against a solid face
        BlockPos attached = worldPosition.relative(type.input.getOpposite());
        if (level.getBlockState(attached).isFaceSturdy(level, attached, type.input)) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(worldPosition);
        if (level instanceof ServerLevel server) {
            if (spray.tick(server, center, type, tank.getCapability())) {
                sendData();
            }
        } else if (!isVirtual() && spray.active()) {
            spray.particles(level, center, type);
            spray.remainingTicks--;
        }
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putInt("ProcessingTicks", spray.remainingTicks);
        view.store("Sprayed", FluidStack.OPTIONAL_CODEC, spray.sprayed);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        // Saved sprinklers draw again after loading, so that their actions start afresh
        if (clientPacket) {
            spray.remainingTicks = view.getIntOr("ProcessingTicks", 0);
            spray.sprayed = view.read("Sprayed", FluidStack.OPTIONAL_CODEC).orElse(FluidStack.EMPTY);
        }
    }
}
