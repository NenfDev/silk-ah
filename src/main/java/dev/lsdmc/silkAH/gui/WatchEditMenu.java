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

public class WatchEditMenu {
    private final SilkAH plugin;
    public WatchEditMenu(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final int prevPage; private final String prevCategory; private final boolean prevMyOnly; private final SearchState search;
        private final Material material; private final Double min; private final Double max;
        private final String nameQuery; private final String loreQuery; private final String enchantQuery; private final String seller;
        public MenuHolder(SilkAH plugin, int prevPage, String prevCategory, boolean prevMyOnly, SearchState search, Material material, Double min, Double max,
                          String nameQuery, String loreQuery, String enchantQuery, String seller) {
            this.plugin = plugin;
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.search = search; this.material = material; this.min = min; this.max = max;
            this.nameQuery = nameQuery; this.loreQuery = loreQuery; this.enchantQuery = enchantQuery; this.seller = seller;
        }
        public int getPrevPage() { return prevPage; }
        public String getPrevCategory() { return prevCategory; }
        public boolean isPrevMyOnly() { return prevMyOnly; }
        public SearchState getSearch() { return search; }
        public Material getMaterial() { return material; }
        public Double getMin() { return min; }
        public Double getMax() { return max; }
        public String getNameQuery() { return nameQuery; }
        public String getLoreQuery() { return loreQuery; }
        public String getEnchantQuery() { return enchantQuery; }
        public String getSeller() { return seller; }

        @Override
        public void onClick(org.bukkit.event.inventory.InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player p)) return;
            var clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;
            String action = clicked.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "action"), PersistentDataType.STRING);
            if (action == null) return;
            String[] parts = action.split(":");
            if ("watchedit".equalsIgnoreCase(parts[0])) {
                String field = parts.length > 1 ? parts[1] : "";
                String val = parts.length > 2 ? parts[2] : "";
                Double nMin = min, nMax = max;
                String nName = nameQuery, nLore = loreQuery, nEnch = enchantQuery, nSeller = seller;

                if ("min".equalsIgnoreCase(field)) {
                    if ("null".equalsIgnoreCase(val)) nMin = null;
                    else if ("anvil".equalsIgnoreCase(val)) {
                        new dev.lsdmc.silkAH.gui.AnvilNumberPrompt(plugin).open(p, "watchedit:min", this, min == null ? "" : String.valueOf(min));
                        return;
                    } else try { nMin = Double.parseDouble(val); } catch (NumberFormatException ignored) {}
                } else if ("max".equalsIgnoreCase(field)) {
                    if ("null".equalsIgnoreCase(val)) nMax = null;
                    else if ("anvil".equalsIgnoreCase(val)) {
                        new dev.lsdmc.silkAH.gui.AnvilNumberPrompt(plugin).open(p, "watchedit:max", this, max == null ? "" : String.valueOf(max));
                        return;
                    } else try { nMax = Double.parseDouble(val); } catch (NumberFormatException ignored) {}
                } else if ("name".equalsIgnoreCase(field)) {
                    new dev.lsdmc.silkAH.gui.AnvilTextPrompt(plugin).open(p, "watchedit:name", this, nameQuery == null ? "" : nameQuery);
                    return;
                } else if ("lore".equalsIgnoreCase(field)) {
                    new dev.lsdmc.silkAH.gui.AnvilTextPrompt(plugin).open(p, "watchedit:lore", this, loreQuery == null ? "" : loreQuery);
                    return;
                } else if ("enchant".equalsIgnoreCase(field)) {
                    new dev.lsdmc.silkAH.gui.AnvilTextPrompt(plugin).open(p, "watchedit:enchant", this, enchantQuery == null ? "" : enchantQuery);
                    return;
                } else if ("seller".equalsIgnoreCase(field)) {
                    new dev.lsdmc.silkAH.gui.AnvilTextPrompt(plugin).open(p, "watchedit:seller", this, seller == null ? "" : seller);
                    return;
                } else if ("back".equalsIgnoreCase(field)) {
                    new WatchlistMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
                    return;
                } else if ("save".equalsIgnoreCase(field)) {
                    plugin.getWatchlistManager().updateWatch(p, new dev.lsdmc.silkAH.model.WatchEntry(material, min, max, nameQuery, loreQuery, enchantQuery, seller));
                    p.sendMessage(plugin.getMessages().msg("watch.added", java.util.Map.of("material", material.name(), "min", min == null ? "-" : Text.money(min), "max", max == null ? "-" : Text.money(max))));
                    new WatchlistMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search);
                    return;
                }
                new WatchEditMenu(plugin).open(p, prevPage, prevCategory, prevMyOnly, search, material, nMin, nMax, nName, nLore, nEnch, nSeller);
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search, Material mat, Double min, Double max) {
        open(p, prevPage, prevCategory, myOnly, search, mat, min, max, null, null, null, null);
    }

    public void open(Player p, int prevPage, String prevCategory, boolean myOnly, SearchState search, Material mat, Double min, Double max,
                     String nameQuery, String loreQuery, String enchantQuery, String seller) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, prevPage, prevCategory, myOnly, search, mat, min, max, nameQuery, loreQuery, enchantQuery, seller), 54, plugin.getMessages().guiTitle("title-watch-edit"));
        NamespacedKey actionKey = new NamespacedKey(plugin, "action");

        // header with material
        ItemStack icon = new ItemStack(mat);
        ItemMeta iconMeta = icon.getItemMeta();
        iconMeta.displayName(Text.mm("<white>" + Text.pretty(mat) + "</white>"));
        List<Component> lore = new ArrayList<>();
        lore.add(Text.mm("<gray>Min:</gray> <white>" + (min==null?"—":Text.money(min)) + "</white>"));
        lore.add(Text.mm("<gray>Max:</gray> <white>" + (max==null?"—":Text.money(max)) + "</white>"));
        if (nameQuery != null && !nameQuery.isBlank()) lore.add(Text.mm("<gray>Name contains:</gray> <white>" + truncate(nameQuery, 24) + "</white>"));
        if (loreQuery != null && !loreQuery.isBlank()) lore.add(Text.mm("<gray>Lore contains:</gray> <white>" + truncate(loreQuery, 24) + "</white>"));
        if (enchantQuery != null && !enchantQuery.isBlank()) lore.add(Text.mm("<gray>Enchant:</gray> <white>" + truncate(enchantQuery, 24) + "</white>"));
        if (seller != null && !seller.isBlank()) lore.add(Text.mm("<gray>Seller:</gray> <white>" + truncate(seller, 24) + "</white>"));
        iconMeta.lore(lore);
        icon.setItemMeta(iconMeta);
        inv.setItem(4, icon);

        // Text criteria buttons (top row)
        inv.setItem(10, btn(org.bukkit.Material.NAME_TAG, Text.mm("<white>Set Name…</white>"), "watchedit:name:anvil"));
        inv.setItem(12, btn(org.bukkit.Material.BOOK, Text.mm("<white>Set Lore…</white>"), "watchedit:lore:anvil"));
        inv.setItem(14, btn(org.bukkit.Material.ENCHANTED_BOOK, Text.mm("<white>Set Enchant…</white>"), "watchedit:enchant:anvil"));
        inv.setItem(16, btn(org.bukkit.Material.PLAYER_HEAD, Text.mm("<white>Set Seller…</white>"), "watchedit:seller:anvil"));

        // Min presets and input
        inv.setItem(19, btn(org.bukkit.Material.GRAY_DYE, labelPreset("None", min==null), "watchedit:min:null"));
        inv.setItem(20, btn(org.bukkit.Material.IRON_NUGGET, labelPreset("100", equalsVal(min,100)), "watchedit:min:100"));
        inv.setItem(21, btn(org.bukkit.Material.GOLD_NUGGET, labelPreset("500", equalsVal(min,500)), "watchedit:min:500"));
        inv.setItem(22, btn(org.bukkit.Material.EMERALD, labelPreset("1k", equalsVal(min,1000)), "watchedit:min:1000"));
        inv.setItem(23, btn(org.bukkit.Material.DIAMOND, labelPreset("5k", equalsVal(min,5000)), "watchedit:min:5000"));
        inv.setItem(24, btn(org.bukkit.Material.NETHERITE_INGOT, Text.mm("<white>Set Min…</white>"), "watchedit:min:anvil"));

        // Max presets and input
        inv.setItem(28, btn(org.bukkit.Material.GRAY_DYE, labelPreset("None", max==null), "watchedit:max:null"));
        inv.setItem(29, btn(org.bukkit.Material.IRON_NUGGET, labelPreset("100", equalsVal(max,100)), "watchedit:max:100"));
        inv.setItem(30, btn(org.bukkit.Material.GOLD_NUGGET, labelPreset("500", equalsVal(max,500)), "watchedit:max:500"));
        inv.setItem(31, btn(org.bukkit.Material.EMERALD, labelPreset("1k", equalsVal(max,1000)), "watchedit:max:1000"));
        inv.setItem(32, btn(org.bukkit.Material.DIAMOND, labelPreset("5k", equalsVal(max,5000)), "watchedit:max:5000"));
        inv.setItem(33, btn(org.bukkit.Material.NETHERITE_INGOT, Text.mm("<white>Set Max…</white>"), "watchedit:max:anvil"));

        // Save / Back
        inv.setItem(45, btn(org.bukkit.Material.ARROW, plugin.getMessages().guiLabel("label-back"), "watchedit:back"));
        inv.setItem(49, btn(org.bukkit.Material.LIME_CONCRETE, Text.mm("<green>Save Watch</green>"), "watchedit:save"));

        p.openInventory(inv);
    }

    private boolean equalsVal(Double a, double b) { return a != null && Math.abs(a - b) < 0.0001; }

    private Component labelPreset(String name, boolean selected) {
        return Text.mm((selected?"<gold>":"<gray>") + name + (selected?"</gold>":"</gray>"));
    }

    private ItemStack btn(Material mat, Component name, String action) {
        ItemStack is = new ItemStack(mat);
        ItemMeta im = is.getItemMeta();
        im.displayName(name);
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, action);
        is.setItemMeta(im);
        return is;
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 1)) + "…";
    }
}
