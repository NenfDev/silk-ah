package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.SearchState;
import dev.lsdmc.silkAH.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Seller picker: shows online players and all sellers with active listings as player heads.
 */
public class SellerPickerMenu {
    private final SilkAH plugin;

    public SellerPickerMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search;
        private final int page;
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search, int page) {
            this.plugin = plugin;
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.search = search; this.page = page;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }
        public int getPage() { return page; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            var clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String action = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if (action == null) return;
            if (action.equals("sp:back")) {
                new dev.lsdmc.silkAH.gui.SearchMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
            } else if (action.equals("sp:prev")) {
                new dev.lsdmc.silkAH.gui.SellerPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, Math.max(0, page - 1));
            } else if (action.equals("sp:next")) {
                new dev.lsdmc.silkAH.gui.SellerPickerMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, page + 1);
            } else if (action.equals("sp:manual")) {
                new dev.lsdmc.silkAH.gui.AnvilSearchPrompt(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, "seller");
            } else if (action.startsWith("sp:pick:")) {
                String uuidStr = action.substring(8);
                java.util.UUID uid = null;
                try { uid = java.util.UUID.fromString(uuidStr); } catch (IllegalArgumentException ignored) {}
                String sellerText = uuidStr;
                if (uid != null) {
                    String name = org.bukkit.Bukkit.getOfflinePlayer(uid).getName();
                    if (name != null && !name.isBlank()) sellerText = name;
                }
                SearchState next = new SearchState(search==null?null:search.query(), search==null?null:search.minPrice(), search==null?null:search.maxPrice(), search==null?null:search.sort(), search==null?null:search.material(), search==null?null:search.loreQuery(), search==null?null:search.enchantQuery(), sellerText);
                new dev.lsdmc.silkAH.gui.SlimViewMenu(plugin).open(p, 0, prevCategory, prevMyOnly, next);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search) {
        open(p, prevPage, prevCategory, myOnly, search, 0);
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search, int page) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, myOnly, search, page), 54, plugin.getMessages().guiTitle("title-seller-picker"));
        NamespacedKey actionKey = new NamespacedKey(plugin, "action");

        // Collect sellers: online first, then others with active listings
        Set<UUID> online = Bukkit.getOnlinePlayers().stream().map(Player::getUniqueId).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<UUID> listingSellers = plugin.getListingManager().getActiveListings().stream()
                .map(l -> l.getSeller())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        // Build ordered list: online first by name, then other sellers by name
        List<UUID> ids = new ArrayList<>();
        ids.addAll(online);
        for (UUID u : listingSellers) if (!online.contains(u)) ids.add(u);

        Comparator<UUID> byName = Comparator.comparing((UUID id) -> {
            OfflinePlayer op = Bukkit.getOfflinePlayer(id);
            String n = op.getName();
            return n == null ? "~" + id.toString() : n.toLowerCase(Locale.ROOT);
        });
        // sort online segment and offline segment separately
        List<UUID> onlineList = ids.stream().filter(online::contains).sorted(byName).collect(Collectors.toList());
        List<UUID> offList = ids.stream().filter(id -> !online.contains(id)).sorted(byName).collect(Collectors.toList());
        ids.clear(); ids.addAll(onlineList); ids.addAll(offList);

        // Pagination
        int perPage = 36; // rows 2-5
        int start = Math.max(0, page) * perPage;
        int end = Math.min(ids.size(), start + perPage);
        List<UUID> pageIds = ids.subList(start, end);

        // Fill heads
        int slot = 9;
        for (UUID id : pageIds) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            ItemMeta meta = head.getItemMeta();
            if (meta instanceof SkullMeta skull) {
                OfflinePlayer op = Bukkit.getOfflinePlayer(id);
                skull.setOwningPlayer(op);
                String name = op.getName();
                if (name == null || name.isBlank()) name = shortUuid(id);
                skull.displayName(Text.mm("<white>" + name + "</white>"));
                List<Component> lore = new ArrayList<>();
                if (online.contains(id)) lore.add(Text.mm("<green>Online</green>")); else lore.add(Text.mm("<gray>Offline</gray>"));
                lore.add(Text.mm("<gray>Click to filter</gray>"));
                skull.lore(lore);
                skull.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "sp:pick:" + id);
                head.setItemMeta(skull);
            }
            inv.setItem(slot++, head);
        }

        // Controls
        inv.setItem(45, button(Material.ARROW, plugin.getMessages().guiLabel("label-back"), "sp:back"));
        inv.setItem(48, button(Material.ARROW, plugin.getMessages().guiLabel("label-prev"), "sp:prev"));
        inv.setItem(49, button(Material.PAPER, Text.mm("<white>Manual Entry</white>"), "sp:manual"));
        inv.setItem(50, button(Material.PAPER, plugin.getMessages().guiLabel("label-page", java.util.Map.of("current", String.valueOf(page + 1), "total", "?")), "sp:noop"));
        inv.setItem(53, button(Material.ARROW, plugin.getMessages().guiLabel("label-next"), "sp:next"));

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

    private String shortUuid(UUID id) {
        String s = id.toString();
        int dash = s.indexOf('-');
        return dash > 0 ? s.substring(0, dash) : s;
    }
}
