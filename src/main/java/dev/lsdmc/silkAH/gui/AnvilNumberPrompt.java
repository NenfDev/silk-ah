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
 * Generic anvil number input; caller should handle parsing.
 */
public class AnvilNumberPrompt {
    private final SilkAH plugin;

    public AnvilNumberPrompt(SilkAH plugin) { this.plugin = plugin; }

    public static class MenuHolder implements ClickableMenu {
        private final SilkAH plugin;
        private final String context; // e.g., "watch:min" or "watch:max" or "list:price"
        private final Object state; // optional state object (not serialized)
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
            Double num = null;
            try { num = Double.parseDouble(text.replace(",", "").replace("$", "").trim()); } catch (Exception ignored) {}

            if (state instanceof dev.lsdmc.silkAH.gui.WatchEditMenu.MenuHolder wemh) {
                Double min = wemh.getMin();
                Double max = wemh.getMax();
                if ("watchedit:min".equalsIgnoreCase(context)) min = num; else if ("watchedit:max".equalsIgnoreCase(context)) max = num;
                p.closeInventory();
                new dev.lsdmc.silkAH.gui.WatchEditMenu(plugin).open(p, wemh.getPrevPage(), wemh.getPrevCategory(), wemh.isPrevMyOnly(), wemh.getSearch(), wemh.getMaterial(), min, max, wemh.getNameQuery(), wemh.getLoreQuery(), wemh.getEnchantQuery(), wemh.getSeller());
            } else if (state instanceof dev.lsdmc.silkAH.gui.ListItemMenu.MenuHolder lmh) {
                p.closeInventory();
                new dev.lsdmc.silkAH.gui.ListItemMenu(plugin).open(p, lmh.getPrevPage(), lmh.getPrevCategory(), lmh.isPrevMyOnly(), lmh.getSearch(), num, lmh.getHours());
            } else {
                p.closeInventory();
            }
        }

        @Override public Inventory getInventory() { return null; }
    }

    public void open(Player p, String context, Object state, String initial) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(plugin, context, state), InventoryType.ANVIL, plugin.getMessages().guiTitle("title-number"));
        ItemStack paper = new ItemStack(Material.PAPER);
        ItemMeta im = paper.getItemMeta();
        String init = (initial == null || initial.isBlank()) ? "123.45" : initial;
        im.displayName(Text.mm("<white>" + init + "</white>"));
        im.getPersistentDataContainer().set(new NamespacedKey(plugin, "action"), PersistentDataType.STRING, "anvil:number");
        paper.setItemMeta(im);
        // Avoid casting to AnvilInventory; set slot 0 (left input) directly
        inv.setItem(0, paper);
        p.openInventory(inv);
    }
}
