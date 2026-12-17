package com.nksell;

import org.bukkit.configuration.ConfigurationSection;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * Multiplier per category. Habang dumadami ang naibenta mo sa isang category,
 * tumataas ang multiplier (1.1x, 1.2x ... hanggang max).
 */
public final class MultiplierManager {
    private record Rule(double step, double increment, double max) {
        int maxLevel() {
            return (int) Math.max(0, Math.round((max - 1.0) / increment));
        }
    }

    private final NKsell plugin;
    private final PlayerDataManager data;
    private final Map<Category, Rule> rules = new EnumMap<>(Category.class);

    public MultiplierManager(NKsell plugin, PlayerDataManager data) {
        this.plugin = plugin;
        this.data = data;
    }

    public void load() {
        rules.clear();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("multipliers");
        for (Category c : Category.values()) {
            double step = 100000, inc = 0.1, max = 10.0;
            if (sec != null && sec.isConfigurationSection(c.name())) {
                ConfigurationSection r = sec.getConfigurationSection(c.name());
                step = r.getDouble("step", step);
                inc = r.getDouble("increment", inc);
                max = r.getDouble("max", max);
            }
            if (step <= 0) step = 100000;
            if (inc <= 0) inc = 0.1;
            if (max < 1) max = 1;
            rules.put(c, new Rule(step, inc, max));
        }
    }

    public int level(UUID id, Category c) {
        Rule r = rules.get(c);
        int lvl = (int) Math.floor(data.getSold(id, c) / r.step());
        return Math.min(lvl, r.maxLevel());
    }

    public double multiplier(UUID id, Category c) {
        Rule r = rules.get(c);
        double m = 1.0 + level(id, c) * r.increment();
        m = Math.round(m * 100.0) / 100.0;
        return Math.min(m, r.max());
    }

    public boolean isMax(UUID id, Category c) {
        return level(id, c) >= rules.get(c).maxLevel();
    }

    /** Total na kailangang maibenta (base value) para sa susunod na level. */
    public double nextThreshold(UUID id, Category c) {
        Rule r = rules.get(c);
        return (level(id, c) + 1) * r.step();
    }

    public double maxMultiplier(Category c) {
        return rules.get(c).max();
    }
}
