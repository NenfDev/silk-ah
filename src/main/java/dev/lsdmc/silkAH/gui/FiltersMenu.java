package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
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
 * Filters submenu to keep controls separated from filters.
 */
public class FiltersMenu {
    private final SilkAH plugin;

    public FiltersMenu(SilkAH plugin) {
        this.plugin = plugin;
    }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage;
        private final String categoryKey;
        private final boolean myOnly;

        public MenuHolder(SilkAH plugin, int prevPage, String categoryKey, boolean myOnly) {
            this.plugin = plugin;
            this.prevPage = prevPage;
            this.categoryKey = categoryKey;
            this.myOnly = myOnly;
        }

        public int getPrevPage() { return prevPage; }
        public String getCategoryKey() { return categoryKey; }
        public boolean isMyOnly() { return myOnly; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;

            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String tag = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "filters"), PersistentDataType.STRING);
            if (tag == null || tag.isEmpty()) return;

            String[] parts = tag.split(":", 2);
            String k = parts.length > 0 ? parts[0] : "";
            String v = parts.length > 1 ? parts[1] : "";

            if ("cat".equalsIgnoreCase(k)) {
                String newKey = v;
                if (newKey != null && newKey.equalsIgnoreCase(categoryKey)) newKey = null; // toggle off
                new SlimViewMenu(plugin).open(p, 0, newKey, myOnly, null);
            } else if ("toggle".equalsIgnoreCase(k) && "myOnly".equalsIgnoreCase(v)) {
                new SlimViewMenu(plugin).open(p, 0, categoryKey, !myOnly, null);
            } else if ("nav".equalsIgnoreCase(k) && "back".equalsIgnoreCase(v)) {
                new SlimViewMenu(plugin).open(p, prevPage, categoryKey, myOnly, null);
            } else if ("nav".equalsIgnoreCase(k) && "clear".equalsIgnoreCase(v)) {
                new SlimViewMenu(plugin).open(p, 0, null, false, null);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player player, int prevPage, String categoryKey, boolean myOnly) {
        int size = 27;
        String title = plugin.getMessages().guiTitle("title-filters");
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, categoryKey, myOnly), size, title);

        boolean toolsSel = "tools".equalsIgnoreCase(categoryKey);
        boolean armorSel = "armor".equalsIgnoreCase(categoryKey);
        boolean blocksSel = "blocks".equalsIgnoreCase(categoryKey);
        boolean miscSel = "misc".equalsIgnoreCase(categoryKey);

        inv.setItem(10, named(Material.IRON_PICKAXE, Text.mm((toolsSel?"<gold>":"<gray>") + "Tools" + (toolsSel?"</gold>":"</gray>")), "cat", "tools"));
        inv.setItem(11, named(Material.DIAMOND_CHESTPLATE, Text.mm((armorSel?"<gold>":"<gray>") + "Armor" + (armorSel?"</gold>":"</gray>")), "cat", "armor"));
        inv.setItem(12, named(Material.GOLD_BLOCK, Text.mm((blocksSel?"<gold>":"<gray>") + "Blocks" + (blocksSel?"</gold>":"</gray>")), "cat", "blocks"));
        inv.setItem(13, named(Material.CHEST, Text.mm((miscSel?"<gold>":"<gray>") + "Misc" + (miscSel?"</gold>":"</gray>")), "cat", "misc"));

        inv.setItem(16, named(Material.PLAYER_HEAD, Text.mm(myOnly?"<gold>My Listings</gold>":"<gray>My Listings</gray>"), "toggle", "myOnly"));

        // Back and Clear
        inv.setItem(18, named(Material.ARROW, Text.mm("<white>Back</white>"), "nav", "back"));
        inv.setItem(26, named(Material.BARRIER, Text.mm("<yellow>Clear Filters</yellow>"), "nav", "clear"));

        player.openInventory(inv);
    }

    private ItemStack named(Material mat, net.kyori.adventure.text.Component name, String k, String v) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "filters"), PersistentDataType.STRING, k + ":" + v);
        is.setItemMeta(im);
        return is;
    }
}
