package com.caseopener;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Settings stored in config/caseopener.json. */
public class Config {
    public String currency = "minecraft:emerald";
    public int price = 5;
    /** Per-mod price overrides, e.g. "create": 10 */
    public Map<String, Integer> modPrices = new HashMap<>();
    public List<String> disabledMods = List.of();
    /** Items that can never be won. */
    public List<String> blacklist = List.of(
            "minecraft:command_block", "minecraft:chain_command_block", "minecraft:repeating_command_block",
            "minecraft:command_block_minecart", "minecraft:structure_block", "minecraft:structure_void",
            "minecraft:jigsaw", "minecraft:barrier", "minecraft:light", "minecraft:debug_stick",
            "minecraft:knowledge_book", "minecraft:bedrock", "minecraft:end_portal_frame",
            "minecraft:spawner", "minecraft:trial_spawner", "minecraft:vault",
            "minecraft:reinforced_deepslate", "minecraft:petrified_oak_slab",
            "minecraft:potion", "minecraft:splash_potion", "minecraft:lingering_potion",
            "minecraft:tipped_arrow", "minecraft:enchanted_book");

    public static Config load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("caseopener.json");
        try {
            if (Files.exists(file)) {
                Config config = gson.fromJson(Files.readString(file), Config.class);
                if (config != null) return config;
            } else {
                Files.writeString(file, gson.toJson(new Config()));
            }
        } catch (Exception e) {
            CaseOpenerMod.LOGGER.error("Could not read caseopener.json, using defaults", e);
        }
        return new Config();
    }
}
