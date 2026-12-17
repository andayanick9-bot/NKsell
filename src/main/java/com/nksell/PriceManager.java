package com.nksell;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hawak ng lahat ng sell prices. Bawat item sa laro ay may default price (generated),
 * naka-save sa prices.yml, at pwedeng palitan ng owner gamit ang /setprice.
 */
public final class PriceManager {
    private final NKsell plugin;
    private final Map<Material, Double> prices = new EnumMap<>(Material.class);
    private final Map<Material, Double> defaults = new EnumMap<>(Material.class);
    private final Map<Material, Category> categories = new EnumMap<>(Material.class);

    private static final Map<String, Double> TIER = new LinkedHashMap<>();
    private static final Map<String, Integer> PIECES = new LinkedHashMap<>();
    private static final Map<String, Double> SUFFIX = new LinkedHashMap<>();

    static {
        TIER.put("WOODEN", 6.0);
        TIER.put("STONE", 5.0);
        TIER.put("COPPER", 40.0);
        TIER.put("LEATHER", 30.0);
        TIER.put("CHAINMAIL", 150.0);
        TIER.put("IRON", 150.0);
        TIER.put("GOLDEN", 400.0);
        TIER.put("DIAMOND", 2500.0);
        TIER.put("NETHERITE", 25000.0);

        PIECES.put("HELMET", 5);
        PIECES.put("CHESTPLATE", 8);
        PIECES.put("LEGGINGS", 7);
        PIECES.put("BOOTS", 4);
        PIECES.put("SWORD", 2);
        PIECES.put("PICKAXE", 3);
        PIECES.put("AXE", 3);
        PIECES.put("SHOVEL", 1);
        PIECES.put("HOE", 2);

        // Order matters (mas specific muna)
        SUFFIX.put("_FENCE_GATE", 12.0);
        SUFFIX.put("_FENCE", 7.0);
        SUFFIX.put("_STAIRS", 8.0);
        SUFFIX.put("_SLAB", 4.0);
        SUFFIX.put("_WALL", 7.0);
        SUFFIX.put("_TRAPDOOR", 12.0);
        SUFFIX.put("_DOOR", 12.0);
        SUFFIX.put("_BUTTON", 4.0);
        SUFFIX.put("_PRESSURE_PLATE", 10.0);
        SUFFIX.put("_HANGING_SIGN", 25.0);
        SUFFIX.put("_SIGN", 14.0);
        SUFFIX.put("_CHEST_BOAT", 45.0);
        SUFFIX.put("_CHEST_RAFT", 45.0);
        SUFFIX.put("_BOAT", 25.0);
        SUFFIX.put("_RAFT", 25.0);
        SUFFIX.put("_PLANKS", 6.0);
        SUFFIX.put("_LOG", 18.0);
        SUFFIX.put("_WOOD", 18.0);
        SUFFIX.put("_STEM", 18.0);
        SUFFIX.put("_HYPHAE", 18.0);
        SUFFIX.put("_LEAVES", 3.0);
        SUFFIX.put("_SAPLING", 40.0);
        SUFFIX.put("_WOOL", 25.0);
        SUFFIX.put("_CARPET", 12.0);
        SUFFIX.put("_CONCRETE_POWDER", 12.0);
        SUFFIX.put("_CONCRETE", 15.0);
        SUFFIX.put("_GLAZED_TERRACOTTA", 20.0);
        SUFFIX.put("_TERRACOTTA", 15.0);
        SUFFIX.put("_STAINED_GLASS_PANE", 8.0);
        SUFFIX.put("_STAINED_GLASS", 10.0);
        SUFFIX.put("_GLASS_PANE", 4.0);
        SUFFIX.put("_DYE", 20.0);
        SUFFIX.put("_BED", 90.0);
        SUFFIX.put("_BANNER", 90.0);
        SUFFIX.put("_CANDLE", 25.0);
        SUFFIX.put("_SHULKER_BOX", 3200.0);
        SUFFIX.put("_BRICKS", 8.0);
    }

