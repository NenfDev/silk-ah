package dev.lsdmc.silkAH.util;

import dev.lsdmc.silkAH.SilkAH;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

/**
 * Centralized messaging and branding helpers.
 */
public final class MessageService {
    private final SilkAH plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private YamlConfiguration bundle;

    public MessageService(SilkAH plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File f = new File(plugin.getDataFolder(), "messages.yml");
        this.bundle = YamlConfiguration.loadConfiguration(f);

        // Merge in any missing defaults from the bundled resource to prevent stale prod files
        try (InputStream in = plugin.getResource("messages.yml")) {
            if (in != null) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
                int merged = mergeMissingDefaults(this.bundle, defaults);
                if (merged > 0) {
                    this.bundle.save(f);
                    plugin.getLogger().info("messages.yml updated with " + merged + " new default key(s).");
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to merge default messages.yml: " + e.getMessage());
        }
    }

    public Component prefix() {
        String p = bundle.getString("brand.prefix", "<gold>SilkAH</gold> <gray>»</gray> ");
        return mm.deserialize(p);
    }

    public String brandName() {
        return bundle.getString("brand.name", "SilkAH");
    }

    public String accentOpenTag() {
        // Example: <gradient:#C6FFDD:#FBD786:#f7797d>
        return bundle.getString("brand.accentGradient", "<gradient:#C6FFDD:#FBD786:#f7797d>");
    }

    public Component accent(String text) {
        return mm.deserialize(accentOpenTag() + text + "</gradient>");
    }

    public boolean consoleLogoEnabled() {
        return plugin.getConfig().getBoolean("console.logo", true);
    }

    public String guiTitle(String key) {
        return bundle.getString("gui." + key, brandName() + " ▸ Auction House");
    }

    public List<Component> guiLore(String key, Map<String, String> placeholders) {
        List<String> lines = bundle.getStringList("gui." + key);
        List<Component> out = new ArrayList<>();
        TagResolver[] resolvers = placeholders.entrySet().stream()
                .map(e -> Placeholder.parsed(e.getKey(), e.getValue()))
                .toArray(TagResolver[]::new);
        for (String raw : lines) {
            out.add(mm.deserialize(raw, resolvers));
        }
        return out;
    }

    public Component guiLabel(String key) {
        return mm.deserialize(bundle.getString("gui." + key, key));
    }

    public Component guiLabel(String key, Map<String, String> placeholders) {
        String raw = bundle.getString("gui." + key, key);
        TagResolver[] resolvers = placeholders.entrySet().stream()
                .map(e -> Placeholder.parsed(e.getKey(), e.getValue()))
                .toArray(TagResolver[]::new);
        return mm.deserialize(raw, resolvers);
    }

    public Component msg(String key) {
        String raw = bundle.getString("messages." + key, "<gray>" + key + "</gray>");
        return mm.deserialize(raw);
    }

    public Component msg(String key, Map<String, String> placeholders) {
        String raw = bundle.getString("messages." + key, "<gray>" + key + "</gray>");
        TagResolver[] resolvers = placeholders.entrySet().stream()
                .map(e -> Placeholder.parsed(e.getKey(), e.getValue()))
                .toArray(TagResolver[]::new);
        return mm.deserialize(raw, resolvers);
    }

    /**
     * Returns a list of message components from messages.<key> (YAML string list).
     * If the list is missing or empty, returns an empty list.
     */
    public List<Component> msgList(String key) {
        List<String> lines = bundle.getStringList("messages." + key);
        List<Component> out = new ArrayList<>();
        if (lines != null) {
            for (String raw : lines) {
                if (raw != null && !raw.isEmpty()) {
                    out.add(mm.deserialize(raw));
                }
            }
        }
        return out;
    }

    /**
     * Returns true if messages.<key> exists in the bundle (any non-section value).
     */
    public boolean hasMessageKey(String key) {
        return bundle.contains("messages." + key);
    }

    /**
     * Deserialize messages.<key> or use the provided MiniMessage fallback when missing.
     */
    public Component msgOr(String key, String fallbackMini) {
        String path = "messages." + key;
        String raw = bundle.contains(path) ? bundle.getString(path) : null;
        if (raw == null || raw.isEmpty()) raw = fallbackMini;
        return mm.deserialize(raw);
    }

    public void send(CommandSender sender, String key) {
        sender.sendMessage(msg(key));
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        sender.sendMessage(msg(key, placeholders));
    }

    public void sendPrefixed(CommandSender sender, String key) {
        sender.sendMessage(prefix().append(msg(key)));
    }

    public void sendPrefixed(CommandSender sender, String key, Map<String, String> placeholders) {
        sender.sendMessage(prefix().append(msg(key, placeholders)));
    }

    public void printConsoleLogo() {
        if (!consoleLogoEnabled()) return;
        var desc = plugin.getDescription();
        String name = brandName();
        String ver = desc.getVersion();
        boolean vault = dev.lsdmc.silkAH.integration.VaultHook.getEconomy() != null;
        boolean lp = Bukkit.getPluginManager().getPlugin("LuckPerms") != null;
        boolean papi = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        String website = desc.getWebsite();

        String[] lines = new String[] {
                "==========================================",
                " " + name + " v" + ver + " enabled",
                " Hooks: Vault=" + vault + ", LuckPerms=" + lp + ", PlaceholderAPI=" + papi,
                (website != null && !website.isBlank()) ? (" Website: " + website) : "",
                "=========================================="
        };
        for (String l : lines) {
            if (l != null && !l.isEmpty()) plugin.getLogger().info(l);
        }
    }

    private int mergeMissingDefaults(YamlConfiguration target, YamlConfiguration defaults) {
        int merged = 0;
        for (String key : defaults.getKeys(true)) {
            // Skip pure sections; only copy leaf values
            if (defaults.isConfigurationSection(key)) continue;
            if (!target.contains(key)) {
                Object val = defaults.get(key);
                target.set(key, val);
                merged++;
            }
        }
        return merged;
    }
}
