package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.PriceStats;
import dev.lsdmc.silkAH.model.SearchState;
import dev.lsdmc.silkAH.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class ListItemMenu {
    private final SilkAH plugin;

    public ListItemMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search;
        private final Double price; private final Integer hours;
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search, Double price, Integer hours) {
            this.plugin = plugin;
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.search = search; this.price = price; this.hours = hours;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }
        public Double getPrice() { return price; }
        public Integer getHours() { return hours; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String action = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if (action == null) return;
            if (action.equals("list:back")) {
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("list:setprice")) {
                new dev.lsdmc.silkAH.gui.AnvilNumberPrompt(plugin).open(p, "list:price", this, price == null ? "" : String.valueOf(price));
            } else if (action.startsWith("list:usemedian:")) {
                try {
                    double median = Double.parseDouble(action.substring(15));
                    new dev.lsdmc.silkAH.gui.ListItemMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, median, hours);
                } catch (NumberFormatException ignored) {}
            } else if (action.startsWith("list:dur:")) {
                try {
                    int h = Integer.parseInt(action.substring(9));
                    new dev.lsdmc.silkAH.gui.ListItemMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, price, h);
                } catch (NumberFormatException ignored) {}
            } else if (action.equals("list:confirm")) {
                ItemStack inHand = p.getInventory().getItemInMainHand();
                if (inHand == null || inHand.getType() == Material.AIR) {
                    p.sendMessage(plugin.getMessages().msg("hold-item")); return;
                }
                if (price == null || price <= 0) {
                    p.sendMessage(plugin.getMessages().msg("invalid-price")); return;
                }
                int finalHours = (hours == null || hours <= 0) ? plugin.getLimitManager().getDefaultDurationHours(p) : hours;
                plugin.getListingManager().listItem(p, inHand, price, finalHours * 3600000L);
                p.getInventory().setItemInMainHand(null);
                p.sendMessage(plugin.getMessages().msg("listed", java.util.Map.of("price", Text.money(price), "hours", String.valueOf(finalHours))));
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search) {
        Double price = null;
        Integer hours = plugin.getLimitManager().getDefaultDurationHours(p);
        open(p, prevPage, prevCategory, myOnly, search, price, hours);
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search, Double price, Integer hours) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, myOnly, search, price, hours), 27, plugin.getMessages().guiTitle("title-list"));
        NamespacedKey actionKey = new NamespacedKey(plugin, "action");

        ItemStack inHand = p.getInventory().getItemInMainHand();
        if (inHand == null || inHand.getType() == Material.AIR) {
            inv.setItem(13, button(Material.BARRIER, Text.mm("<yellow>Hold an item to list</yellow>"), "list:none"));
        } else {
            ItemStack preview = inHand.clone();
            ItemMeta im = preview.getItemMeta();
            List<Component> lore = new ArrayList<>();
            if (price != null) lore.add(Text.mm("<gray>Price:</gray> <gold>$" + Text.money(price) + "</gold>"));
            if (hours != null) lore.add(Text.mm("<gray>Duration:</gray> <white>" + hours + "h</white>"));
            double taxPercent = plugin.getLimitManager().getTaxPercentForSeller(p.getUniqueId());
            if (price != null && taxPercent > 0) {
                double taxAmt = price * taxPercent / 100.0;
                lore.add(Text.mm("<gray>Tax:</gray> <white>" + taxPercent + "%</white> <gray>(~$" + Text.money(taxAmt) + ")</gray>"));
            }
            im.lore(lore);
            preview.setItemMeta(im);
            inv.setItem(13, preview);
        }

        // Set price
        inv.setItem(10, button(Material.NAME_TAG, Text.mm("<white>Set Price…</white>"), "list:setprice"));
        // Median price (if available)
        if (p.getInventory().getItemInMainHand() != null && p.getInventory().getItemInMainHand().getType() != Material.AIR) {
            PriceStats stats = plugin.getPriceHistoryManager().getStats(p.getInventory().getItemInMainHand().getType());
            if (stats.volume() > 0 && stats.median() > 0) {
                inv.setItem(11, button(Material.PAPER, Text.mm("<gray>Use median</gray> <white>$" + Text.money(stats.median()) + "</white>"), "list:usemedian:" + stats.median()));
            }
        }

        // Duration presets
        int def = plugin.getLimitManager().getDefaultDurationHours(p);
        int h = hours == null ? def : hours;
        inv.setItem(15, button(Material.CLOCK, Text.mm((h==12?"<gold>":"<gray>") + "12h" + (h==12?"</gold>":"</gray>")), "list:dur:12"));
        inv.setItem(16, button(Material.CLOCK, Text.mm((h==24?"<gold>":"<gray>") + "24h" + (h==24?"</gold>":"</gray>")), "list:dur:24"));
        inv.setItem(17, button(Material.CLOCK, Text.mm((h==48?"<gold>":"<gray>") + "48h" + (h==48?"</gold>":"</gray>")), "list:dur:48"));

        // Confirm/back
        inv.setItem(18, button(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "list:back"));
        inv.setItem(26, button(Material.LIME_CONCRETE, Text.mm("<green>Confirm List</green>"), "list:confirm"));

        p.openInventory(inv);
    }

    private ItemStack button(Material m, Component name, String action) {
        ItemStack is = new ItemStack(m);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, action);
        is.setItemMeta(im);
        return is;
    }
}
