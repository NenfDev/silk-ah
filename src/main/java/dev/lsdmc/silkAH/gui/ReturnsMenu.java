package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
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

public class ReturnsMenu {
    private final SilkAH plugin;
    public ReturnsMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search;
        private final java.util.UUID target;
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search, java.util.UUID target) {
            this.plugin = plugin; this.prevPage=prevPage; this.prevCategory=prevCategory; this.prevMyOnly=prevMyOnly; this.search=search; this.target=target;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }
        public java.util.UUID getTarget() { return target; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String action = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if (action == null) return;
            if (action.equals("returns:back")) {
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("returns:claim")) {
                int count = plugin.getListingManager().claimReturns(p);
                if (count <= 0) p.sendMessage(plugin.getMessages().msg("no-returns"));
                else {
                    String plural = count == 1 ? "" : "s";
                    p.sendMessage(plugin.getMessages().msg("claimed-returns", java.util.Map.of("count", String.valueOf(count), "plural", plural)));
                }
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search) {
        open(p, prevPage, prevCategory, myOnly, search, p.getUniqueId());
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search, java.util.UUID target) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, myOnly, search, target), 27, plugin.getMessages().guiTitle("title-returns"));

        // Summary item
        int count = plugin.getListingManager().getPendingReturnsCount(target);
        ItemStack chest = new ItemStack(Material.CHEST);
        ItemMeta im = chest.getItemMeta();
        String name = Bukkit.getOfflinePlayer(target).getName();
        im.displayName(Text.mm("<white>Returns: " + (name == null ? target.toString() : name) + "</white>"));
        List<Component> lore = new ArrayList<>();
        if (count <= 0) lore.add(Text.mm("<yellow>No items to claim.</yellow>"));
        else lore.add(Text.mm("<gray>Pending stacks:</gray> <white>" + count + "</white>"));
        im.lore(lore);
        chest.setItemMeta(im);
        inv.setItem(13, chest);

        if (target.equals(p.getUniqueId())) {
            inv.setItem(11, button(Material.LIME_CONCRETE, Text.mm("<green>Claim All</green>"), "returns:claim"));
        } else {
            inv.setItem(11, button(Material.BARRIER, Text.mm("<red>View Only</red>"), "returns:none"));
        }
        inv.setItem(15, button(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "returns:back"));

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
