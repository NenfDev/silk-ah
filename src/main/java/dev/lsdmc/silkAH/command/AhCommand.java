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
        if (args.length > 0 && args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getMessages().msg("only-players"));
            return true;
        }

        if (args.length == 0) {
            if (!player.hasPermission("silkah.use")) {
                player.sendMessage(plugin.getMessages().msg("no-permission"));
                return true;
            }
            new SlimViewMenu(plugin).open(player);
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);
        switch (subCommand) {
            case "claim" -> handleClaim(player);
            case "buy" -> handleBuy(player, args);
            case "sell" -> handleSell(player, args);
            case "quicksell" -> handleQuickSell(player, args);
            case "watch" -> handleWatch(player, args);
            case "cancel", "remove", "delist" -> handleCancel(player, args);
            case "admin" -> handleAdmin(player, args);
            case "reload" -> handleReload(sender);
            case "notifications", "notify", "alerts" -> handleToggleNotifications(player);
            case "inspect" -> handleInspect(player, args);
            case "compact" -> handleCompact(player);
            case "search" -> handleSearch(player);
            case "relist" -> handleRelist(player, args);
            default -> sendHelp(player, label);
        }
        return true;
    }

    private void handleClaim(Player player) {
        int count = plugin.getListingManager().claimReturns(player);
        if (count <= 0) {
            player.sendMessage(plugin.getMessages().msg("no-returns"));
        } else {
            player.sendMessage(plugin.getMessages().msg("claimed-returns", java.util.Map.of(
                    "count", String.valueOf(count),
                    "plural", count == 1 ? "" : "s"
            )));
        }
    }

    private void handleBuy(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessages().msg("usage.buy"));
            return;
        }
        UUID id = tryParseUuid(args[1]);
        if (id == null) {
            player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
            return;
        }
        plugin.getListingManager().buyListing(player, id);
    }

    private void handleSell(Player player, String[] args) {
        if (!player.hasPermission("silkah.sell")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(plugin.getMessages().msg("usage.sell"));
            return;
        }
        Double price = parseDouble(args[1]);
        if (price == null || price <= 0) {
            player.sendMessage(plugin.getMessages().msg("invalid-price"));
            return;
        }

        int hours = getClampedDuration(player, args.length >= 3 ? parseInt(args[2]) : null);
        if (args.length >= 3 && (parseInt(args[2]) == null || parseInt(args[2]) <= 0)) {
            player.sendMessage(plugin.getMessages().msg("invalid-hours"));
            return;
        }

        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType() == Material.AIR) {
            player.sendMessage(plugin.getMessages().msg("hold-item"));
            return;
        }

        long durationMs = hours * 3600000L;
        plugin.getListingManager().listItem(player, inHand, price, durationMs);
        player.getInventory().setItemInMainHand(null);
        player.sendMessage(plugin.getMessages().msg("listed", java.util.Map.of(
                "price", Text.money(price),
                "hours", String.valueOf(hours)
        )));
    }

    private void handleQuickSell(Player player, String[] args) {
        if (!player.hasPermission("silkah.quicksell")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType() == Material.AIR) {
            player.sendMessage(plugin.getMessages().msg("hold-item"));
            return;
        }
        Double price = args.length >= 2 ? parseDouble(args[1]) : null;
        if (price == null || price <= 0) {
            var stats = plugin.getPriceHistoryManager().getStats(inHand.getType());
            if (stats.volume() > 0 && stats.median() > 0) price = stats.median();
        }
        if (price == null || price <= 0) {
            player.sendMessage(plugin.getMessages().msg("usage.quicksell"));
            return;
        }

        int hours = getClampedDuration(player, null);
        long durationMs = hours * 3600000L;
        plugin.getListingManager().listItem(player, inHand, price, durationMs);
        player.getInventory().setItemInMainHand(null);
        player.sendMessage(plugin.getMessages().msg("quicklisted", java.util.Map.of("price", Text.money(price))));
    }

    private void handleWatch(Player player, String[] args) {
        if (!player.hasPermission("silkah.watch")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(plugin.getMessages().msg("usage.watch"));
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        WatchlistManager wm = plugin.getWatchlistManager();
        switch (action) {
            case "add" -> {
                if (args.length < 3) {
                    player.sendMessage(plugin.getMessages().msg("usage.watch"));
                    return;
                }
                Material mat = parseMaterial(args[2]);
                if (mat == null) {
                    player.sendMessage(plugin.getMessages().msg("watch.invalid-material", java.util.Map.of("material", args[2])));
                    return;
                }
                Double min = args.length >= 4 ? parseDouble(args[3]) : null;
                Double max = args.length >= 5 ? parseDouble(args[4]) : null;
                wm.addWatch(player, mat, min, max);
                player.sendMessage(plugin.getMessages().msg("watch.added", java.util.Map.of(
                        "material", mat.name(),
                        "min", min == null ? "-" : Text.money(min),
                        "max", max == null ? "-" : Text.money(max)
                )));
            }
            case "remove" -> {
                if (args.length < 3) {
                    player.sendMessage(plugin.getMessages().msg("usage.watch"));
                    return;
                }
                Material mat = parseMaterial(args[2]);
                if (mat == null) {
                    player.sendMessage(plugin.getMessages().msg("watch.invalid-material", java.util.Map.of("material", args[2])));
                    return;
                }
                if (wm.removeWatch(player, mat)) {
                    player.sendMessage(plugin.getMessages().msg("watch.removed", java.util.Map.of("material", mat.name())));
                } else {
                    player.sendMessage(plugin.getMessages().msg("watch.list.empty"));
                }
            }
            case "list" -> {
                var list = wm.getWatches(player);
                if (list.isEmpty()) {
                    player.sendMessage(plugin.getMessages().msg("watch.list.empty"));
                } else {
                    player.sendMessage(plugin.getMessages().msg("watch.list.header"));
                    list.forEach(w -> player.sendMessage(plugin.getMessages().msg("watch.list.entry", java.util.Map.of(
                            "material", w.getKey().name(),
                            "min", w.getMinPrice() == null ? "-" : Text.money(w.getMinPrice()),
                            "max", w.getMaxPrice() == null ? "-" : Text.money(w.getMaxPrice())
                    ))));
                }
            }
            case "clear" -> {
                wm.clear(player);
                player.sendMessage(plugin.getMessages().msg("watch.cleared"));
            }
            default -> player.sendMessage(plugin.getMessages().msg("usage.watch"));
        }
    }

    private void handleCancel(Player player, String[] args) {
        if (!player.hasPermission("silkah.cancel")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(plugin.getMessages().msg("usage.cancel"));
            return;
        }
        String token = args[1];
        UUID id = tryParseUuid(token);
        if (id == null) {
            String needle = token.toLowerCase(Locale.ROOT).replace("-", "");
            var matches = plugin.getListingManager().getActiveListings().stream()
                    .filter(l -> l.getSeller().equals(player.getUniqueId()))
                    .filter(l -> {
                        String full = l.getId().toString().toLowerCase(Locale.ROOT);
                        String compact = full.replace("-", "");
                        String firstSeg = full.substring(0, Math.min(8, full.length()));
                        return compact.startsWith(needle) || firstSeg.startsWith(needle);
                    })
                    .toList();
            if (matches.size() == 1) id = matches.get(0).getId();
        }

        if (id == null) {
            player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
            return;
        }

        var result = plugin.getListingManager().cancelListing(player, id);
        switch (result) {
            case SUCCESS -> player.sendMessage(plugin.getMessages().msg("cancel.success"));
            case NOT_OWNER -> player.sendMessage(plugin.getMessages().msg("cancel.not-owner"));
            case NOT_FOUND -> player.sendMessage(plugin.getMessages().msg("cancel.not-found"));
        }
    }

    private void handleAdmin(Player player, String[] args) {
        if (!player.hasPermission("silkah.admin")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(Text.mm("<red>Usage: /ah admin <cancel|returns> ...</red>"));
            return;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "cancel" -> {
                if (args.length < 3) {
                    player.sendMessage(Text.mm("<red>Usage: /ah admin cancel <id></red>"));
                    return;
                }
                UUID id = tryParseUuid(args[2]);
                if (id == null) {
                    player.sendMessage(Text.mm("<red>Invalid UUID.</red>"));
                    return;
                }
                boolean ok = plugin.getListingManager().cancelListingAdmin(player, id);
                player.sendMessage(plugin.getMessages().prefix().append(Text.mm(ok ? "<green>Force cancelled listing.</green>" : "<red>Listing not found.</red>")));
            }
            case "returns" -> {
                if (args.length < 3) {
                    player.sendMessage(Text.mm("<red>Usage: /ah admin returns <player></red>"));
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                new dev.lsdmc.silkAH.gui.ReturnsMenu(plugin).open(player, 0, null, false, null, target.getUniqueId());
            }
            default -> player.sendMessage(Text.mm("<red>Unknown admin subcommand.</red>"));
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("silkah.admin")) {
            sender.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        plugin.reloadConfig();
        plugin.getMessages().reload();
        sender.sendMessage(plugin.getMessages().msg("reloaded"));
    }

    private void handleToggleNotifications(Player player) {
        boolean enabled = plugin.getSettingsManager().toggleNotifications(player.getUniqueId());
        player.sendMessage(plugin.getMessages().msg("notifications-toggled", java.util.Map.of("state", enabled ? "enabled" : "disabled")));
    }

    private void handleInspect(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(plugin.getMessages().msg("usage.inspect"));
            return;
        }
        UUID id = tryParseUuid(args[1]);
        if (id == null) {
            player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
            return;
        }
        var opt = plugin.getListingManager().getById(id);
        if (opt.isEmpty()) {
            player.sendMessage(plugin.getMessages().msg("listing-unavailable"));
            return;
        }
        var l = opt.get();
        String seller = Bukkit.getOfflinePlayer(l.getSeller()).getName();
        player.sendMessage(plugin.getMessages().prefix().append(Text.mm("<gray>Listing Details:</gray>")));
        player.sendMessage(Text.mm("<gray>  Item:</gray> <white>" + Text.pretty(l.getItem().getType()) + "</white>"));
        player.sendMessage(Text.mm("<gray>  Price:</gray> <gold>$" + Text.money(l.getPrice()) + "</gold>"));
        player.sendMessage(Text.mm("<gray>  Seller:</gray> <white>" + (seller == null ? l.getSeller() : seller) + "</white>"));
        player.sendMessage(Text.mm("<gray>  ID:</gray> <dark_gray>" + l.getId() + "</dark_gray>"));
    }

    private void handleCompact(Player player) {
        if (!player.hasPermission("silkah.compact")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        new SlimViewMenu(plugin).open(player);
    }

    private void handleSearch(Player player) {
        if (!player.hasPermission("silkah.search")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        player.sendMessage(plugin.getMessages().msg("coming-soon"));
    }

    private void handleRelist(Player player, String[] args) {
        if (!player.hasPermission("silkah.relist")) {
            player.sendMessage(plugin.getMessages().msg("no-permission"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(plugin.getMessages().msg("usage.relist"));
            return;
        }
        UUID id = tryParseUuid(args[1]);
        if (id == null) {
            player.sendMessage(plugin.getMessages().msg("invalid-uuid", java.util.Map.of("value", args[1])));
            return;
        }
        Double price = args.length >= 3 ? parseDouble(args[2]) : null;
        if (args.length >= 3 && (price == null || price <= 0)) {
            player.sendMessage(plugin.getMessages().msg("invalid-price"));
            return;
        }
        plugin.getListingManager().relist(player, id, price == null ? -1D : price);
    }

    private int getClampedDuration(Player player, Integer requestedHours) {
        int minH = plugin.getLimitManager().getMinDurationHours(player);
        int maxH = plugin.getLimitManager().getMaxDurationHours(player);
        int hours = (requestedHours == null) ? plugin.getLimitManager().getDefaultDurationHours(player) : requestedHours;
        return Math.max(minH, Math.min(maxH, hours));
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
