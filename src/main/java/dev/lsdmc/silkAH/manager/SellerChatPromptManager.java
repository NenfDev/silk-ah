package dev.lsdmc.silkAH.manager;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.model.SearchState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles single-use chat prompts for seller input.
 */
public class SellerChatPromptManager implements Listener {
    private final SilkAH plugin;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public SellerChatPromptManager(SilkAH plugin) {
        this.plugin = plugin;
    }

    private static final class Pending {
        final int prevPage; final String prevCategory; final boolean prevMyOnly; final SearchState prior;
        final long expiresAt;
        Pending(int prevPage, String prevCategory, boolean prevMyOnly, SearchState prior, long expiresAt) {
            this.prevPage = prevPage; this.prevCategory = prevCategory; this.prevMyOnly = prevMyOnly; this.prior = prior; this.expiresAt = expiresAt;
        }
    }

    /**
     * Request chat input for seller filter; closes inventory and instructs player.
     */
    public void request(Player p, int prevPage, String prevCategory, boolean prevMyOnly, SearchState prior) {
        long ttl = System.currentTimeMillis() + 30_000L;
        pending.put(p.getUniqueId(), new Pending(prevPage, prevCategory, prevMyOnly, prior, ttl));
        p.closeInventory();
        p.sendMessage(plugin.getMessages().msgOr("search.seller-chat-prompt", "<gray>Type the seller <white>name</white> or <white>UUID</white> in chat within <white>30s</white>. Type <yellow>cancel</yellow> to abort.</gray>"));
        // Schedule timeout
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Pending pd = pending.get(p.getUniqueId());
            if (pd != null && System.currentTimeMillis() >= pd.expiresAt) {
                pending.remove(p.getUniqueId());
                p.sendMessage(plugin.getMessages().msgOr("search.seller-chat-timeout", "<yellow>Seller input timed out.</yellow>"));
            }
        }, 20L * 30);
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player p = event.getPlayer();
        Pending pd = pending.get(p.getUniqueId());
        if (pd == null) return;
        event.setCancelled(true); // Do not broadcast their input
        String msg = event.getMessage();
        // Handle on main thread since we will open inventories
        final String capturedMsg = msg;
        final Pending capturedPd = pd;
        Bukkit.getScheduler().runTask(plugin, () -> {
            pending.remove(p.getUniqueId());
            String m = capturedMsg;
            if (m == null) m = "";
            if (m.equalsIgnoreCase("cancel")) {
                p.sendMessage(plugin.getMessages().msgOr("search.seller-chat-cancelled", "<gray>Cancelled.</gray>"));
                new dev.lsdmc.silkAH.gui.SearchMenu(plugin).open(p, capturedPd.prevPage, capturedPd.prevCategory, capturedPd.prevMyOnly, capturedPd.prior);
                return;
            }
            String text = m.trim();
            SearchState prior = capturedPd.prior;
            SearchState next = new SearchState(
                    prior == null ? null : prior.query(),
                    prior == null ? null : prior.minPrice(),
                    prior == null ? null : prior.maxPrice(),
                    prior == null ? null : prior.sort(),
                    prior == null ? null : prior.material(),
                    prior == null ? null : prior.loreQuery(),
                    prior == null ? null : prior.enchantQuery(),
                    text
            );
            p.sendMessage(plugin.getMessages().msgOr("search.seller-chat-applied", "<green>Seller filter applied.</green>"));
            new dev.lsdmc.silkAH.gui.SlimViewMenu(plugin).open(p, 0, capturedPd.prevCategory, capturedPd.prevMyOnly, next);
        });
    }
}
