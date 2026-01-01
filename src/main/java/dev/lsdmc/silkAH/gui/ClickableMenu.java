package dev.lsdmc.silkAH.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Interface for GUIs that handle their own click logic.
 */
public interface ClickableMenu extends InventoryHolder {
    void onClick(InventoryClickEvent event);
}