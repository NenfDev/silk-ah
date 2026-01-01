package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.SearchState;
import dev.lsdmc.silkAH.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Simple anvil-based text input prompt for search query.
 */
public class AnvilSearchPrompt {
    private final SilkAH plugin;

    public AnvilSearchPrompt(SilkAH plugin) {
        this.plugin = plugin;
    }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage;
        private final String prevCategory;
        private final boolean prevMyOnly;
        private final SearchState previousSearch;
        private final String field; // which search field to update: query|lore|enchant|seller

        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState previousSearch, String field) {
            this.plugin = plugin;
            this.prevPage = prevPage;
            this.prevCategory = prevCategory;
            this.prevMyOnly = prevMyOnly;
            this.previousSearch = previousSearch;
            this.field = field;
        }

        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getPreviousSearch() { return previousSearch; }
        public String getField() { return field; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            if (event.getRawSlot() != 2) return;

            org.bukkit.inventory.ItemStack result = event.getCurrentItem();
            if (result == null) result = event.getInventory().getItem(2);
            String text = null;
            if (result != null && result.hasItemMeta() && result.getItemMeta().hasDisplayName()) {
                try {
                    text = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(result.getItemMeta().displayName());
                } catch (Throwable ignored) {}
            }
            if (text == null) text = "";

            String q = previousSearch == null ? null : previousSearch.query();
            String lq = previousSearch == null ? null : previousSearch.loreQuery();
            String eq = previousSearch == null ? null : previousSearch.enchantQuery();
            String seller = previousSearch == null ? null : previousSearch.seller();

            if (field == null || field.equalsIgnoreCase("query")) q = text;
            else if (field.equalsIgnoreCase("lore")) lq = text;
            else if (field.equalsIgnoreCase("enchant")) eq = text;
            else if (field.equalsIgnoreCase("seller")) seller = text;

            SearchState next = new SearchState(q, previousSearch == null ? null : previousSearch.minPrice(), previousSearch == null ? null : previousSearch.maxPrice(), previousSearch == null ? null : previousSearch.sort(), previousSearch == null ? null : previousSearch.material(), lq, eq, seller);
            p.closeInventory();
            new SlimViewMenu(plugin).open(p, 0, prevCategory, prevMyOnly, next);
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player player, int prevPage, String prevCategory, boolean prevMyOnly, SearchState prior) {
        open(player, prevPage, prevCategory, prevMyOnly, prior, "query");
    }

    public void open(Player player, int prevPage, String prevCategory, boolean prevMyOnly, SearchState prior, String field) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, prevMyOnly, prior, field), InventoryType.ANVIL, plugin.getMessages().guiTitle("title-search"));

        // seed left item with current value or hint
        ItemStack nameTag = new ItemStack(Material.NAME_TAG);
        ItemMeta im = nameTag.getItemMeta();
        String init;
        if (prior != null) {
            init = switch (field == null ? "query" : field) {
                case "lore" -> prior.loreQuery();
                case "enchant" -> prior.enchantQuery();
                case "seller" -> prior.seller();
                default -> prior.query();
            };
        } else init = null;
        if (init == null || init.isBlank()) init = "Type here";
        im.displayName(Text.mm("<white>" + init + "</white>"));
        // mark result action
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, "anvil:search");
        nameTag.setItemMeta(im);

        // Do not cast to AnvilInventory; when using a custom holder Paper may return CraftInventoryCustom.
        // Slot 0 is the left input for anvil inventories.
        inv.setItem(0, nameTag);
        player.openInventory(inv);
    }
}
