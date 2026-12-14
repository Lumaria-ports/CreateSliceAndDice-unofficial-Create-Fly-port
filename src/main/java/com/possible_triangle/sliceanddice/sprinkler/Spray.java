package com.possible_triangle.sliceanddice.sprinkler;

import com.possible_triangle.sliceanddice.SliceAndDice;
import com.zurrtum.create.AllParticleTypes;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.particle.FluidParticleData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The running state of one sprinkler, placed or riding a contraption. */
public class Spray {

    private final int cooldown;
    public int remainingTicks;
    /** A sample of the fluid last drawn; the tank may be empty while it is still being sprayed. */
    public FluidStack sprayed = FluidStack.EMPTY;
    private List<Sprinkler> running = List.of();

    public Spray(int cooldown) {
        this.cooldown = cooldown;
    }

    public boolean active() {
        return remainingTicks > 0;
    }

    /** Server only. Returns true when what clients see has changed. */
    public boolean tick(ServerLevel level, Vec3 pos, SprinklerType type, FluidInventory tank) {
        boolean changed = false;
        if (remainingTicks > 1) {
            remainingTicks--;
        } else {
            changed = draw(level, pos, type, tank);
        }
        if (active()) {
            running.forEach(sprinkler -> sprinkler.action().tick(area(level, pos, type, sprinkler, sprayed)));
        }
        return changed;
    }

    private boolean draw(ServerLevel level, Vec3 pos, SprinklerType type, FluidInventory tank) {
        boolean wasActive = active();
        int usage = SliceAndDice.CONFIG.sprinklerUsage();
        FluidStack available = peek(tank);
        if (available.isEmpty() || available.getAmount() < usage) {
            remainingTicks = 0;
            running = List.of();
            return wasActive;
        }
        FluidStack drawn = tank.extractAny(usage);
        tank.markDirty();
        running = Sprinkler.matching(level.registryAccess(), drawn);
        sprayed = drawn;
        remainingTicks = cooldown;
        running.forEach(sprinkler -> sprinkler.action().consume(area(level, pos, type, sprinkler, drawn)));
        return true;
    }

    /**
     * The first fluid in the tanks and how much of it there is, without touching it. Create Fly's
     * {@code countAny(int)} takes the fluid out of multi-slot tanks, so it is not used here.
     */
    public static FluidStack peek(FluidInventory tank) {
        FluidStack first = FluidStack.EMPTY;
        int total = 0;
        for (int i = 0, size = tank.size(); i < size; i++) {
            FluidStack stack = tank.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (first.isEmpty()) {
                first = stack;
            } else if (!tank.matches(first, stack)) {
                continue;
            }
            total += stack.getAmount();
        }
        return first.isEmpty() ? FluidStack.EMPTY : first.directCopy(total);
    }

    private Area area(ServerLevel level, Vec3 pos, SprinklerType type, Sprinkler sprinkler, FluidStack fluid) {
        return Area.of(level, pos, type, SliceAndDice.CONFIG.sprinklerRange() + sprinkler.rangeBonus(), fluid);
    }

    /** Client only, though it needs no client classes. */
    public void particles(Level level, Vec3 pos, SprinklerType type) {
        if (sprayed.isEmpty()) {
            return;
        }
        var particle = new FluidParticleData(AllParticleTypes.FLUID_PARTICLE, sprayed.getFluid(),
            sprayed.getComponentChanges());
        var random = level.getRandom();
        Vec3 origin = pos.add(0, 2 / 16.0, 0);
        if (type == SprinklerType.CEILING) {
            double x = random.nextDouble() * 2 - 1;
            double z = random.nextDouble() * 2 - 1;
            level.addParticle(particle, origin.x + x * 0.3, origin.y, origin.z + z * 0.3, x * 0.2, -0.1, z * 0.2);
            return;
        }
        double progress = level.getGameTime() * 15 * Math.PI / 180;
        for (int i = 0; i < 4; i++) {
            double angle = progress + i * Math.PI / 2;
            double x = Math.sin(angle);
            double z = Math.cos(angle);
            double strength = random.nextDouble() * 0.05 + 0.15;
            level.addParticle(particle, origin.x + x * 0.5, origin.y, origin.z + z * 0.5,
                x * strength, 0.2, z * strength);
        }
    }
}
