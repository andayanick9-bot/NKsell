package com.nksell;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** /meta (farmable crops, highest -> lowest) at /price (lahat ng item). */
public final class PriceGUI implements Listener {
    public enum Mode {META, ALL}

    private static final int PER_PAGE = 45;
    private static final int PREV = 45;
    private static final int INFO = 49;
    private static final int NEXT = 53;

    public static final class Holder implements InventoryHolder {
        private Inventory inv;
        private final Mode mode;
        private final int page;

        Holder(Mode mode, int page) {
            this.mode = mode;
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final NKsell plugin;

    public PriceGUI(NKsell plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, Mode mode, int page) {
        List<Material> list = mode == Mode.META
                ? plugin.prices().sorted(Category.CROPS)
                : plugin.prices().sorted(null);
        int pages = Math.max(1, (int) Math.ceil(list.size() / (double) PER_PAGE));
        page = Math.max(0, Math.min(page, pages - 1));

        Holder h = new Holder(mode, page);
        String title = mode == Mode.META
                ? "<green><bold>Meta <dark_gray>- <gray>Farmable Crops"
                : "<aqua><bold>Price List";
        Inventory inv = plugin.getServer().createInventory(h, 54, Text.c(title));
        h.inv = inv;

        UUID id = p.getUniqueId();
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < list.size(); i++) {
            Material m = list.get(start + i);
            double price = plugin.prices().getPrice(m);
            Category c = plugin.prices().category(m);
            double mult = plugin.multipliers().multiplier(id, c);

            List<String> lore = new ArrayList<>();
            if (mode == Mode.META) lore.add("<dark_gray>Rank #" + (start + i + 1));
            if (price <= 0) {
                lore.add("<red>Hindi mabebenta");
            } else {
                lore.add("<gray>Presyo: <gold>" + Text.money(price));
                lore.add("<gray>Multiplier mo: <yellow>" + Text.mult(mult));
                lore.add("<gray>Makukuha mo: <green>" + Text.money(price * mult));
            }
            lore.add("<gray>Category: " + c.colored());
            inv.setItem(i, Items.of(m, "<white>" + Text.pretty(m), lore));
        }

        for (int i = PER_PAGE; i < 54; i++) inv.setItem(i, Items.filler());
        if (page > 0) inv.setItem(PREV, Items.of(Material.ARROW, "<yellow>Previous Page"));
        if (page < pages - 1) inv.setItem(NEXT, Items.of(Material.ARROW, "<yellow>Next Page"));
        inv.setItem(INFO, Items.of(Material.PAPER, "<gold>Page " + (page + 1) + "/" + pages,
                "<gray>" + list.size() + " items",
                mode == Mode.META ? "<gray>Pinakamataas -> pinakamababa" : "<gray>Pinakamataas -> pinakamababa"));
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getRawSlot();
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null) return;
        if (slot == PREV && clicked.getType() == Material.ARROW) {
            reopen(p, h.mode, h.page - 1);
        } else if (slot == NEXT && clicked.getType() == Material.ARROW) {
            reopen(p, h.mode, h.page + 1);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    private void reopen(Player p, Mode mode, int page) {
        plugin.getServer().getScheduler().runTask(plugin, () -> open(p, mode, page));
    }
}
