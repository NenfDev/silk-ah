package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.Listing;
import dev.lsdmc.silkAH.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple confirm-buy modal.
 */
public class ConfirmBuyMenu {
    private final SilkAH plugin;

    public ConfirmBuyMenu(SilkAH plugin) {
        this.plugin = plugin;
    }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage;
        private final String prevCategory;
        private final boolean prevMyOnly;
        private final String listingId;
        private final dev.lsdmc.silkAH.model.SearchState search;

        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, String listingId, dev.lsdmc.silkAH.model.SearchState search) {
            this.plugin = plugin;
            this.prevPage = prevPage;
            this.prevCategory = prevCategory;
            this.prevMyOnly = prevMyOnly;
            this.listingId = listingId;
            this.search = search;
        }

        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public String getListingId() { return listingId; }
        public dev.lsdmc.silkAH.model.SearchState getSearch() { return search; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;

            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            PersistentDataContainer pdc = clicked.getItemMeta().getPersistentDataContainer();
            String action = pdc.get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            String idStr = pdc.get(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING);
            if (action == null) return;

            if ("confirm".equalsIgnoreCase(action)) {
                try {
                    java.util.UUID id = java.util.UUID.fromString(idStr != null ? idStr : listingId);
                    plugin.getListingManager().buyListing(p, id);
                    p.closeInventory();
                    new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
                } catch (Exception ignored) {
                    p.sendMessage(plugin.getMessages().msg("confirm.error"));
                    p.closeInventory();
                    new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
                }
            } else if ("cancel".equalsIgnoreCase(action)) {
                p.sendMessage(plugin.getMessages().msg("confirm.cancelled"));
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player player, Listing listing, int prevPage, String prevCategory, boolean prevMyOnly, dev.lsdmc.silkAH.model.SearchState search) {
        int size = 27;
        String title = plugin.getMessages().guiTitle("title-confirm-buy");
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, prevMyOnly, listing.getId().toString(), search), size, title);

        // Center summary (slot 13)
        ItemStack display = listing.getItem().clone();
        ItemMeta meta = display.getItemMeta();
        double price = listing.getPrice();
        String sellerName = Bukkit.getOfflinePlayer(listing.getSeller()).getName();
        String displaySeller = sellerName == null ? shortUuid(listing.getSeller()) : sellerName;
        meta.lore(plugin.getMessages().guiLore("item-confirm-lore", java.util.Map.of(
                "price", Text.money(price),
                "seller", displaySeller,
                "time", formatTimeLeft(listing.getExpiresAt())
        )));
        // tag the listing id on the display item too (not necessary but helpful)
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING, listing.getId().toString());
        display.setItemMeta(meta);
        inv.setItem(13, display);

        // Confirm button (slot 11)
        inv.setItem(11, action(Material.LIME_CONCRETE, plugin.getMessages().guiLabel("label-confirm"), "confirm", listing.getId().toString()));
        // Cancel button (slot 15)
        inv.setItem(15, action(Material.RED_CONCRETE, plugin.getMessages().guiLabel("label-cancel"), "cancel", listing.getId().toString()));

        player.openInventory(inv);
    }

    private ItemStack action(Material mat, net.kyori.adventure.text.Component name, String action, String listingId) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        PersistentDataContainer pdc = im.getPersistentDataContainer();
        pdc.set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, action);
        pdc.set(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING, listingId);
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
