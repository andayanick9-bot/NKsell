package com.nksell;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;

/**
 * Gumagamit ng Vault economy kung meron (reflection, kaya walang hard dependency).
 * Kung wala, built-in balance ang gagamitin.
 */
public final class EconomyHook {
    private final NKsell plugin;
    private final PlayerDataManager data;
    private Object vault;
    private Method deposit;
    private Method balance;
    private boolean warned;

    public EconomyHook(NKsell plugin, PlayerDataManager data) {
        this.plugin = plugin;
        this.data = data;
    }

    private void resolve() {
        if (vault != null) return;
        if (!plugin.getConfig().getBoolean("use-vault", true)) return;
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return;
        try {
            Class<?> cls = Class.forName("net.milkbowl.vault.economy.Economy");
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(cls);
            if (rsp == null) return;
            vault = rsp.getProvider();
            deposit = cls.getMethod("depositPlayer", OfflinePlayer.class, double.class);
            balance = cls.getMethod("getBalance", OfflinePlayer.class);
            plugin.getLogger().info("Naka-hook sa Vault economy: " + vault.getClass().getSimpleName());
        } catch (Exception ex) {
            vault = null;
            if (!warned) {
                warned = true;
                plugin.getLogger().warning("Hindi ma-hook ang Vault, built-in economy muna: " + ex.getMessage());
            }
        }
    }

    public boolean usingVault() {
        resolve();
        return vault != null;
    }

    public void deposit(OfflinePlayer p, double amount) {
        resolve();
        if (vault != null) {
            try {
                deposit.invoke(vault, p, amount);
                return;
            } catch (Exception ex) {
                plugin.getLogger().warning("Vault deposit failed, built-in balance ang ginamit: " + ex.getMessage());
            }
        }
        data.addBalance(p.getUniqueId(), amount);
    }

    public double balance(OfflinePlayer p) {
        resolve();
        if (vault != null) {
            try {
                return (Double) balance.invoke(vault, p);
            } catch (Exception ignored) {
            }
        }
        return data.getBalance(p.getUniqueId());
    }
}
