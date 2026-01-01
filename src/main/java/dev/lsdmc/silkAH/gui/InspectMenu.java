package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.Listing;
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

public class InspectMenu {
    private final SilkAH plugin;
    public InspectMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search; private final String listingId;
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search, String listingId) {
            this.plugin = plugin;
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.search = search; this.listingId = listingId;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }
        public String getListingId() { return listingId; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            var clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            var meta = clicked.getItemMeta();
            String action = meta.getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            String idStr = meta.getPersistentDataContainer().get(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING);
            if (action == null) return;

            if ("inspect:back".equalsIgnoreCase(action)) {
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if ("inspect:watch".equalsIgnoreCase(action)) {
                try {
                    java.util.UUID id = java.util.UUID.fromString(idStr);
                    var opt = plugin.getListingManager().getById(id);
                    if (opt.isPresent()) {
                        var l = opt.get();
                        boolean nowAdded = plugin.getWatchlistManager().toggle(p, l.getItem().getType());
                        p.sendMessage(plugin.getMessages().msg(nowAdded ? "watch.added-simple" : "watch.removed-simple", java.util.Map.of("material", l.getItem().getType().name())));
                    }
                } catch (Exception ignored) {}
            } else if ("inspect:buy".equalsIgnoreCase(action)) {
                try {
                    java.util.UUID id = java.util.UUID.fromString(idStr);
                    var opt = plugin.getListingManager().getById(id);
                    if (opt.isPresent()) {
                        new ConfirmBuyMenu(plugin).open(p, opt.get(), prevPage, prevCategory, prevMyOnly, search);
                    }
                } catch (Exception ignored) {}
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, Listing l, int prevPage, String prevCat, boolean myOnly, SearchState search) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCat, myOnly, search, l.getId().toString()), 27, plugin.getMessages().guiTitle("title-inspect"));
        // Item preview
        ItemStack display = l.getItem().clone();
        ItemMeta meta = display.getItemMeta();
        List<Component> lore = new ArrayList<>();
        String sellerName = Bukkit.getOfflinePlayer(l.getSeller()).getName();
        String displaySeller = sellerName == null ? shortUuid(l.getSeller()) : sellerName;
        lore.add(Text.mm("<yellow>Price:</yellow> <gold>$" + Text.money(l.getPrice()) + "</gold>"));
        lore.add(Text.mm("<gray>Seller:</gray> <white>" + displaySeller + "</white>"));
        lore.add(Text.mm("<gray>Time left:</gray> <white>" + formatTimeLeft(l.getExpiresAt()) + "</white>"));
        meta.lore(lore);
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING, l.getId().toString());
        display.setItemMeta(meta);
        inv.setItem(13, display);

        // Buttons
        inv.setItem(11, button(Material.LIME_CONCRETE, Text.mm("<green>Buy</green>"), "inspect:buy", l.getId().toString()));
        inv.setItem(15, button(Material.BELL, Text.mm("<yellow>Watch/Unwatch</yellow>"), "inspect:watch", l.getId().toString()));
        inv.setItem(18, button(Material.ARROW, Text.mm("<white>Back</white>"), "inspect:back", l.getId().toString()));

        p.openInventory(inv);
    }

    private ItemStack button(Material mat, Component name, String action, String id) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        var pdc = im.getPersistentDataContainer();
        pdc.set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, action);
        pdc.set(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING, id);
        is.setItemMeta(im);
        return is;
    }

    private String shortUuid(java.util.UUID id) {
        String s = id.toString();
        int dash = s.indexOf('-');
        return dash > 0 ? s.substring(0, dash) : s;
    }

    private String formatTimeLeft(long expiresAt) {
        long now = System.currentTimeMillis();
        long ms = Math.max(0, expiresAt - now);
        long totalSeconds = ms / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m " + seconds + "s";
        return seconds + "s";
    }
}
