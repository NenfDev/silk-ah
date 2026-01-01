package dev.lsdmc.silkAH;

import dev.lsdmc.silkAH.command.AhCommand;
import dev.lsdmc.silkAH.config.ConfigLoader;
import dev.lsdmc.silkAH.integration.LuckPermsHook;
import dev.lsdmc.silkAH.integration.PlaceholderHook;
import dev.lsdmc.silkAH.integration.VaultHook;
import dev.lsdmc.silkAH.listener.AuctionExpireListener;
import dev.lsdmc.silkAH.listener.InventoryClickListener;
import dev.lsdmc.silkAH.listener.PlayerJoinListener;
import dev.lsdmc.silkAH.manager.*;
import dev.lsdmc.silkAH.storage.Database;
import dev.lsdmc.silkAH.util.MessageService;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SilkAH extends JavaPlugin {

    private ListingManager listingManager;
    private PriceHistoryManager priceHistoryManager;
    private EconomyManager economyManager;
    private LimitManager limitManager;
    private WatchlistManager watchlistManager;
    private ReputationManager reputationManager;
    private CategoryManager categoryManager;
    private WebSyncManager webSyncManager;
    private MessageService messages;
    private SuggestionManager suggestionManager;
    private SellerChatPromptManager sellerChatPromptManager;
    private SettingsManager settingsManager;

    @Override
    public void onEnable() {
        // 1. Load configs
        saveDefaultConfig();
        ConfigLoader.load(this);

        // Branding/messages
        messages = new MessageService(this);

        // 2. Initialize hooks
        VaultHook.init(this);
        LuckPermsHook.init(this);
        PlaceholderHook.init(this);

        // 3. Initialize storage
        Database db = new Database(getDataFolder());

        // 4. Initialize managers
        listingManager = new ListingManager(this, db);
        priceHistoryManager = new PriceHistoryManager(db);
        economyManager = new EconomyManager(this, VaultHook.getEconomy());
        limitManager = new LimitManager(this);
        watchlistManager = new WatchlistManager(this, db);
        reputationManager = new ReputationManager(db);
        categoryManager = new CategoryManager(this);
        webSyncManager = new WebSyncManager();
        suggestionManager = new SuggestionManager(this);
        sellerChatPromptManager = new SellerChatPromptManager(this);
        settingsManager = new SettingsManager(db);

        // 5. Register commands
        PluginCommand ah = getCommand("ah");
        if (ah != null) {
            AhCommand cmd = new AhCommand(this);
            ah.setExecutor(cmd);
            ah.setTabCompleter(cmd);
        } else {
            getLogger().warning("Command 'ah' is not defined in plugin.yml!");
        }

        // 6. Register listeners
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryClickListener(this), this);
        getServer().getPluginManager().registerEvents(new AuctionExpireListener(this), this);
        getServer().getPluginManager().registerEvents(sellerChatPromptManager, this);

        // 7. Register placeholders for PAPI (inside PlaceholderHook)
        PlaceholderHook.register(this);

        // 8. Console banner
        messages.printConsoleLogo();

        // 9. bStats
        try {
            new org.bstats.bukkit.Metrics(this, 21345);
        } catch (Throwable ignored) {}
    }

    @Override
    public void onDisable() {
        // Gracefully shut down
        if (listingManager != null) listingManager.shutdown();
        if (webSyncManager != null) webSyncManager.shutdown();
    }

    public ListingManager getListingManager() { return listingManager; }
    public PriceHistoryManager getPriceHistoryManager() { return priceHistoryManager; }
    public EconomyManager getEconomyManager() { return economyManager; }
    public LimitManager getLimitManager() { return limitManager; }
    public WatchlistManager getWatchlistManager() { return watchlistManager; }
    public ReputationManager getReputationManager() { return reputationManager; }
    public CategoryManager getCategoryManager() { return categoryManager; }
    public MessageService getMessages() { return messages; }
    public SuggestionManager getSuggestionManager() { return suggestionManager; }
    public SellerChatPromptManager getSellerChatPromptManager() { return sellerChatPromptManager; }
    public SettingsManager getSettingsManager() { return settingsManager; }
}
