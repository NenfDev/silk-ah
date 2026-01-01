package dev.lsdmc.silkAH.command;

import dev.lsdmc.silkAH.SilkAH;
import dev.lsdmc.silkAH.gui.SlimViewMenu;
import dev.lsdmc.silkAH.manager.WatchlistManager;
import dev.lsdmc.silkAH.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class AhCommand implements CommandExecutor, TabCompleter {

    private final SilkAH plugin;

    public AhCommand(SilkAH plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // Handle help for all senders (console-friendly) before player-only guard
        if (args.length > 0 && args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getMessages().msg("only-players"));
            return true;
        }

        if (args.length == 0) {
            // Base command: open main GUI
            if (!player.hasPermission("silkah.use")) {
                player.sendMessage(plugin.getMessages().msg("no-permission"));
                return true;
            }
            new SlimViewMenu(plugin).open(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "claim" -> {
                int count = plugin.getListingManager().claimReturns(player);
                if (count <= 0) {
                    player.sendMessage(plugin.getMessages().msg("no-returns"));
                } else {
                    String plural = count == 1 ? "" : "s";
                    player.sendMessage(plugin.getMessages().msg("claimed-returns", java.util.Map.of(
                            "count", String.valueOf(count),
                            "plural", plural
                    )));
                }
                return true;
            }
            case "buy" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.getMessages().msg("usage.buy"));
                    return true;
                }
                if (!plugin.getEconomyManager().isAvailable()) {
                    player.sendMessage(plugin.getMessages().msg("economy-unavailable"));
                    return true;
                }
                try {
                    UUID id = UUID.fromString(args[1]);
                    plugin.getListingManager().buyListing(player, id);
                } catch (IllegalArgumentException ex) {
                    player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
                }
                return true;
            }
            case "inspect" -> {
                if (args.length < 2) {
                    player.sendMessage(plugin.getMessages().msg("usage.inspect"));
                    return true;
                }
                try {
                    UUID id = UUID.fromString(args[1]);
                    var opt = plugin.getListingManager().getById(id);
                    if (opt.isEmpty()) {
                        player.sendMessage(plugin.getMessages().msg("listing-unavailable"));
                        return true;
                    }
                    var l = opt.get();
                    String seller = player.getServer().getOfflinePlayer(l.getSeller()).getName();
                    player.sendMessage(plugin.getMessages().prefix().append(Text.mm("<gray>Listing Details:</gray>")));
                    player.sendMessage(Text.mm("<gray>  Item:</gray> <white>" + Text.pretty(l.getItem().getType()) + "</white>"));
                    player.sendMessage(Text.mm("<gray>  Price:</gray> <gold>$" + Text.money(l.getPrice()) + "</gold>"));
                    player.sendMessage(Text.mm("<gray>  Seller:</gray> <white>" + (seller == null ? l.getSeller() : seller) + "</white>"));
                    player.sendMessage(Text.mm("<gray>  ID:</gray> <dark_gray>" + l.getId() + "</dark_gray>"));
                } catch (IllegalArgumentException ex) {
                    player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
                }
                return true;
            }
            case "reload" -> {
                if (!sender.hasPermission("silkah.admin")) {
                    sender.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                plugin.reloadConfig();
                plugin.getMessages().reload();
                sender.sendMessage(plugin.getMessages().msg("reloaded"));
                return true;
            }
            case "admin" -> {
                if (!sender.hasPermission("silkah.admin")) {
                    sender.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(dev.lsdmc.silkAH.util.Text.mm("<red>Usage: /ah admin <cancel|returns> ...</red>"));
                    return true;
                }
                String adminSub = args[1].toLowerCase(Locale.ROOT);
                switch (adminSub) {
                    case "cancel" -> {
                        if (args.length < 3) {
                            sender.sendMessage(dev.lsdmc.silkAH.util.Text.mm("<red>Usage: /ah admin cancel <id></red>"));
                            return true;
                        }
                        UUID id = tryParseUuid(args[2]);
                        if (id == null) {
                            sender.sendMessage(dev.lsdmc.silkAH.util.Text.mm("<red>Invalid UUID.</red>"));
                            return true;
                        }
                        boolean ok = plugin.getListingManager().cancelListingAdmin(player, id);
                        sender.sendMessage(plugin.getMessages().prefix().append(Text.mm(ok ? "<green>Force cancelled listing.</green>" : "<red>Listing not found.</red>")));
                    }
                    case "returns" -> {
                        if (args.length < 3) {
                            sender.sendMessage(dev.lsdmc.silkAH.util.Text.mm("<red>Usage: /ah admin returns <player></red>"));
                            return true;
                        }
                        OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                        new dev.lsdmc.silkAH.gui.ReturnsMenu(plugin).open(player, 0, null, false, null, target.getUniqueId());
                    }
                    default -> sender.sendMessage(dev.lsdmc.silkAH.util.Text.mm("<red>Unknown admin subcommand.</red>"));
                }
                return true;
            }
            case "compact" -> {
                if (!player.hasPermission("silkah.compact")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                new SlimViewMenu(plugin).open(player);
                return true;
            }
            case "sell" -> {
                if (!player.hasPermission("silkah.sell")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(plugin.getMessages().msg("usage.sell"));
                    return true;
                }
                Double price = parseDouble(args[1]);
                if (price == null || price <= 0) {
                    player.sendMessage(plugin.getMessages().msg("invalid-price"));
                    return true;
                }
                // Use group default and clamp to [min,max]
                int hours = plugin.getLimitManager().getDefaultDurationHours(player);
                if (args.length >= 3) {
                    Integer h = parseInt(args[2]);
                    if (h == null || h <= 0) {
                        player.sendMessage(plugin.getMessages().msg("invalid-hours"));
                        return true;
                    }
                    int minH = plugin.getLimitManager().getMinDurationHours(player);
                    int maxH = plugin.getLimitManager().getMaxDurationHours(player);
                    hours = Math.max(minH, Math.min(maxH, h));
                }
                // Ensure default is within bounds as well
                int minH = plugin.getLimitManager().getMinDurationHours(player);
                int maxH = plugin.getLimitManager().getMaxDurationHours(player);
                hours = Math.max(minH, Math.min(maxH, hours));
                ItemStack inHand = player.getInventory().getItemInMainHand();
                if (inHand == null || inHand.getType() == Material.AIR) {
                    player.sendMessage(plugin.getMessages().msg("hold-item"));
                    return true;
                }
                long durationMs = hours * 60L * 60L * 1000L;
                // Create listing with the full stack in hand (simple behavior)
                plugin.getListingManager().listItem(player, inHand, price, durationMs);
                // Remove from player hand
                player.getInventory().setItemInMainHand(null);
                player.sendMessage(plugin.getMessages().msg("listed", java.util.Map.of(
                        "price", dev.lsdmc.silkAH.util.Text.money(price),
                        "hours", String.valueOf(hours)
                )));
                return true;
            }
            case "quicksell" -> {
                if (!player.hasPermission("silkah.quicksell")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                ItemStack inHand = player.getInventory().getItemInMainHand();
                if (inHand == null || inHand.getType() == Material.AIR) {
                    player.sendMessage(plugin.getMessages().msg("hold-item"));
                    return true;
                }
                Double price = args.length >= 2 ? parseDouble(args[1]) : null;
                if (price == null || price <= 0) {
                    var stats = plugin.getPriceHistoryManager().getStats(inHand.getType());
                    if (stats.volume() > 0 && stats.median() > 0) {
                        price = stats.median();
                    }
                }
                if (price == null || price <= 0) {
                    player.sendMessage(plugin.getMessages().msg("usage.quicksell"));
                    return true;
                }
                // Use bounded default hours
                int hours = plugin.getLimitManager().getDefaultDurationHours(player);
                int minH = plugin.getLimitManager().getMinDurationHours(player);
                int maxH = plugin.getLimitManager().getMaxDurationHours(player);
                hours = Math.max(minH, Math.min(maxH, hours));
                long durationMs = hours * 60L * 60L * 1000L;
                plugin.getListingManager().listItem(player, inHand, price, durationMs);
                player.getInventory().setItemInMainHand(null);
                player.sendMessage(plugin.getMessages().msg("quicklisted", java.util.Map.of(
                        "price", dev.lsdmc.silkAH.util.Text.money(price)
                )));
                return true;
            }
            case "watch" -> {
                if (!player.hasPermission("silkah.watch")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(plugin.getMessages().msg("usage.watch"));
                    return true;
                }
                String action = args[1].toLowerCase(Locale.ROOT);
                WatchlistManager wm = plugin.getWatchlistManager();
                switch (action) {
                    case "add" -> {
                        if (args.length < 3) {
                            player.sendMessage(plugin.getMessages().msg("usage.watch"));
                            return true;
                        }
                        Material mat = parseMaterial(args[2]);
                        if (mat == null) {
                            player.sendMessage(plugin.getMessages().msg("watch.invalid-material", java.util.Map.of("material", args[2])));
                            return true;
                        }
                        Double min = args.length >= 4 ? parseDouble(args[3]) : null;
                        Double max = args.length >= 5 ? parseDouble(args[4]) : null;
                        wm.addWatch(player, mat, min, max);
                        player.sendMessage(plugin.getMessages().msg("watch.added", java.util.Map.of(
                                "material", mat.name(),
                                "min", min == null ? "-" : dev.lsdmc.silkAH.util.Text.money(min),
                                "max", max == null ? "-" : dev.lsdmc.silkAH.util.Text.money(max)
                        )));
                        return true;
                    }
                    case "remove" -> {
                        if (args.length < 3) {
                            player.sendMessage(plugin.getMessages().msg("usage.watch"));
                            return true;
                        }
                        Material mat = parseMaterial(args[2]);
                        if (mat == null) {
                            player.sendMessage(plugin.getMessages().msg("watch.invalid-material", java.util.Map.of("material", args[2])));
                            return true;
                        }
                        boolean removed = wm.removeWatch(player, mat);
                        if (removed) {
                            player.sendMessage(plugin.getMessages().msg("watch.removed", java.util.Map.of("material", mat.name())));
                        } else {
                            player.sendMessage(plugin.getMessages().msg("watch.list.empty"));
                        }
                        return true;
                    }
                    case "list" -> {
                        var list = wm.getWatches(player);
                        if (list.isEmpty()) {
                            player.sendMessage(plugin.getMessages().msg("watch.list.empty"));
                        } else {
                            player.sendMessage(plugin.getMessages().msg("watch.list.header"));
                            list.forEach(w -> player.sendMessage(plugin.getMessages().msg("watch.list.entry", java.util.Map.of(
                                    "material", w.getKey().name(),
                                    "min", w.getMinPrice() == null ? "-" : dev.lsdmc.silkAH.util.Text.money(w.getMinPrice()),
                                    "max", w.getMaxPrice() == null ? "-" : dev.lsdmc.silkAH.util.Text.money(w.getMaxPrice())
                            ))));
                        }
                        return true;
                    }
                    case "clear" -> {
                        wm.clear(player);
                        player.sendMessage(plugin.getMessages().msg("watch.cleared"));
                        return true;
                    }
                    default -> {
                        player.sendMessage(plugin.getMessages().msg("usage.watch"));
                        return true;
                    }
                }
            }
            case "search" -> {
                if (!player.hasPermission("silkah.search")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                player.sendMessage(plugin.getMessages().msg("coming-soon"));
                return true;
            }
            case "relist" -> {
                if (!player.hasPermission("silkah.relist")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(plugin.getMessages().msg("usage.relist"));
                    return true;
                }
                try {
                    UUID id = UUID.fromString(args[1]);
                    Double price = null;
                    if (args.length >= 3) {
                        price = parseDouble(args[2]);
                        if (price == null || price <= 0) {
                            player.sendMessage(plugin.getMessages().msg("invalid-price"));
                            return true;
                        }
                    }
                    plugin.getListingManager().relist(player, id, price == null ? -1D : price);
                } catch (IllegalArgumentException ex) {
                    player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
                }
                return true;
            }
            case "notifications", "notify", "alerts" -> {
                boolean enabled = plugin.getSettingsManager().toggleNotifications(player.getUniqueId());
                String state = enabled ? "enabled" : "disabled";
                player.sendMessage(plugin.getMessages().msg("notifications-toggled", java.util.Map.of("state", state)));
                return true;
            }
            case "cancel", "remove", "delist" -> {
                if (!player.hasPermission("silkah.cancel")) {
                    player.sendMessage(plugin.getMessages().msg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage(plugin.getMessages().msg("usage.cancel"));
                    return true;
                }
                // Accept full UUID or a readable short token (e.g., first 8 chars before the first dash)
                String token = args[1];
                UUID id = tryParseUuid(token);
                if (id == null) {
                    // Resolve by prefix among the player's own active listings
                    String needleCompact = token.toLowerCase(Locale.ROOT).replace("-", "");
                    var mine = new java.util.ArrayList<dev.lsdmc.silkAH.model.Listing>();
                    for (var l : plugin.getListingManager().getActiveListings()) {
                        if (l.getSeller().equals(player.getUniqueId())) mine.add(l);
                    }
                    java.util.List<dev.lsdmc.silkAH.model.Listing> matches = new java.util.ArrayList<>();
                    for (var l : mine) {
                        String full = l.getId().toString().toLowerCase(Locale.ROOT);
                        String compact = full.replace("-", "");
                        String firstSeg = full.substring(0, Math.min(8, full.length()));
                        if (compact.startsWith(needleCompact) || firstSeg.startsWith(needleCompact)) {
                            matches.add(l);
                        }
                    }
                    if (matches.size() == 1) {
                        id = matches.get(0).getId();
                    }
                }

                if (id == null) {
                    player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
                    return true;
                }

                var result = plugin.getListingManager().cancelListing(player, id);
                switch (result) {
                    case SUCCESS -> player.sendMessage(plugin.getMessages().msg("cancel.success"));
                    case NOT_OWNER -> player.sendMessage(plugin.getMessages().msg("cancel.not-owner"));
                    case NOT_FOUND -> player.sendMessage(plugin.getMessages().msg("cancel.not-found"));
                }
                return true;
            }
            default -> {
                // Unknown subcommand: show basic help inline
                sendHelp(player, label);
                return true;
            }
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> base = new ArrayList<>(Arrays.asList("help", "sell", "quicksell", "buy", "inspect", "compact", "search", "watch", "claim", "relist", "cancel", "notifications"));
            if (sender.hasPermission("silkah.admin")) {
                base.add("reload");
                base.add("admin");
            }
            return filterPrefix(base, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission("silkah.admin")) {
            return filterPrefix(Arrays.asList("cancel", "returns"), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("cancel") && sender.hasPermission("silkah.admin")) {
            List<String> ids = new ArrayList<>();
            for (var l : plugin.getListingManager().getActiveListings()) {
                String full = l.getId().toString();
                ids.add(full.substring(0, 8));
                if (ids.size() >= 50) break;
            }
            return filterPrefix(ids, args[2]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("returns") && sender.hasPermission("silkah.admin")) {
            return null; // default player names
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("cancel") || args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("delist"))) {
            if (sender instanceof Player p) {
                List<String> ids = new ArrayList<>();
                for (var l : plugin.getListingManager().getActiveListings()) {
                    if (l.getSeller().equals(p.getUniqueId())) {
                        String full = l.getId().toString();
                        String shortId = full.substring(0, Math.min(full.indexOf('-') > 0 ? full.indexOf('-') : 8, full.length()));
                        ids.add(shortId);
                    }
                    if (ids.size() >= 50) break;
                }
                return filterPrefix(ids, args[1]);
            }
            return List.of();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("watch")) {
            return filterPrefix(Arrays.asList("add", "remove", "list", "clear"), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("watch") && args[1].equalsIgnoreCase("add")) {
            String prefix = args[2].toUpperCase(Locale.ROOT);
            List<String> mats = new ArrayList<>();
            for (Material m : Material.values()) {
                if (m.name().startsWith(prefix)) mats.add(m.name());
                if (mats.size() >= 50) break; // keep list manageable
            }
            return mats;
        }
        return List.of();
    }

    private void sendWatchUsage(Player player, String label) { player.sendMessage(plugin.getMessages().msg("usage.watch")); }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(plugin.getMessages().msg("help.header"));
        sender.sendMessage(plugin.getMessages().msg("help.sep"));
        sender.sendMessage(plugin.getMessages().msgOr("help.commands.header", "<white>Commands</white>"));

        boolean isPlayer = sender instanceof Player;
        if (!isPlayer || sender.hasPermission("silkah.use")) {
            sender.sendMessage(plugin.getMessages().msg("help.commands.open"));
            sender.sendMessage(plugin.getMessages().msg("help.commands.buy"));
            sender.sendMessage(plugin.getMessages().msg("help.commands.inspect"));
            sender.sendMessage(plugin.getMessages().msg("help.commands.claim"));
        }
        if (!isPlayer || sender.hasPermission("silkah.sell"))
            sender.sendMessage(plugin.getMessages().msg("help.commands.sell"));
        if (!isPlayer || sender.hasPermission("silkah.quicksell"))
            sender.sendMessage(plugin.getMessages().msg("help.commands.quicksell"));
        if (!isPlayer || sender.hasPermission("silkah.cancel"))
            sender.sendMessage(plugin.getMessages().msg("help.commands.cancel"));
        if (!isPlayer || sender.hasPermission("silkah.watch"))
            sender.sendMessage(plugin.getMessages().msg("help.commands.watch"));
        if (!isPlayer || sender.hasPermission("silkah.relist"))
            sender.sendMessage(plugin.getMessages().msg("help.commands.relist"));
        if (sender.hasPermission("silkah.admin"))
            sender.sendMessage(plugin.getMessages().msg("help.commands.reload"));

        java.util.List<net.kyori.adventure.text.Component> shortcuts = plugin.getMessages().msgList("help.shortcuts");
        if (shortcuts != null && !shortcuts.isEmpty()) {
            sender.sendMessage(plugin.getMessages().msg("help.sep"));
            sender.sendMessage(plugin.getMessages().msgOr("help.shortcuts.header", "<white>Shortcuts</white>"));
            for (var line : shortcuts) sender.sendMessage(line);
        }

        java.util.List<net.kyori.adventure.text.Component> tips = plugin.getMessages().msgList("help.tips");
        if (tips != null && !tips.isEmpty()) {
            sender.sendMessage(plugin.getMessages().msg("help.sep"));
            sender.sendMessage(plugin.getMessages().msgOr("help.tips.header", "<white>Pro tips</white>"));
            for (var line : tips) sender.sendMessage(line);
        }

        sender.sendMessage(plugin.getMessages().msg("help.footer"));
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        String p = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String s : options) if (s.toLowerCase(Locale.ROOT).startsWith(p)) out.add(s);
        return out;
    }

    private static Double parseDouble(String s) {
        try { return Double.parseDouble(s); } catch (Exception ignored) { return null; }
    }

    private static Integer parseInt(String s) {
        try { return Integer.parseInt(s); } catch (Exception ignored) { return null; }
    }

    private static Material parseMaterial(String s) {
        try { return Material.valueOf(s.toUpperCase(Locale.ROOT)); } catch (Exception ignored) { return null; }
    }

    private static UUID tryParseUuid(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException ignored) {
            // Not a full UUID; allow null and resolve by prefix elsewhere
            return null;
        }
    }
}
