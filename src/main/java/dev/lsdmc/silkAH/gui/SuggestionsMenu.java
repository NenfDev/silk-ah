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

import java.util.List;

public class SuggestionsMenu {
    private final SilkAH plugin;
    public SuggestionsMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search;
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search) {
            this.plugin = plugin;
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.search = search;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            var clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String action = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if (action == null) return;
            if (action.equals("sug:back")) {
                new dev.lsdmc.silkAH.gui.WatchlistMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.startsWith("sug:pick:")) {
                String matName = action.substring(9);
                try {
                    org.bukkit.Material mat = org.bukkit.Material.valueOf(matName);
                    new dev.lsdmc.silkAH.gui.WatchEditMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, mat, null, null);
                } catch (IllegalArgumentException ignored) {}
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, myOnly, search), 54, plugin.getMessages().guiTitle("title-suggestions"));
        List<Material> mats = plugin.getSuggestionManager().topSuggestions(45);
        int i = 0;
        for (Material m : mats) {
            if (i >= 45) break;
            ItemStack is = new ItemStack(m);
            ItemMeta im = is.getItemMeta();
            im.displayName(Text.mm("<white>" + Text.pretty(m) + "</white>"));
            im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, "sug:pick:" + m.name());
            is.setItemMeta(im);
            inv.setItem(i++, is);
        }
        // Controls
        inv.setItem(45, button(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "sug:back"));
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
