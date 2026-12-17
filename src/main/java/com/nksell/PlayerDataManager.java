package com.nksell;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerDataManager {
    public static final class Data {
        public double balance;
        public final Map<Category, Double> sold = new EnumMap<>(Category.class);
    }

    private final NKsell plugin;
    private final Map<UUID, Data> map = new HashMap<>();
    private boolean dirty;

    public PlayerDataManager(NKsell plugin) {
        this.plugin = plugin;
    }

    public Data get(UUID id) {
        return map.computeIfAbsent(id, k -> new Data());
    }

    public double getSold(UUID id, Category c) {
        return get(id).sold.getOrDefault(c, 0.0);
    }

    public void addSold(UUID id, Category c, double amount) {
        Data d = get(id);
        d.sold.merge(c, amount, Double::sum);
        dirty = true;
    }

    public double getBalance(UUID id) {
        return get(id).balance;
    }

    public void addBalance(UUID id, double amount) {
        get(id).balance += amount;
        dirty = true;
    }

    public void load() {
        map.clear();
        File file = new File(plugin.getDataFolder(), "players.yml");
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = yml.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            Data d = new Data();
            d.balance = players.getDouble(key + ".balance", 0);
            ConfigurationSection sold = players.getConfigurationSection(key + ".sold");
            if (sold != null) {
                for (String cat : sold.getKeys(false)) {
                    try {
                        d.sold.put(Category.valueOf(cat), sold.getDouble(cat));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
            map.put(id, d);
        }
    }

    public void saveIfDirty() {
        if (dirty) save();
    }

    public void save() {
        plugin.getDataFolder().mkdirs();
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, Data> e : map.entrySet()) {
            String base = "players." + e.getKey();
            yml.set(base + ".balance", e.getValue().balance);
            for (Map.Entry<Category, Double> s : e.getValue().sold.entrySet()) {
                yml.set(base + ".sold." + s.getKey().name(), s.getValue());
            }
        }
        try {
            yml.save(new File(plugin.getDataFolder(), "players.yml"));
            dirty = false;
        } catch (IOException ex) {
            plugin.getLogger().severe("Hindi ma-save ang players.yml: " + ex.getMessage());
        }
    }
}
