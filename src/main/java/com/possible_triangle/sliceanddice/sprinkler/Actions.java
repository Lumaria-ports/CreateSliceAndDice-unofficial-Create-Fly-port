package com.possible_triangle.sliceanddice.sprinkler;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.possible_triangle.sliceanddice.SliceAndDice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class Actions {

    private Actions() {
    }

    public static void register() {
        SprinkleAction.register(Wet.ID, Wet.CODEC);
        SprinkleAction.register(Damage.ID, Damage.CODEC);
        SprinkleAction.register(Fertilize.ID, Fertilize.CODEC);
        SprinkleAction.register(Potion.ID, Potion.CODEC);
        SprinkleAction.register(Experience.ID, Experience.CODEC);
    }

    /** Puts out fires and waters farmland. */
    public record Wet() implements SprinkleAction {
        static final Identifier ID = SliceAndDice.id("weather");
        static final MapCodec<Wet> CODEC = MapCodec.unit(new Wet());

        @Override
        public Identifier type() {
            return ID;
        }

        @Override
        public void tick(Area area) {
            area.entities(LivingEntity.class, LivingEntity::isOnFire).forEach(LivingEntity::clearFire);
        }

        @Override
        public void consume(Area area) {
            area.forEachBlock(pos -> {
                BlockState state = area.level().getBlockState(pos);
                if (state.getBlock() instanceof BaseFireBlock) {
                    area.level().removeBlock(pos, false);
                } else if (state.getBlock() instanceof FarmlandBlock) {
                    area.level().setBlock(pos, state.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE),
                        Block.UPDATE_CLIENTS);
                }
            });
        }
    }

    public record Damage(Holder<DamageType> damageType, float amount) implements SprinkleAction {
        static final Identifier ID = SliceAndDice.id("damage");
        static final MapCodec<Damage> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DamageType.CODEC.fieldOf("damage_type").forGetter(Damage::damageType),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("amount").forGetter(Damage::amount)
        ).apply(instance, Damage::new));

        @Override
        public Identifier type() {
            return ID;
        }

        @Override
        public void tick(Area area) {
            area.entities(LivingEntity.class, entity -> !entity.fireImmune())
                .forEach(entity -> entity.hurtServer(area.level(), new DamageSource(damageType), amount));
        }
    }

    public record Fertilize() implements SprinkleAction {
        static final Identifier ID = SliceAndDice.id("fertilizer");
        static final MapCodec<Fertilize> CODEC = MapCodec.unit(new Fertilize());

        @Override
        public Identifier type() {
            return ID;
        }

        @Override
        public void consume(Area area) {
            var random = area.level().getRandom();
            area.forEachBlock(pos -> {
                BlockState state = area.level().getBlockState(pos);
                if (state.is(SliceAndDice.FERTILIZER_BLACKLIST)
                    || !(state.getBlock() instanceof BonemealableBlock block)
                    || !block.isValidBonemealTarget(area.level(), pos, state, BonemealSource.INTERACTION)
                    || random.nextInt(30) < 26
                    || !block.isBonemealSuccess(area.level(), random, pos, state, BonemealSource.INTERACTION)) {
                    return;
                }
                block.performBonemeal(area.level(), random, pos, state, BonemealSource.INTERACTION);
            });
        }
    }

    public record Potion() implements SprinkleAction {
        static final Identifier ID = SliceAndDice.id("potion");
        static final MapCodec<Potion> CODEC = MapCodec.unit(new Potion());

        @Override
        public Identifier type() {
            return ID;
        }

        @Override
        public void tick(Area area) {
            PotionContents contents = area.fluid().getComponents().get(DataComponents.POTION_CONTENTS);
            if (contents == null) {
                return;
            }
            area.entities(LivingEntity.class, entity -> true).forEach(entity -> contents.getAllEffects().forEach(effect -> {
                if (effect.getEffect().value().isInstantaneous()) {
                    effect.getEffect().value()
                        .applyInstantaneousEffect(area.level(), null, null, entity, effect.getAmplifier(), 0.5);
                } else {
                    entity.addEffect(new MobEffectInstance(effect.getEffect(),
                        Math.max(20 * 12, effect.getDuration() / 25), effect.getAmplifier(), effect.isAmbient(),
                        effect.isVisible(), effect.showIcon()));
                }
            }));
        }
    }

    /** Turns liquid experience back into orbs, for players in reach or onto the floor. */
    public record Experience(float factor) implements SprinkleAction {
        static final Identifier ID = SliceAndDice.id("experience");
        static final MapCodec<Experience> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("factor").forGetter(Experience::factor)
        ).apply(instance, Experience::new));

        @Override
        public Identifier type() {
            return ID;
        }

        @Override
        public void consume(Area area) {
            // Fluid amounts are in droplets, 81 to the millibucket
            float total = area.fluid().getAmount() / 81f * factor;
            List<Player> players = area.entities(Player.class, player -> true);
            if (!players.isEmpty()) {
                int each = (int) (total / players.size());
                players.forEach(player -> ExperienceOrb.award(area.level(), player.position(), each));
                return;
            }
            List<BlockPos> blocks = new ArrayList<>();
            area.forEachGroundBlock(pos -> {
                if (area.level().getRandom().nextFloat() <= 0.25f) {
                    blocks.add(pos);
                }
            });
            if (!blocks.isEmpty()) {
                int each = Math.max(1, (int) (total / blocks.size()));
                blocks.forEach(pos -> ExperienceOrb.award(area.level(), Vec3.atCenterOf(pos.above()), each));
            }
        }
    }
}
