package com.nksell;

import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

public final class NKsell extends JavaPlugin {
    private PriceManager prices;
    private PlayerDataManager data;
    private MultiplierManager multipliers;
    private EconomyHook economy;
    private SellGUI sellGUI;
    private PriceGUI priceGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Text.setSymbol(getConfig().getString("currency-symbol", "$"));

        prices = new PriceManager(this);
        data = new PlayerDataManager(this);
        multipliers = new MultiplierManager(this, data);
        economy = new EconomyHook(this, data);

        prices.load();
        data.load();
        multipliers.load();

        sellGUI = new SellGUI(this);
        priceGUI = new PriceGUI(this);
        getServer().getPluginManager().registerEvents(sellGUI, this);
        getServer().getPluginManager().registerEvents(priceGUI, this);

        NKCommands commands = new NKCommands(this);
        for (String name : new String[]{"sell", "meta", "price", "setprice", "multiplier", "nkbalance", "nksell"}) {
            PluginCommand pc = getCommand(name);
            if (pc != null) {
                pc.setExecutor(commands);
                pc.setTabCompleter(commands);
            }
        }

        long ticks = Math.max(1, getConfig().getLong("autosave-minutes", 5)) * 60L * 20L;
        getServer().getScheduler().runTaskTimer(this, () -> data.saveIfDirty(), ticks, ticks);

        getLogger().info("NKsell enabled.");
    }

    @Override
    public void onDisable() {
        // Isara ang bukas na sell GUI para maibalik ang items ng players
        for (Player p : getServer().getOnlinePlayers()) {
            InventoryHolder holder = p.getOpenInventory().getTopInventory().getHolder();
            if (holder instanceof SellGUI.Holder) p.closeInventory();
        }
        if (data != null) data.save();
    }

    public void reloadAll() {
        reloadConfig();
        Text.setSymbol(getConfig().getString("currency-symbol", "$"));
        prices.load();
        multipliers.load();
    }

    public PriceManager prices() {
        return prices;
    }

    public PlayerDataManager data() {
        return data;
    }

    public MultiplierManager multipliers() {
        return multipliers;
    }

    public EconomyHook economy() {
        return economy;
    }

    public SellGUI sellGUI() {
        return sellGUI;
    }

    public PriceGUI priceGUI() {
        return priceGUI;
    }
}
