package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.manager.CategoryManager;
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
import java.util.stream.Collectors;

public class MaterialPickerMenu {
    private final SilkAH plugin;
    public MaterialPickerMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search;
        private final String catKey; private final int page; private final String context; // "watch" or "search"
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search, String catKey, int page, String context) {
            this.plugin = plugin;
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.search = search; this.catKey = catKey; this.page = page; this.context = context;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }
        public String getCatKey() { return catKey; }
        public int getPage() { return page; }
        public String getContext() { return context; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            var clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String action = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if (action == null) return;
            if (action.startsWith("mp:cat:")) {
                new dev.lsdmc.silkAH.gui.MaterialPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, action.substring(7), 0, context);
            } else if (action.equals("mp:back")) {
                if ("search".equalsIgnoreCase(context)) new SearchMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
                else new WatchlistMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("mp:next")) {
                new dev.lsdmc.silkAH.gui.MaterialPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, catKey, page + 1, context);
            } else if (action.startsWith("mp:pick:")) {
                String matName = action.substring(8);
                try {
                    org.bukkit.Material mat = org.bukkit.Material.valueOf(matName);
                    if ("search".equalsIgnoreCase(context)) {
                        SearchState next = new SearchState(search==null?null:search.query(), search==null?null:search.minPrice(), search==null?null:search.maxPrice(), search==null?null:search.sort(), mat, search==null?null:search.loreQuery(), search==null?null:search.enchantQuery(), search==null?null:search.seller());
                        new SearchMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, next);
                    } else new WatchEditMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, mat, null, null);
                } catch (IllegalArgumentException ignored) {}
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCat, boolean myOnly, SearchState search) {
        // default to first category if not selected
        String firstKey = plugin.getCategoryManager().getAll().stream().findFirst().map(CategoryManager.Category::getKey).orElse(null);
        open(p, prevPage, prevCat, myOnly, search, firstKey, 0, "watch");
    }

    public void open(Player p, int prevPage, String prevCat, boolean myOnly, SearchState search, String selCat, int page) {
        open(p, prevPage, prevCat, myOnly, search, selCat, page, "watch");
    }

    public void open(Player p, int prevPage, String prevCat, boolean myOnly, SearchState search, String selCat, int page, String context) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCat, myOnly, search, selCat, page, context), 54, plugin.getMessages().guiTitle("title-material-picker"));

        // category chips in top row (0-3)
        int slot = 0;
        NamespacedKey actionKey = new NamespacedKey(plugin, "action");
        for (CategoryManager.Category c : plugin.getCategoryManager().getAll()) {
            if (slot >= 4) break;
            boolean selected = selCat != null && selCat.equalsIgnoreCase(c.getKey());
            ItemStack is = new ItemStack(c.getIcon());
            ItemMeta im = is.getItemMeta();
            im.displayName(Text.mm((selected?"<gold>":"<white>") + c.getName() + (selected?"</gold>":"</white>")));
            List<Component> lore = new ArrayList<>();
            lore.add(Text.mm(selected?"<gray>Selected</gray>":"<gray>Click to filter</gray>"));
            im.lore(lore);
            im.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "mp:cat:" + c.getKey());
            is.setItemMeta(im);
            inv.setItem(slot++, is);
        }
        while (slot < 9) inv.setItem(slot++, spacer());

        // list materials for selected category
        List<Material> mats = new ArrayList<>();
        CategoryManager.Category cat = selCat == null ? null : plugin.getCategoryManager().getByKey(selCat);
        if (cat != null) mats.addAll(cat.getMaterials());
        // paginate
        int perPage = 36; // rows 2-5
        List<Material> pageItems = mats.stream().sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                .skip((long) page * perPage).limit(perPage).collect(Collectors.toList());
        int idx = 9;
        for (Material m : pageItems) {
            ItemStack is = new ItemStack(m);
            ItemMeta im = is.getItemMeta();
            im.displayName(Text.mm("<white>" + Text.pretty(m) + "</white>"));
            im.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "mp:pick:" + m.name());
            is.setItemMeta(im);
            inv.setItem(idx++, is);
        }

        // bottom controls
        inv.setItem(45, button(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "mp:back"));
        inv.setItem(49, button(Material.PAPER, plugin.getMessages().guiLabel("label-page", java.util.Map.of("current", String.valueOf(page + 1), "total", "?")), "mp:noop"));
        inv.setItem(53, button(Material.ARROW, plugin.getMessages().guiLabel("label-next"), "mp:next"));

        p.openInventory(inv);
    }

    private ItemStack spacer() {
        ItemStack is = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta im = is.getItemMeta();
        im.displayName(Text.mm(" "));
        is.setItemMeta(im);
        return is;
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
