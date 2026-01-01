package dev.lsdmc.silkAH.listener;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.gui.ConfirmBuyMenu;
import dev.lsdmc.silkAH.gui.SlimViewMenu;
import dev.lsdmc.silkAH.model.Listing;
import dev.lsdmc.silkAH.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class InventoryClickListener implements Listener {
    private final SilkAH plugin;

    public InventoryClickListener(SilkAH plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof dev.lsdmc.silkAH.gui.ClickableMenu menu) {
            event.setCancelled(true);
            menu.onClick(event);
        }
    }
}
