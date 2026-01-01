package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.Listing;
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
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class SlimViewMenu {
    private final SilkAH plugin;

    public SlimViewMenu(SilkAH plugin) {
        this.plugin = plugin;
    }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int page;
        private final String categoryKey;
        private final boolean myOnly;
        private final SearchState search;

        public MenuHolder(SilkAH plugin, int page, String categoryKey, boolean myOnly, SearchState search) {
            this.plugin = plugin;
            this.page = page;
            this.categoryKey = categoryKey;
            this.myOnly = myOnly;
            this.search = search;
        }

        public int getPage() { return page; }
        public String getCategoryKey() { return categoryKey; }
        public boolean isMyOnly() { return myOnly; }
        public SearchState getSearch() { return search; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            if (event.getClickedInventory() == null || event.getClickedInventory().getType() != org.bukkit.event.inventory.InventoryType.CHEST) return;

            int slot = event.getRawSlot();
            if (slot < 9) {
                handleTopRow(p, slot, event.getCurrentItem());
                return;
            }

            if (slot == 27 || slot == 35) {
                handlePagination(p, slot);
                return;
            }

            if (slot == 29 || slot == 33) {
                handleQuickActions(p, event.getCurrentItem());
                return;
            }

            handleListingClick(p, event.getCurrentItem(), event.getClick());
        }

        private void handleTopRow(Player p, int slot, ItemStack item) {
            if (slot < 4 && item != null && item.hasItemMeta()) {
                String action = item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
                if (action != null && action.startsWith("category:")) {
                    String key = action.substring(9);
                    String next = (categoryKey != null && categoryKey.equalsIgnoreCase(key)) ? null : key;
                    new SlimViewMenu(plugin).open(p, 0, next, myOnly, search);
                }
            } else if (slot == 5) {
                new SearchMenu(plugin).open(p, page, categoryKey, myOnly, search);
            } else if (slot == 8) {
                new WatchlistMenu(plugin).open(p, page, categoryKey, myOnly, search);
            }
        }

        private void handlePagination(Player p, int slot) {
            List<Listing> list = new ArrayList<>(plugin.getListingManager().getActiveListings());
            if (categoryKey != null && !categoryKey.isEmpty()) {
                var cat = plugin.getCategoryManager().getByKey(categoryKey);
                if (cat != null) list.removeIf(l -> !cat.contains(l.getItem().getType()));
            }
            if (myOnly) list.removeIf(l -> !l.getSeller().equals(p.getUniqueId()));

            if (search != null) {
                if (search.query() != null && !search.query().isBlank()) {
                    String q = search.query().toLowerCase(java.util.Locale.ROOT);
                    list.removeIf(l -> !l.getItem().getType().name().toLowerCase().contains(q) &&
                            (l.getItem().getItemMeta() == null || !l.getItem().getItemMeta().getDisplayName().toLowerCase().contains(q)));
                }
                if (search.minPrice() != null) list.removeIf(l -> l.getPrice() < search.minPrice());
                if (search.maxPrice() != null) list.removeIf(l -> l.getPrice() > search.maxPrice());
            }

            int total = list.size();
            int maxPage = Math.max(0, (int) Math.ceil(total / 18.0) - 1);
            if (slot == 27 && page > 0) new SlimViewMenu(plugin).open(p, page - 1, categoryKey, myOnly, search);
            else if (slot == 35 && page < maxPage) new SlimViewMenu(plugin).open(p, page + 1, categoryKey, myOnly, search);
        }

        private void handleQuickActions(Player p, ItemStack item) {
            if (item == null || !item.hasItemMeta()) return;
            String action = item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if ("open:list".equalsIgnoreCase(action)) {
                p.closeInventory();
                p.sendMessage(plugin.getMessages().msg("list.gui-disabled"));
            } else if ("open:returns".equalsIgnoreCase(action)) {
                new ReturnsMenu(plugin).open(p, page, categoryKey, myOnly, search);
            }
        }

        private void handleListingClick(Player p, ItemStack item, org.bukkit.event.inventory.ClickType click) {
            if (item == null || !item.hasItemMeta()) return;
            String idStr = item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "listing-id"), PersistentDataType.STRING);
            if (idStr == null) return;

            UUID id = UUID.fromString(idStr);
            var opt = plugin.getListingManager().getById(id);
            if (opt.isEmpty()) {
                p.sendMessage(plugin.getMessages().msg("listing-unavailable"));
                new SlimViewMenu(plugin).open(p, page, categoryKey, myOnly, search);
                return;
            }

            Listing l = opt.get();
            if (click.isLeftClick()) {
                if (click.isShiftClick()) {
                    plugin.getListingManager().buyListing(p, id);
                    new SlimViewMenu(plugin).open(p, page, categoryKey, myOnly, search);
                } else new ConfirmBuyMenu(plugin).open(p, l, page, categoryKey, myOnly, search);
            } else if (click.isRightClick()) {
                if (click.isShiftClick() && p.hasPermission("silkah.admin")) {
                    plugin.getListingManager().cancelListingAdmin(p, id);
                    new SlimViewMenu(plugin).open(p, page, categoryKey, myOnly, search);
                } else new InspectMenu(plugin).open(p, l, page, categoryKey, myOnly, search);
            } else if (click == org.bukkit.event.inventory.ClickType.DROP) {
                boolean added = plugin.getWatchlistManager().toggle(p, l.getItem().getType());
                p.sendMessage(plugin.getMessages().msg(added ? "watch.added-simple" : "watch.removed-simple", java.util.Map.of("material", l.getItem().getType().name())));
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player player) {
        open(player, 0, null, false, null);
    }

    public void open(Player player, int page) {
        open(player, page, null, false, null);
    }

    public void open(Player player, int page, String categoryKey, boolean myOnly) {
        open(player, page, categoryKey, myOnly, null);
    }

    public void open(Player player, int page, String categoryKey, boolean myOnly, SearchState search) {
        int size = 36; // 9x4
        String title = plugin.getMessages().guiTitle("title-auction-house");
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, page, categoryKey, myOnly, search), size, title);

        // Top row: filters (0-3), brand (4), other controls (5-8)
        // Fill first four slots with up to four category filters
        int catSlot = 0;
        NamespacedKey actionKey = new NamespacedKey(plugin, "action");
        for (dev.lsdmc.silkAH.manager.CategoryManager.Category c : plugin.getCategoryManager().getAll()) {
            if (catSlot >= 4) break;
            boolean selected = categoryKey != null && categoryKey.equalsIgnoreCase(c.getKey());
            ItemStack is = new ItemStack(c.getIcon());
            ItemMeta im = is.getItemMeta();
            im.displayName(Text.mm((selected ? "<gold>" : "<white>") + c.getName() + (selected ? "</gold>" : "</white>")));
            List<Component> lore = new ArrayList<>();
            lore.add(Text.mm(selected ? "<gray>Selected</gray>" : "<gray>Click to filter</gray>"));
            im.lore(lore);
            // tag action for click handling
            im.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "category:" + c.getKey());
            is.setItemMeta(im);
            inv.setItem(catSlot++, is);
        }
        // Fill remaining of 0-3 with subtle spacers if fewer than 4 categories
        while (catSlot < 4) {
            inv.setItem(catSlot++, named(Material.GRAY_STAINED_GLASS_PANE, Text.mm(" ")));
        }
        // Brand header (subtle, seen once)
        inv.setItem(4, named(Material.STRING, plugin.getMessages().accent(plugin.getMessages().brandName())));
        // Show current search query if present
        Component sLabel;
        if (search != null && search.query() != null && !search.query().isBlank()) {
            String q = search.query();
            if (q.length() > 18) q = q.substring(0, 17) + "…";
            sLabel = plugin.getMessages().guiLabel("label-search-query", java.util.Map.of("query", q));
        } else {
            sLabel = plugin.getMessages().guiLabel("label-search");
        }
        inv.setItem(5, named(Material.NAME_TAG, sLabel));
        inv.setItem(6, named(Material.GRAY_STAINED_GLASS_PANE, Text.mm(" ")));
        // Keep slot 7 neutral to avoid mixing more filters here per request
        inv.setItem(7, named(Material.GRAY_STAINED_GLASS_PANE, Text.mm(" ")));
        inv.setItem(8, named(Material.BELL, plugin.getMessages().guiLabel("label-watchlist")));

        // Listings list and pagination
        List<Listing> listings = new ArrayList<>(plugin.getListingManager().getActiveListings());
        // Apply category filter
        if (categoryKey != null && !categoryKey.isEmpty()) {
            var cat = plugin.getCategoryManager().getByKey(categoryKey);
            if (cat != null) {
                listings.removeIf(l -> !cat.contains(l.getItem().getType()));
            }
        }
        // Apply my listings filter
        if (myOnly) {
            UUID me = player.getUniqueId();
            listings.removeIf(l -> !l.getSeller().equals(me));
        }
        // Apply search filters
        if (search != null) {
            // Text filter
            if (search.query() != null && !search.query().isBlank()) {
                String q = search.query().toLowerCase(java.util.Locale.ROOT);
                listings.removeIf(l -> {
                    var meta = l.getItem().getItemMeta();
                    String display = "";
                    if (meta != null && meta.hasDisplayName()) {
                        try {
                            display = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(meta.displayName());
                        } catch (Throwable ignored) {}
                    }
                    String pretty = Text.pretty(l.getItem().getType());
                    boolean textMatch = display.toLowerCase(java.util.Locale.ROOT).contains(q) || pretty.toLowerCase(java.util.Locale.ROOT).contains(q);
                    return !textMatch;
                });
            }
            // Exact material filter
            if (search.material() != null) {
                org.bukkit.Material m = search.material();
                listings.removeIf(l -> l.getItem() == null || l.getItem().getType() != m);
            }
            // Price bounds
            if (search.minPrice() != null) listings.removeIf(l -> l.getPrice() < search.minPrice());
            if (search.maxPrice() != null) listings.removeIf(l -> l.getPrice() > search.maxPrice());
            // Lore substring
            if (search.loreQuery() != null && !search.loreQuery().isBlank()) {
                String ql = search.loreQuery().toLowerCase(java.util.Locale.ROOT);
                listings.removeIf(l -> {
                    var meta = l.getItem().getItemMeta();
                    if (meta == null || meta.lore() == null || meta.lore().isEmpty()) return true;
                    for (net.kyori.adventure.text.Component line : meta.lore()) {
                        try {
                            String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(line);
                            if (plain != null && plain.toLowerCase(java.util.Locale.ROOT).contains(ql)) return false;
                        } catch (Throwable ignored) {}
                    }
                    return true;
                });
            }
            // Enchantment substring (by key)
            if (search.enchantQuery() != null && !search.enchantQuery().isBlank()) {
                String qe = search.enchantQuery().toLowerCase(java.util.Locale.ROOT).replace(" ", "_");
                listings.removeIf(l -> {
                    var meta = l.getItem().getItemMeta();
                    if (meta == null) return true;
                    var enchants = meta.getEnchants();
                    if (enchants == null || enchants.isEmpty()) return true;
                    for (var e : enchants.keySet()) {
                        String key = e.getKey().getKey().toLowerCase(java.util.Locale.ROOT);
                        String ns = e.getKey().getNamespace().toLowerCase(java.util.Locale.ROOT);
                        if (key.contains(qe) || (ns + ":" + key).contains(qe)) return false;
                    }
                    return true;
                });
            }
            // Seller match (player name or UUID prefix)
            if (search.seller() != null && !search.seller().isBlank()) {
                String s = search.seller().toLowerCase(java.util.Locale.ROOT);
                listings.removeIf(l -> {
                    String name = org.bukkit.Bukkit.getOfflinePlayer(l.getSeller()).getName();
                    String idStr = l.getSeller().toString();
                    return !((name != null && name.toLowerCase(java.util.Locale.ROOT).contains(s)) || idStr.toLowerCase(java.util.Locale.ROOT).startsWith(s));
                });
            }
            // Sort by chosen sort
            if (search.sort() != null) {
                switch (search.sort()) {
                    case PRICE_ASC -> listings.sort(Comparator.comparingDouble(Listing::getPrice));
                    case PRICE_DESC -> listings.sort(Comparator.comparingDouble(Listing::getPrice).reversed());
                    case ENDING_SOON -> listings.sort(Comparator.comparingLong(Listing::getExpiresAt));
                    case NEWEST -> listings.sort(Comparator.comparingLong(Listing::getExpiresAt).reversed());
                }
            } else {
                // Default sort
                listings.sort(Comparator.comparingLong(Listing::getExpiresAt).reversed());
            }
        } else {
            // Default sort by expiry descending (newest first)
            listings.sort(Comparator.comparingLong(Listing::getExpiresAt).reversed());
        }

        final int perPage = 18; // 9x2
        int total = listings.size();
        int maxPage = Math.max(0, (int) Math.ceil(total / (double) perPage) - 1);
        int start = Math.max(0, page) * perPage;
        int end = Math.min(total, start + perPage);

        // Bottom row controls
        inv.setItem(27, named(Material.ARROW, plugin.getMessages().guiLabel("label-prev")));
        for (int s = 28; s <= 34; s++) {
            inv.setItem(s, named(Material.GRAY_STAINED_GLASS_PANE, Text.mm(" ")));
        }
        // Quick actions
        // List Item button (slot 29)
        ItemStack listBtn = named(Material.NAME_TAG, plugin.getMessages().guiLabel("title-list"));
        ItemMeta listMeta = listBtn.getItemMeta();
        listMeta.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), org.bukkit.persistence.PersistentDataType.STRING, "open:list");
        listBtn.setItemMeta(listMeta);
        inv.setItem(29, listBtn);
        // Returns (slot 33)
        ItemStack retBtn = named(Material.CHEST, plugin.getMessages().guiLabel("title-returns"));
        ItemMeta retMeta = retBtn.getItemMeta();
        retMeta.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), org.bukkit.persistence.PersistentDataType.STRING, "open:returns");
        retBtn.setItemMeta(retMeta);
        inv.setItem(33, retBtn);

        inv.setItem(31, named(Material.PAPER, plugin.getMessages().guiLabel("label-page", java.util.Map.of(
                "current", String.valueOf(page + 1),
                "total", String.valueOf(maxPage + 1)
        ))));
        inv.setItem(35, named(Material.ARROW, plugin.getMessages().guiLabel("label-next")));

        int idx = 9;
        NamespacedKey keyId = new NamespacedKey(plugin, "listing-id");
        boolean eco = plugin.getEconomyManager().isAvailable();
        double balance = eco ? plugin.getEconomyManager().getBalance(player) : 0.0;
        for (int i = start; i < end; i++) {
            Listing l = listings.get(i);
            ItemStack item = l.getItem().clone();
            ItemMeta meta = item.getItemMeta();
            // Name
            if (!meta.hasDisplayName()) {
                meta.displayName(Text.mm("<gold>" + Text.pretty(item.getType()) + "</gold>"));
            }
            // Lore using centralized templates
            String sellerName = Bukkit.getOfflinePlayer(l.getSeller()).getName();
            String displaySeller = sellerName == null ? shortUuid(l.getSeller()) : sellerName;
            meta.lore(plugin.getMessages().guiLore("item-listing-lore", java.util.Map.of(
                    "price", Text.money(l.getPrice()),
                    "balance", Text.money(balance),
                    "seller", displaySeller,
                    "time", formatTimeLeft(l.getExpiresAt())
            )));
            // Tag the listing id for clicks
            meta.getPersistentDataContainer().set(keyId, PersistentDataType.STRING, l.getId().toString());
            item.setItemMeta(meta);
            inv.setItem(idx++, item);
        }

        player.openInventory(inv);
    }

    private ItemStack named(Material mat, Component name) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        is.setItemMeta(im);
        return is;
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

    // Removed legacy color method; using MiniMessage via Text.mm

    private String shortUuid(java.util.UUID id) {
        String s = id.toString();
        int dash = s.indexOf('-');
        return dash > 0 ? s.substring(0, dash) : s;
    }
}
