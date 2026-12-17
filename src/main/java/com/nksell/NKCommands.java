package com.nksell;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class NKCommands implements CommandExecutor, TabCompleter {
    private final NKsell plugin;

    public NKCommands(NKsell plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "sell" -> {
                Player p = player(sender);
                if (p != null) plugin.sellGUI().open(p);
            }
            case "meta" -> {
                Player p = player(sender);
                if (p != null) plugin.priceGUI().open(p, PriceGUI.Mode.META, 0);
            }
            case "price" -> price(sender, args);
            case "setprice" -> setPrice(sender, args);
            case "multiplier" -> multiplier(sender);
            case "nkbalance" -> {
                Player p = player(sender);
                if (p != null) {
                    Text.send(p, "<gray>Your balance: <gold>" + Text.money(plugin.economy().balance(p)));
                }
            }
            case "nksell" -> admin(sender, args);
            default -> {
                return false;
            }
        }
        return true;
    }

    private Player player(CommandSender s) {
        if (s instanceof Player p) return p;
        Text.send(s, "<red>This command is for players only.");
        return null;
    }

    private Material resolve(CommandSender s, String arg) {
        Material m;
        if (arg.equalsIgnoreCase("hand")) {
            if (!(s instanceof Player p)) {
                Text.send(s, "<red>'hand' cannot be used from the console.");
                return null;
            }
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand.getType().isAir()) {
                Text.send(s, "<red>You are not holding an item.");
                return null;
            }
            return hand.getType();
        }
        m = Material.matchMaterial(arg.toUpperCase(Locale.ROOT));
        if (m == null || !plugin.prices().has(m)) {
            Text.send(s, "<red>Unknown item: <white>" + arg);
            return null;
        }
        return m;
    }

    // ------------------------------------------------------------------ /price

    private void price(CommandSender sender, String[] args) {
        if (args.length == 0) {
            Player p = player(sender);
            if (p != null) plugin.priceGUI().open(p, PriceGUI.Mode.ALL, 0);
            return;
        }
        Material m = resolve(sender, args[0]);
        if (m == null) return;
        double price = plugin.prices().getPrice(m);
        Category c = plugin.prices().category(m);
        if (price <= 0) {
            Text.send(sender, "<white>" + Text.pretty(m) + " <red>- cannot be sold.");
            return;
        }
        String extra = "";
        if (sender instanceof Player p) {
            double mult = plugin.multipliers().multiplier(p.getUniqueId(), c);
            extra = " <gray>(x<yellow>" + Text.mult(mult) + " <gray>= <green>" + Text.money(price * mult) + "<gray>)";
        }
        Text.send(sender, "<white>" + Text.pretty(m) + "<gray>: <gold>" + Text.money(price) + extra
                + " <dark_gray>[" + c.colored() + "<dark_gray>]");
    }

    // ------------------------------------------------------------------ /setprice

    private void setPrice(CommandSender sender, String[] args) {
        if (!sender.hasPermission("nksell.admin")) {
            Text.send(sender, "<red>You do not have permission.");
            return;
        }
        if (args.length != 2) {
            Text.send(sender, "<yellow>Usage: /setprice <item|hand> <price>  <gray>(e.g. 1500, 1.5k, 2m)");
            return;
        }
        Material m = resolve(sender, args[0]);
        if (m == null) return;
        double amount;
        try {
            amount = Text.parseAmount(args[1]);
        } catch (NumberFormatException ex) {
            Text.send(sender, "<red>Invalid number: <white>" + args[1]);
            return;
        }
        if (amount < 0) {
            Text.send(sender, "<red>The price cannot be negative.");
            return;
        }
        double old = plugin.prices().getPrice(m);
        plugin.prices().setPrice(m, amount);
        Text.send(sender, "<white>" + Text.pretty(m) + "<gray>: <red>" + Text.money(old) + " <gray>-> <green>"
                + Text.money(amount) + (amount == 0 ? " <gray>(no longer sellable)" : ""));
    }

    // ------------------------------------------------------------------ /multiplier

    private void multiplier(CommandSender sender) {
        Player p = player(sender);
        if (p == null) return;
        UUID id = p.getUniqueId();
        Text.send(p, "<gold>Your multipliers:");
        for (Category c : Category.values()) {
            double mult = plugin.multipliers().multiplier(id, c);
            double sold = plugin.data().getSold(id, c);
            String progress = plugin.multipliers().isMax(id, c)
                    ? "<green>MAX"
                    : "<gray>" + Text.money(sold) + " / " + Text.money(plugin.multipliers().nextThreshold(id, c));
            Text.send(p, c.colored() + "<gray>: <yellow>" + Text.mult(mult) + " <dark_gray>| " + progress);
        }
    }

    // ------------------------------------------------------------------ /nksell

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("nksell.admin")) {
            Text.send(sender, "<red>You do not have permission.");
            return;
        }
        if (args.length == 0) {
            Text.send(sender, "<yellow>/nksell reload <gray>- reload the config and prices");
            Text.send(sender, "<yellow>/nksell reset <item|hand> <gray>- restore the default price");
            Text.send(sender, "<yellow>/setprice <item|hand> <price> <gray>- change an item's price");
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadAll();
                Text.send(sender, "<green>NKsell reloaded.");
            }
            case "reset" -> {
                if (args.length < 2) {
                    Text.send(sender, "<yellow>Usage: /nksell reset <item|hand>");
                    return;
                }
                Material m = resolve(sender, args[1]);
                if (m == null) return;
                plugin.prices().resetPrice(m);
                Text.send(sender, "<white>" + Text.pretty(m) + " <gray>reset to <gold>"
                        + Text.money(plugin.prices().getPrice(m)));
            }
            default -> Text.send(sender, "<red>Unknown subcommand.");
        }
    }

    // ------------------------------------------------------------------ tab complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        boolean itemArg = (name.equals("price") && args.length == 1)
                || (name.equals("setprice") && args.length == 1)
                || (name.equals("nksell") && args.length == 2 && args[0].equalsIgnoreCase("reset"));
        if (name.equals("nksell") && args.length == 1) {
            for (String s : List.of("reload", "reset")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            }
            return out;
        }
        if (itemArg) {
            String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
            if ("hand".startsWith(prefix)) out.add("hand");
            for (Material m : plugin.prices().sorted(null)) {
                String n = m.name().toLowerCase(Locale.ROOT);
                if (n.startsWith(prefix)) out.add(n);
                if (out.size() >= 50) break;
            }
        }
        return out;
    }
}