    public PriceManager(NKsell plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ load / save

    public void load() {
        buildDefaults();
        prices.clear();
        File file = new File(plugin.getDataFolder(), "prices.yml");
        boolean dirty = !file.exists();
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = yml.getConfigurationSection("prices");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                Material m = Material.getMaterial(key);
                if (m != null && defaults.containsKey(m)) {
                    prices.put(m, sec.getDouble(key));
                }
            }
        }
        // Mga bagong item (hal. pag nag-update ang server) -> lagyan ng default
        for (Map.Entry<Material, Double> e : defaults.entrySet()) {
            if (!prices.containsKey(e.getKey())) {
                prices.put(e.getKey(), e.getValue());
                dirty = true;
            }
        }
        if (dirty) save();
        plugin.getLogger().info("Loaded " + prices.size() + " item prices.");
    }

    public void save() {
        plugin.getDataFolder().mkdirs();
        File file = new File(plugin.getDataFolder(), "prices.yml");
        YamlConfiguration yml = new YamlConfiguration();
        yml.options().setHeader(List.of("NKsell prices. Pwede mong i-edit dito o gamitin ang /setprice <item|hand> <price>. 0 = hindi mabebenta."));
        List<Material> list = new ArrayList<>(prices.keySet());
        list.sort(Comparator.comparing(Material::name));
        for (Material m : list) {
            yml.set("prices." + m.name(), prices.get(m));
        }
        try {
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Hindi ma-save ang prices.yml: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ API

    public double getPrice(Material m) {
        Double d = prices.get(m);
        return d == null ? 0 : d;
    }

    public boolean has(Material m) {
        return prices.containsKey(m);
    }

    public void setPrice(Material m, double price) {
        prices.put(m, Text.round2(price));
        save();
    }

    public double getDefault(Material m) {
        Double d = defaults.get(m);
        return d == null ? 0 : d;
    }

    public void resetPrice(Material m) {
        if (defaults.containsKey(m)) {
            prices.put(m, defaults.get(m));
            save();
        }
    }

    public Category category(Material m) {
        return categories.getOrDefault(m, Category.OTHERS);
    }

    /** Pinakamataas -> pinakamababa. cat == null = lahat ng item. */
    public List<Material> sorted(Category cat) {
        List<Material> l = new ArrayList<>();
        for (Material m : prices.keySet()) {
            if (cat == null || category(m) == cat) l.add(m);
        }
        l.sort(Comparator.<Material>comparingDouble(m -> prices.get(m)).reversed().thenComparing(Material::name));
        return l;
    }

    public int size() {
        return prices.size();
    }

    // ------------------------------------------------------------------ default generation

    private static boolean valid(Material m) {
        return m.isItem() && !m.isAir() && !m.name().startsWith("LEGACY_");
    }

    private void put(Category c, String name, double price) {
        Material m = Material.getMaterial(name);
        if (m == null || !valid(m)) return;
        defaults.put(m, price);
        categories.put(m, c);
    }

    private void bulk(Category c, Object... kv) {
        for (int i = 0; i + 1 < kv.length; i += 2) {
            put(c, (String) kv[i], ((Number) kv[i + 1]).doubleValue());
        }
    }

    /** block = count x base (para walang exploit sa pag-compress). */
    private void derive(String block, String base, int count) {
        Material b = Material.getMaterial(base);
        Material m = Material.getMaterial(block);
        if (b == null || m == null || !defaults.containsKey(b) || !valid(m)) return;
        defaults.put(m, Text.round2(defaults.get(b) * count));
        categories.put(m, categories.getOrDefault(b, Category.OTHERS));
    }

    private void buildDefaults() {
        defaults.clear();
        categories.clear();

        // ---------------- FARMABLE CROPS (mataas ang presyo) ----------------
        bulk(Category.CROPS,
                "BAMBOO", 800,
                "SUGAR_CANE", 500,
                "SUGAR", 500,
                "CACTUS", 450,
                "PUMPKIN", 400,
                "CARVED_PUMPKIN", 400,
                "JACK_O_LANTERN", 410,
                "NETHER_WART", 350,
                "BEETROOT", 320,
                "WHEAT", 300,
                "CARROT", 300,
                "POTATO", 300,
                "BAKED_POTATO", 330,
                "CHORUS_FRUIT", 300,
                "POPPED_CHORUS_FRUIT", 320,
                "CHORUS_FLOWER", 600,
                "TORCHFLOWER", 300,
                "PITCHER_PLANT", 400,
                "COCOA_BEANS", 280,
                "GLOW_BERRIES", 250,
                "SEA_PICKLE", 250,
                "DRIED_KELP", 220,
                "SWEET_BERRIES", 200,
                "KELP", 200,
                "APPLE", 150,
                "POISONOUS_POTATO", 150,
                "MELON_SLICE", 120,
                "HONEY_BOTTLE", 120,
                "HONEYCOMB", 150,
                "BROWN_MUSHROOM", 120,
                "RED_MUSHROOM", 120,
                "TORCHFLOWER_SEEDS", 120,
                "PITCHER_POD", 120,
                "LILY_PAD", 80,
                "GLOW_LICHEN", 80,
                "VINE", 60,
                "PUMPKIN_SEEDS", 60,
                "MELON_SEEDS", 60,
                "WHEAT_SEEDS", 40,
                "BEETROOT_SEEDS", 40);

        // ---------------- MINERALS ----------------
        bulk(Category.MINERALS,
                "COAL", 60, "CHARCOAL", 50,
                "RAW_IRON", 130, "IRON_INGOT", 150, "IRON_NUGGET", 17,
                "RAW_COPPER", 35, "COPPER_INGOT", 40,
                "RAW_GOLD", 350, "GOLD_INGOT", 400, "GOLD_NUGGET", 44,
                "DIAMOND", 2500, "EMERALD", 2000,
                "LAPIS_LAZULI", 100, "REDSTONE", 50, "QUARTZ", 120,
                "AMETHYST_SHARD", 100,
                "NETHERITE_INGOT", 25000, "NETHERITE_SCRAP", 5500, "ANCIENT_DEBRIS", 6000,
                "GLOWSTONE_DUST", 60, "PRISMARINE_SHARD", 150, "PRISMARINE_CRYSTALS", 200,
                "ECHO_SHARD", 3000, "DISC_FRAGMENT_5", 800,
                "COAL_ORE", 70, "IRON_ORE", 140, "COPPER_ORE", 40, "GOLD_ORE", 360,
                "REDSTONE_ORE", 60, "LAPIS_ORE", 110, "DIAMOND_ORE", 2600, "EMERALD_ORE", 2100,
                "NETHER_GOLD_ORE", 150, "NETHER_QUARTZ_ORE", 130,
                "OBSIDIAN", 100, "CRYING_OBSIDIAN", 150);

        // ---------------- MOB DROPS / FOOD ----------------
        bulk(Category.MOB_DROPS,
                "ROTTEN_FLESH", 10, "BONE", 25, "BONE_MEAL", 8, "STRING", 25, "SPIDER_EYE", 30,
                "GUNPOWDER", 70, "ENDER_PEARL", 400, "BLAZE_ROD", 250, "BLAZE_POWDER", 125,
                "GHAST_TEAR", 800, "SLIME_BALL", 80, "MAGMA_CREAM", 100, "FEATHER", 15,
                "LEATHER", 30, "RABBIT_HIDE", 20, "RABBIT_FOOT", 400, "INK_SAC", 30,
                "GLOW_INK_SAC", 60, "PHANTOM_MEMBRANE", 300, "SHULKER_SHELL", 1500,
                "NAUTILUS_SHELL", 1500, "TURTLE_SCUTE", 400, "SCUTE", 400, "ARMADILLO_SCUTE", 300,
                "BREEZE_ROD", 400, "WIND_CHARGE", 60, "EGG", 40,
                "BEEF", 60, "PORKCHOP", 60, "CHICKEN", 40, "MUTTON", 50, "RABBIT", 50,
                "COD", 30, "SALMON", 40, "TROPICAL_FISH", 80, "PUFFERFISH", 100,
                "ENDER_EYE", 550, "NETHER_STAR", 30000, "DRAGON_EGG", 100000,
                "TOTEM_OF_UNDYING", 8000, "TRIDENT", 10000, "HEART_OF_THE_SEA", 5000,
                "ELYTRA", 50000, "ENCHANTED_GOLDEN_APPLE", 15000, "GOLDEN_APPLE", 1500,
                "GOLDEN_CARROT", 650, "GLISTERING_MELON_SLICE", 470,
                "WITHER_SKELETON_SKULL", 10000, "DRAGON_HEAD", 20000,
                "SPONGE", 300, "WET_SPONGE", 300, "WITHER_ROSE", 1500, "MACE", 15000,
                "HEAVY_CORE", 8000, "TRIAL_KEY", 500, "OMINOUS_TRIAL_KEY", 1500,
                "OMINOUS_BOTTLE", 800);

        // ---------------- OTHERS (explicit) ----------------
        bulk(Category.OTHERS,
                "DIRT", 1, "COBBLESTONE", 2, "COBBLED_DEEPSLATE", 2, "NETHERRACK", 1,
                "STONE", 3, "DEEPSLATE", 3, "SAND", 3, "RED_SAND", 3, "GRAVEL", 3,
                "ANDESITE", 3, "DIORITE", 3, "GRANITE", 3, "END_STONE", 5, "GLASS", 10,
                "BUCKET", 450, "WATER_BUCKET", 460, "LAVA_BUCKET", 470, "MILK_BUCKET", 460,
                "ANVIL", 1500, "CHEST", 30, "TRAPPED_CHEST", 80, "FURNACE", 20, "BLAST_FURNACE", 700,
                "SMOKER", 80, "HOPPER", 500, "DISPENSER", 150, "DROPPER", 100, "OBSERVER", 120,
                "PISTON", 100, "STICKY_PISTON", 180, "TNT", 300, "REPEATER", 130, "COMPARATOR", 300,
                "DAYLIGHT_DETECTOR", 300, "RAIL", 20, "POWERED_RAIL", 200, "ACTIVATOR_RAIL", 150,
                "DETECTOR_RAIL", 150, "MINECART", 450, "ENCHANTING_TABLE", 6000, "BOOKSHELF", 300,
                "BOOK", 60, "ENCHANTED_BOOK", 2000, "EXPERIENCE_BOTTLE", 500, "END_CRYSTAL", 3000,
                "LODESTONE", 4000, "RESPAWN_ANCHOR", 3000, "ENDER_CHEST", 800, "BEACON", 40000,
                "CONDUIT", 8000, "NAME_TAG", 300, "SADDLE", 800, "DIAMOND_HORSE_ARMOR", 4000,
                "GOLDEN_HORSE_ARMOR", 800, "IRON_HORSE_ARMOR", 400, "LEATHER_HORSE_ARMOR", 100,
                "TURTLE_HELMET", 1500, "BOW", 60, "CROSSBOW", 100, "SHIELD", 150, "FISHING_ROD", 50,
                "SHEARS", 100, "FLINT_AND_STEEL", 100, "FLINT", 15, "STICK", 2, "TORCH", 4,
                "ENDER_CHEST", 800,
                // creative-only / hindi obtainable (mataas na presyo; pwede mong gawing 0)
                "BEDROCK", 100000, "BARRIER", 100000, "COMMAND_BLOCK", 100000,
                "CHAIN_COMMAND_BLOCK", 100000, "REPEATING_COMMAND_BLOCK", 100000,
                "COMMAND_BLOCK_MINECART", 100000, "STRUCTURE_BLOCK", 100000, "STRUCTURE_VOID", 100000,
                "JIGSAW", 100000, "LIGHT", 100000, "DEBUG_STICK", 100000, "KNOWLEDGE_BOOK", 100000,
                "SPAWNER", 100000, "TRIAL_SPAWNER", 100000, "VAULT", 100000,
                "REINFORCED_DEEPSLATE", 100000, "END_PORTAL_FRAME", 100000, "BUDDING_AMETHYST", 100000,
                "PETRIFIED_OAK_SLAB", 100000, "TEST_BLOCK", 100000, "TEST_INSTANCE_BLOCK", 100000);

        // ---------------- Compressed blocks (9x/4x ng base) ----------------
        derive("IRON_BLOCK", "IRON_INGOT", 9);
        derive("GOLD_BLOCK", "GOLD_INGOT", 9);
        derive("DIAMOND_BLOCK", "DIAMOND", 9);
        derive("EMERALD_BLOCK", "EMERALD", 9);
        derive("LAPIS_BLOCK", "LAPIS_LAZULI", 9);
        derive("REDSTONE_BLOCK", "REDSTONE", 9);
        derive("COAL_BLOCK", "COAL", 9);
        derive("COPPER_BLOCK", "COPPER_INGOT", 9);
        derive("NETHERITE_BLOCK", "NETHERITE_INGOT", 9);
        derive("RAW_IRON_BLOCK", "RAW_IRON", 9);
        derive("RAW_GOLD_BLOCK", "RAW_GOLD", 9);
        derive("RAW_COPPER_BLOCK", "RAW_COPPER", 9);
        derive("QUARTZ_BLOCK", "QUARTZ", 4);
        derive("AMETHYST_BLOCK", "AMETHYST_SHARD", 4);
        derive("HAY_BLOCK", "WHEAT", 9);
        derive("BAMBOO_BLOCK", "BAMBOO", 9);
        derive("DRIED_KELP_BLOCK", "DRIED_KELP", 9);
        derive("NETHER_WART_BLOCK", "NETHER_WART", 9);
        derive("MELON", "MELON_SLICE", 9);
        derive("SLIME_BLOCK", "SLIME_BALL", 9);
        derive("BONE_BLOCK", "BONE_MEAL", 9);
        derive("HONEY_BLOCK", "HONEY_BOTTLE", 4);
        derive("HONEYCOMB_BLOCK", "HONEYCOMB", 4);
        derive("GLOWSTONE", "GLOWSTONE_DUST", 4);

        // ---------------- Lahat ng natitira: pattern-based ----------------
        for (Material m : Material.values()) {
            if (!valid(m) || defaults.containsKey(m)) continue;
            defaults.put(m, Text.round2(patternPrice(m)));
            if (!categories.containsKey(m)) {
                categories.put(m, m.name().endsWith("_ORE") ? Category.MINERALS : Category.OTHERS);
            }
        }
    }

    private double patternPrice(Material m) {
        String n = m.name();

        if (n.endsWith("_SPAWN_EGG")) return 5000;
        if (n.startsWith("MUSIC_DISC_")) return 2000;
        if (n.endsWith("_POTTERY_SHERD")) return 300;
        if (n.endsWith("_SMITHING_TEMPLATE")) return 1500;
        if (n.endsWith("_BANNER_PATTERN")) return 200;
        if (n.endsWith("_HEAD") || n.endsWith("_SKULL")) return 2000;
        if (n.startsWith("INFESTED_")) return 100;

        // Ores (deepslate = +10% ng base ore)
        if (n.endsWith("_ORE")) {
            Material base = Material.getMaterial(n.replace("DEEPSLATE_", ""));
            Double d = base == null ? null : defaults.get(base);
            return d == null ? 200 : d * 1.1;
        }

        // Tools / armor: tier x pieces
        int us = n.indexOf('_');
        if (us > 0) {
            Double tier = TIER.get(n.substring(0, us));
            Integer pieces = PIECES.get(n.substring(us + 1));
            if (tier != null && pieces != null) return tier * pieces;
        }

        for (Map.Entry<String, Double> e : SUFFIX.entrySet()) {
            if (n.endsWith(e.getKey())) return e.getValue();
        }

        if (n.contains("COPPER")) return 360;
        if (n.startsWith("COOKED_")) return 70;
        if (m.isEdible()) return 35;
        if (m.isBlock()) return 4;
        return 20;
    }
}
