package com.possible_triangle.sliceanddice;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Read once at start from {@code config/sliceanddice.properties}. Fluid amounts are in millibuckets. */
public record Config(boolean harvesterUsesKnife, boolean consumeDurability, boolean ignoreRotation,
                     boolean basinCooking, boolean replaceFluidContainers, int capacityMb, int usageMb,
                     int sprinklerRange) {

    public int sprinklerCapacity() {
        return capacityMb * 81;
    }

    public int sprinklerUsage() {
        return usageMb * 81;
    }

    static Config load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("sliceanddice.properties");
        Properties file = new Properties();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                file.load(reader);
            } catch (IOException e) {
                SliceAndDice.LOGGER.warn("Could not read {}, using defaults", path, e);
            }
        }
        Config config = new Config(
            flag(file, "harvester.uses_knife", true),
            flag(file, "slicer.consume_tool_durability", true),
            flag(file, "slicer.ignore_rotation", false),
            flag(file, "basin_cooking.enabled", true),
            flag(file, "basin_cooking.replace_fluid_containers", true),
            number(file, "sprinkler.fluid_capacity", 300, 10, 2048),
            number(file, "sprinkler.fluid_per_use", 100, 1, 2048),
            number(file, "sprinkler.horizontal_range", 5, 1, 32)
        );
        if (!Files.exists(path)) {
            try (Writer writer = Files.newBufferedWriter(path)) {
                file.store(writer, "Create Slice & Dice. Restart the game after changing.");
            } catch (IOException e) {
                SliceAndDice.LOGGER.warn("Could not write {}", path, e);
            }
        }
        return config;
    }

    private static boolean flag(Properties file, String key, boolean fallback) {
        return Boolean.parseBoolean((String) file.computeIfAbsent(key, k -> String.valueOf(fallback)));
    }

    private static int number(Properties file, String key, int fallback, int min, int max) {
        String value = (String) file.computeIfAbsent(key, k -> String.valueOf(fallback));
        try {
            return Math.clamp(Integer.parseInt(value.trim()), min, max);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
