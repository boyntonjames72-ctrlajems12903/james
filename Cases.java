package com.caseopener;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Builds one case per mod by scanning the item registry. */
public class Cases {
    /** Drop weights for common, uncommon, rare, epic, legendary. */
    private static final int[] WEIGHTS = {60, 25, 10, 4, 1};

    public static class Case {
        public final String modId;
        public final String name;
        public final int price;
        private final List<List<Item>> tiers = new ArrayList<>();

        private Case(String modId, String name, int price) {
            this.modId = modId;
            this.name = name;
            this.price = price;
            for (int i = 0; i < WEIGHTS.length; i++) tiers.add(new ArrayList<>());
        }

        public int size() {
            return tiers.stream().mapToInt(List::size).sum();
        }

        /** The first item of the best non-empty tier. */
        public Item icon() {
            for (int i = tiers.size() - 1; i >= 0; i--) {
                if (!tiers.get(i).isEmpty()) return tiers.get(i).get(0);
            }
            throw new IllegalStateException("Empty case " + modId);
        }

        /** Picks a tier by weight (skipping empty ones), then an item in it. */
        public Drop roll(Random random) {
            int total = 0;
            for (int i = 0; i < WEIGHTS.length; i++) {
                if (!tiers.get(i).isEmpty()) total += WEIGHTS[i];
            }
            int pick = random.nextInt(total);
            for (int i = 0; i < WEIGHTS.length; i++) {
                if (tiers.get(i).isEmpty()) continue;
                pick -= WEIGHTS[i];
                if (pick < 0) {
                    List<Item> items = tiers.get(i);
                    return new Drop(items.get(random.nextInt(items.size())), i);
                }
            }
            throw new IllegalStateException("Roll failed for " + modId);
        }
    }

    public record Drop(Item item, int tier) {}

    public static Map<String, Case> build(Config config) {
        Map<String, Case> byMod = new TreeMap<>();
        for (Item item : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(item);
            String modId = id.getNamespace();
            if (id.toString().equals("minecraft:air") || item instanceof SpawnEggItem) continue;
            if (config.blacklist.contains(id.toString()) || config.disabledMods.contains(modId)) continue;

            Case box = byMod.computeIfAbsent(modId, key -> new Case(
                    key, displayName(key), Math.max(0, config.modPrices.getOrDefault(key, config.price))));
            box.tiers.get(tierOf(item, id.getPath())).add(item);
        }

        // Vanilla goes first, then mods in alphabetical order.
        Map<String, Case> ordered = new LinkedHashMap<>();
        if (byMod.containsKey("minecraft")) ordered.put("minecraft", byMod.remove("minecraft"));
        ordered.putAll(byMod);
        return ordered;
    }

    private static int tierOf(Item item, String path) {
        ItemStack stack = item.getDefaultStack();
        Rarity rarity = stack.getRarity();
        if (rarity == Rarity.EPIC) return 4;
        if (rarity == Rarity.RARE || path.contains("netherite")) return 3;
        if (rarity == Rarity.UNCOMMON || path.contains("diamond")) return 2;
        return stack.getMaxCount() == 1 ? 1 : 0;
    }

    private static String displayName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getName())
                .orElse(modId);
    }
}
