package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.WatchEntry;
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

public class WatchlistMenu {
    private final SilkAH plugin;

    public WatchlistMenu(SilkAH plugin) { this.plugin = plugin; }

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
            if (action.equals("watch:back")) {
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("watch:clear")) {
                plugin.getWatchlistManager().clear(p);
                p.sendMessage(plugin.getMessages().msg("watch.cleared"));
                new dev.lsdmc.silkAH.gui.WatchlistMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("watch:add")) {
                new dev.lsdmc.silkAH.gui.MaterialPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("watch:suggest")) {
                new dev.lsdmc.silkAH.gui.SuggestionsMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.startsWith("watch:entry:")) {
                String matName = action.substring(12);
                try {
                    org.bukkit.Material mat = org.bukkit.Material.valueOf(matName);
                    if (event.isRightClick()) {
                        plugin.getWatchlistManager().removeWatch(p, mat);
                        p.sendMessage(plugin.getMessages().msg("watch.removed", java.util.Map.of("material", mat.name())));
                        new dev.lsdmc.silkAH.gui.WatchlistMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
                    } else if (event.isLeftClick()) {
                        java.util.Optional<dev.lsdmc.silkAH.model.WatchEntry> weOpt = plugin.getWatchlistManager().getWatch(p, mat);
                        Double min = null, max = null; String nq = null, lq = null, eq = null, seller = null;
                        if (weOpt.isPresent()) {
                            var we = weOpt.get();
                            min = we.getMinPrice(); max = we.getMaxPrice(); nq = we.getNameQuery(); lq = we.getLoreQuery(); eq = we.getEnchantQuery(); seller = we.getSeller();
                        }
                        new dev.lsdmc.silkAH.gui.WatchEditMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, mat, min, max, nq, lq, eq, seller);
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCat, boolean myOnly, SearchState search) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCat, myOnly, search), 54, plugin.getMessages().guiTitle("title-watchlist"));
        List<WatchEntry> entries = new ArrayList<>(plugin.getWatchlistManager().getWatches(p));
        int i = 0;
        for (WatchEntry w : entries) {
            if (i >= 45) break; // reserve bottom row for controls
            ItemStack is = new ItemStack(w.getKey());
            ItemMeta im = is.getItemMeta();
            im.displayName(Text.mm("<white>" + Text.pretty(w.getKey()) + "</white>"));
            List<Component> lore = new ArrayList<>();
            lore.add(Text.mm("<gray>Min:</gray> <white>" + (w.getMinPrice()==null?"—":Text.money(w.getMinPrice())) + "</white>"));
            lore.add(Text.mm("<gray>Max:</gray> <white>" + (w.getMaxPrice()==null?"—":Text.money(w.getMaxPrice())) + "</white>"));
            if (w.getNameQuery() != null) lore.add(Text.mm("<gray>Name contains:</gray> <white>" + truncate(w.getNameQuery()) + "</white>"));
            if (w.getLoreQuery() != null) lore.add(Text.mm("<gray>Lore contains:</gray> <white>" + truncate(w.getLoreQuery()) + "</white>"));
            if (w.getEnchantQuery() != null) lore.add(Text.mm("<gray>Enchant:</gray> <white>" + truncate(w.getEnchantQuery()) + "</white>"));
            if (w.getSeller() != null) lore.add(Text.mm("<gray>Seller:</gray> <white>" + truncate(w.getSeller()) + "</white>"));
            lore.add(Text.mm("<yellow>Right-click</yellow> Remove"));
            im.lore(lore);
            im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, "watch:entry:"+w.getKey().name());
            is.setItemMeta(im);
            inv.setItem(i++, is);
        }
        // buttons
        inv.setItem(45, button(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "watch:back"));
        inv.setItem(49, button(Material.LIME_CONCRETE, Text.mm("<green>Add Watch</green>"), "watch:add"));
        inv.setItem(50, button(Material.COMPASS, Text.mm("<white>Suggestions</white>"), "watch:suggest"));
        inv.setItem(53, button(Material.BARRIER, Text.mm("<red>Clear Watchlist</red>"), "watch:clear"));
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

    private String truncate(String s) {
        if (s == null) return "";
        return s.length() <= 20 ? s : s.substring(0, 19) + "…";
    }
}
