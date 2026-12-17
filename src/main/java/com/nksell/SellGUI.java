package com.nksell;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SellGUI implements Listener {
    public static final int SIZE = 54;
    public static final int ITEM_AREA = 45; // slots 0..44 ang lagayan ng items
    public static final int SELL_SLOT = 48;
    public static final int INFO_SLOT = 49;
    public static final int ALL_SLOT = 50;

    public static final class Holder implements InventoryHolder {
        private Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class SaleResult {
        public final Map<Category, Double> base = new EnumMap<>(Category.class);
        public int items;
        public int skipped;
    }

    private final NKsell plugin;

    public SellGUI(NKsell plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ open

    public void open(Player p) {
        Holder h = new Holder();
        Inventory inv = plugin.getServer().createInventory(h, SIZE, Text.c("<gold><bold>NKsell <dark_gray>- <gray>Ilagay ang ibebenta"));
        h.inv = inv;
        for (int i = ITEM_AREA; i < SIZE; i++) inv.setItem(i, Items.filler());
        inv.setItem(SELL_SLOT, Items.of(Material.LIME_CONCRETE, "<green><bold>SELL",
                "<gray>I-click para ibenta lahat ng", "<gray>nasa itaas na items."));
        inv.setItem(ALL_SLOT, Items.of(Material.HOPPER, "<aqua><bold>SELL ALL",
                "<gray>Ibebenta lahat ng sellable items", "<gray>sa inventory mo.",
                "<dark_gray>(Hindi kasama ang enchanted /", "<dark_gray>may custom name na items)"));
        p.openInventory(inv);
        updatePreview(p, inv);
    }

    // ------------------------------------------------------------------ sale logic

    private boolean sellable(ItemStack it, boolean skipCustom) {
        if (it == null || it.getType().isAir()) return false;
        if (plugin.prices().getPrice(it.getType()) <= 0) return false;
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            // Huwag mawala ang laman ng shulker/chest/bundle
            if (meta instanceof BlockStateMeta bsm && bsm.hasBlockState()
                    && bsm.getBlockState() instanceof Container c && !c.getInventory().isEmpty()) {
                return false;
            }
            if (meta instanceof BundleMeta bm && bm.hasItems()) return false;
            if (skipCustom && (meta.hasEnchants() || meta.hasDisplayName() || meta.hasLore())) return false;
        }
        return true;
    }

    private double durabilityFactor(ItemStack it) {
        int max = it.getType().getMaxDurability();
        if (max <= 0) return 1.0;
        ItemMeta meta = it.getItemMeta();
        if (meta instanceof Damageable d) {
            double ratio = 1.0 - (d.getDamage() / (double) max);
            double min = plugin.getConfig().getDouble("min-durability-factor", 0.1);
            return Math.max(min, Math.min(1.0, ratio));
        }
        return 1.0;
    }

    /** Kinukuwenta (at inaalis kung remove=true) ang mga sellable na item sa slots from..to. */
    public SaleResult evaluate(Inventory inv, int from, int to, boolean remove, boolean skipCustom) {
        SaleResult r = new SaleResult();
        for (int i = from; i <= to; i++) {
            ItemStack it = inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            if (!sellable(it, skipCustom)) {
                r.skipped += it.getAmount();
                continue;
            }
            double unit = plugin.prices().getPrice(it.getType()) * durabilityFactor(it);
            Category c = plugin.prices().category(it.getType());
            r.base.merge(c, unit * it.getAmount(), Double::sum);
            r.items += it.getAmount();
            if (remove) inv.setItem(i, null);
        }
        return r;
    }

    public double total(Player p, SaleResult r) {
        double global = plugin.getConfig().getDouble("global-sell-multiplier", 1.0);
        UUID id = p.getUniqueId();
        double total = 0;
        for (Map.Entry<Category, Double> e : r.base.entrySet()) {
            total += e.getValue() * plugin.multipliers().multiplier(id, e.getKey()) * global;
        }
        return Text.round2(total);
    }

    /** I-credit ang pera, i-update ang progress, at magpadala ng message. */
    public void complete(Player p, SaleResult r) {
        if (r.items <= 0) {
            Text.send(p, "<red>Walang sellable na item.");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        UUID id = p.getUniqueId();
        double total = total(p, r);

        Map<Category, Double> usedMult = new EnumMap<>(Category.class);
        Map<Category, Integer> levelBefore = new EnumMap<>(Category.class);
        for (Category c : r.base.keySet()) {
            usedMult.put(c, plugin.multipliers().multiplier(id, c));
            levelBefore.put(c, plugin.multipliers().level(id, c));
        }

        plugin.economy().deposit(p, total);
        for (Map.Entry<Category, Double> e : r.base.entrySet()) {
            plugin.data().addSold(id, e.getKey(), e.getValue());
        }

        Text.send(p, "<green>Nabenta mo ang <white>" + r.items + " <green>items for <gold>" + Text.money(total) + "<green>!");
        for (Map.Entry<Category, Double> e : usedMult.entrySet()) {
            if (e.getValue() > 1.0) {
                Text.send(p, e.getKey().colored() + " <gray>multiplier: <yellow>" + Text.mult(e.getValue()));
            }
        }
        for (Category c : r.base.keySet()) {
            int after = plugin.multipliers().level(id, c);
            if (after > levelBefore.get(c)) {
                Text.send(p, "<gold><bold>LEVEL UP! <reset>" + c.colored() + " <gray>multiplier ay <green>"
                        + Text.mult(plugin.multipliers().multiplier(id, c)) + " <gray>na!");
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            }
        }
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
    }

    private void updatePreview(Player p, Inventory inv) {
        SaleResult r = evaluate(inv, 0, ITEM_AREA - 1, false, false);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Items: <white>" + r.items);
        lore.add("<gray>Kikitain mo: <gold>" + Text.money(total(p, r)));
        for (Category c : r.base.keySet()) {
            double m = plugin.multipliers().multiplier(p.getUniqueId(), c);
            lore.add(c.colored() + " <gray>(<yellow>" + Text.mult(m) + "<gray>)");
        }
        if (r.skipped > 0) {
            lore.add("<red>" + r.skipped + " item(s) ang hindi mabebenta");
        }
        inv.setItem(INFO_SLOT, Items.of(Material.PAPER, "<yellow><bold>Preview", lore));
    }

    // ------------------------------------------------------------------ events

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof Holder)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;

        if (e.getClick() == ClickType.DOUBLE_CLICK) {
            e.setCancelled(true);
            return;
        }

        if (e.getClickedInventory() == top && e.getRawSlot() >= ITEM_AREA) {
            e.setCancelled(true);
            int slot = e.getRawSlot();
            if (slot == SELL_SLOT) {
                SaleResult r = evaluate(top, 0, ITEM_AREA - 1, true, false);
                complete(p, r);
                if (r.skipped > 0) {
                    Text.send(p, "<yellow>" + r.skipped + " item(s) ang hindi mabebenta, ibabalik pag sinara mo.");
                }
                updatePreview(p, top);
            } else if (slot == ALL_SLOT) {
                boolean skip = plugin.getConfig().getBoolean("sell-all-skip-custom-items", true);
                SaleResult r = evaluate(p.getInventory(), 0, 35, true, skip);
                complete(p, r);
            }
            return;
        }
        schedulePreview(p, top);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof Holder)) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;
        for (int raw : e.getRawSlots()) {
            if (raw >= ITEM_AREA && raw < SIZE) {
                e.setCancelled(true);
                return;
            }
        }
        schedulePreview(p, top);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof Holder)) return;
        if (!(e.getPlayer() instanceof Player p)) return;
        for (int i = 0; i < ITEM_AREA; i++) {
            ItemStack it = top.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            top.setItem(i, null);
            Map<Integer, ItemStack> left = p.getInventory().addItem(it);
            for (ItemStack rest : left.values()) {
                p.getWorld().dropItemNaturally(p.getLocation(), rest);
            }
        }
    }

    private void schedulePreview(Player p, Inventory top) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (p.isOnline() && top.getHolder() instanceof Holder) updatePreview(p, top);
        });
    }
}
