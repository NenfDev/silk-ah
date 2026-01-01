package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.SearchState;
import dev.lsdmc.silkAH.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Compact search menu – text input only (step 1).
 */
public class SearchMenu {
    private final SilkAH plugin;

    public SearchMenu(SilkAH plugin) {
        this.plugin = plugin;
    }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage;
        private final String prevCategory;
        private final boolean prevMyOnly;
        private final SearchState search;

        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search) {
            this.plugin = plugin;
            this.prevPage = prevPage;
            this.prevCategory = prevCategory;
            this.prevMyOnly = prevMyOnly;
            this.search = search;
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
            if (action.equals("nav:back")) {
                new SlimViewMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("search:clear")) {
                new SlimViewMenu(plugin).open(p, 0, prevCategory, prevMyOnly, null);
            } else if (action.equals("search:text")) {
                new dev.lsdmc.silkAH.gui.AnvilSearchPrompt(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, "query");
            } else if (action.equals("search:lore")) {
                new dev.lsdmc.silkAH.gui.AnvilSearchPrompt(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, "lore");
            } else if (action.equals("search:enchant")) {
                new dev.lsdmc.silkAH.gui.AnvilSearchPrompt(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, "enchant");
            } else if (action.equals("search:seller")) {
                new dev.lsdmc.silkAH.gui.SellerPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("search:material")) {
                new dev.lsdmc.silkAH.gui.MaterialPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, null, 0, "search");
            } else if (action.startsWith("search:price:")) {
                String[] parts = action.split(":");
                Double min = null, max = null;
                if (parts.length >= 4) {
                    if (!"null".equalsIgnoreCase(parts[2])) try { min = Double.parseDouble(parts[2]); } catch (NumberFormatException ignored) {}
                    if (!"null".equalsIgnoreCase(parts[3])) try { max = Double.parseDouble(parts[3]); } catch (NumberFormatException ignored) {}
                }
                SearchState next = new SearchState(search==null?null:search.query(), min, max, search==null?null:search.sort(), search==null?null:search.material(), search==null?null:search.loreQuery(), search==null?null:search.enchantQuery(), search==null?null:search.seller());
                new SlimViewMenu(plugin).open(p, 0, prevCategory, prevMyOnly, next);
            } else if (action.startsWith("search:sort:")) {
                String key = action.substring(12);
                SearchState.Sort sort = null;
                try { sort = SearchState.Sort.valueOf(key); } catch (IllegalArgumentException ignored) {}
                SearchState next = new SearchState(search==null?null:search.query(), search==null?null:search.minPrice(), search==null?null:search.maxPrice(), sort, search==null?null:search.material(), search==null?null:search.loreQuery(), search==null?null:search.enchantQuery(), search==null?null:search.seller());
                new SlimViewMenu(plugin).open(p, 0, prevCategory, prevMyOnly, next);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player player, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search) {
        int size = 27;
        String title = plugin.getMessages().guiTitle("title-search");
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, prevMyOnly, search), size, title);

        // Enter text (center)
        String q = (search != null && search.query() != null && !search.query().isBlank()) ? search.query() : "Enter text";
        if (q.length() > 24) q = q.substring(0, 23) + "…";
        inv.setItem(13, action(Material.NAME_TAG, Text.mm("<white>" + q + "</white>"), "search:text"));

        // Price range presets (row 2)
        Double min = search == null ? null : search.minPrice();
        Double max = search == null ? null : search.maxPrice();
        boolean noneSel = min == null && max == null;
        // Reposition price presets to avoid clashes with advanced controls
        inv.setItem(9, action(Material.GRAY_DYE, Text.mm((noneSel?"<gold>":"<gray>") + "Any Price" + (noneSel?"</gold>":"</gray>")), "search:price:null:null"));

        boolean p1 = min == null && max != null && max <= 500.0;
        inv.setItem(23, action(Material.IRON_NUGGET, Text.mm((p1?"<gold>":"<gray>") + "<= $500" + (p1?"</gold>":"</gray>")), "search:price:null:500"));

        boolean p2 = min != null && min >= 500.0 && max != null && max <= 5000.0;
        inv.setItem(24, action(Material.GOLD_NUGGET, Text.mm((p2?"<gold>":"<gray>") + "$500–$5k" + (p2?"</gold>":"</gray>")), "search:price:500:5000"));

        boolean p3 = min != null && min >= 5000.0 && max != null && max <= 50000.0;
        inv.setItem(25, action(Material.EMERALD, Text.mm((p3?"<gold>":"<gray>") + "$5k–$50k" + (p3?"</gold>":"</gray>")), "search:price:5000:50000"));

        boolean p4 = min != null && min >= 50000.0 && max == null;
        inv.setItem(17, action(Material.DIAMOND, Text.mm((p4?"<gold>":"<gray>") + ">$50k+" + (p4?"</gold>":"</gray>")), "search:price:50000:null"));

        // Sort toggles (row 3)
        SearchState.Sort sort = search == null ? null : search.sort();
        boolean asc = sort == SearchState.Sort.PRICE_ASC;
        boolean desc = sort == SearchState.Sort.PRICE_DESC;
        boolean soon = sort == SearchState.Sort.ENDING_SOON;
        boolean newest = sort == SearchState.Sort.NEWEST || sort == null;
        inv.setItem(19, action(Material.PAPER, Text.mm((asc?"<gold>":"<gray>") + "Sort: Price ▲" + (asc?"</gold>":"</gray>")), "search:sort:PRICE_ASC"));
        inv.setItem(20, action(Material.PAPER, Text.mm((desc?"<gold>":"<gray>") + "Sort: Price ▼" + (desc?"</gold>":"</gray>")), "search:sort:PRICE_DESC"));
        inv.setItem(21, action(Material.CLOCK, Text.mm((soon?"<gold>":"<gray>") + "Ending Soon" + (soon?"</gold>":"</gray>")), "search:sort:ENDING_SOON"));
        inv.setItem(22, action(Material.MAP, Text.mm((newest?"<gold>":"<gray>") + "Newest" + (newest?"</gold>":"</gray>")), "search:sort:NEWEST"));

        // Advanced fields (row 1 & 2 extras)
        // Material picker
        boolean hasMat = search != null && search.material() != null;
        String matName = hasMat ? search.material().name() : "Any Material";
        inv.setItem(11, action(Material.COMPASS, Text.mm((hasMat?"<gold>":"<gray>") + "Material" + (hasMat?": </gold><white>"+matName+"</white>":"</gray>")), "search:material"));
        // Move preset previously at 11 to 12+ (shifted below already accounted? we will ensure unique slots)
        // Name is already slot 13
        // Lore
        String lq = (search != null ? search.loreQuery() : null);
        inv.setItem(14, action(Material.BOOK, Text.mm("<gray>Lore:</gray> <white>" + (lq==null||lq.isBlank()?"(any)":(lq.length()>18?lq.substring(0,17)+"…":lq)) + "</white>"), "search:lore"));
        // Enchant
        String eq = (search != null ? search.enchantQuery() : null);
        inv.setItem(15, action(Material.ENCHANTED_BOOK, Text.mm("<gray>Enchant:</gray> <white>" + (eq==null||eq.isBlank()?"(any)":(eq.length()>18?eq.substring(0,17)+"…":eq)) + "</white>"), "search:enchant"));
        // Seller
        String sq = (search != null ? search.seller() : null);
        inv.setItem(16, action(Material.PLAYER_HEAD, Text.mm("<gray>Seller:</gray> <white>" + (sq==null||sq.isBlank()?"(any)":(sq.length()>18?sq.substring(0,17)+"…":sq)) + "</white>"), "search:seller"));

        // Back (bottom-left) and Clear (bottom-right)
        inv.setItem(18, action(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "nav:back"));
        inv.setItem(26, action(Material.BARRIER, Text.mm("<yellow>Clear Search</yellow>"), "search:clear"));

        player.openInventory(inv);
    }

    private ItemStack action(Material mat, net.kyori.adventure.text.Component name, String tag) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, tag);
        is.setItemMeta(im);
        return is;
    }
}
