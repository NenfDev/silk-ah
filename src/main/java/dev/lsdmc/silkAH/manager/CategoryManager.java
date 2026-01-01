package dev.lsdmc.silkAH.manager;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.*;

public class CategoryManager {
    private final Plugin plugin;
    private final Map<String, Category> categories = new LinkedHashMap<>();

    public CategoryManager(Plugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        categories.clear();
        File file = new File(plugin.getDataFolder(), "categories.yml");
        if (!file.exists()) {
            plugin.saveResource("categories.yml", false);
        }
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = yml.getConfigurationSection("categories");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String name = sec.getString(key + ".name", key);
                String iconName = sec.getString(key + ".icon", "CHEST");
                Material icon;
                try { icon = Material.valueOf(iconName.toUpperCase(Locale.ROOT)); } catch (Exception e) { icon = Material.CHEST; }
                List<String> mats = sec.getStringList(key + ".materials");
                Set<Material> materials = new HashSet<>();
                for (String m : mats) {
                    try { materials.add(Material.valueOf(m.toUpperCase(Locale.ROOT))); } catch (Exception ignored) {}
                }
                categories.put(key.toLowerCase(Locale.ROOT), new Category(key.toLowerCase(Locale.ROOT), name, icon, materials));
            }
        }
    }

    public Collection<Category> getAll() { return categories.values(); }

    public Category getByKey(String key) { return key == null ? null : categories.get(key.toLowerCase(Locale.ROOT)); }

    public static final class Category {
        private final String key;
        private final String name;
        private final Material icon;
        private final Set<Material> materials;

        public Category(String key, String name, Material icon, Set<Material> materials) {
            this.key = key;
            this.name = name;
            this.icon = icon;
            this.materials = Collections.unmodifiableSet(materials);
        }

        public String getKey() { return key; }
        public String getName() { return name; }
        public Material getIcon() { return icon; }
        public Set<Material> getMaterials() { return materials; }
        public boolean contains(Material m) { return materials.isEmpty() || materials.contains(m); }
    }
}
