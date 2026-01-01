package dev.lsdmc.silkAH.gui;

import dev.lsdmc.silkAH.SilkAH;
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
 * Generic anvil-based text input prompt for watch edit and other text fields.
 */
public class AnvilTextPrompt {
    private final SilkAH plugin;

    public AnvilTextPrompt(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final String context; // e.g., "watchedit:name" | "watchedit:lore" | ...
        private final Object state;   // arbitrary state object to return to
        public MenuHolder(SilkAH plugin, String context, Object state) { this.plugin = plugin; this.context = context; this.state = state; }
        public String getContext() { return context; }
        public Object getState() { return state; }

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

            if (state instanceof dev.lsdmc.silkAH.gui.WatchEditMenu.MenuHolder wemh) {
                String nameQ = wemh.getNameQuery();
                String loreQ = wemh.getLoreQuery();
                String enchQ = wemh.getEnchantQuery();
                String seller = wemh.getSeller();
                if ("watchedit:name".equalsIgnoreCase(context)) nameQ = text;
                else if ("watchedit:lore".equalsIgnoreCase(context)) loreQ = text;
                else if ("watchedit:enchant".equalsIgnoreCase(context)) enchQ = text;
                else if ("watchedit:seller".equalsIgnoreCase(context)) seller = text;
                p.closeInventory();
                new WatchEditMenu(plugin).open(p, wemh.getPrevPage(), wemh.getPrevCategory(), wemh.isPrevMyOnly(), wemh.getSearch(), wemh.getMaterial(), wemh.getMin(), wemh.getMax(), nameQ, loreQ, enchQ, seller);
            } else {
                p.closeInventory();
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, String context, Object state, String initial) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, context, state), InventoryType.ANVIL, plugin.getMessages().guiTitle("title-search"));
        ItemStack paper = new ItemStack(Material.PAPER);
        ItemMeta im = paper.getItemMeta();
        String init = (initial == null || initial.isBlank()) ? "Type here" : initial;
        im.displayName(Text.mm("<white>" + init + "</white>"));
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, "anvil:text");
        paper.setItemMeta(im);
        // Avoid casting to AnvilInventory; set left input slot directly
        inv.setItem(0, paper);
        p.openInventory(inv);
    }
}
