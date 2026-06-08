package online.racesmp.holorace;

import online.racesmp.holorace.api.HoloRacePlaceholder;
import online.racesmp.holorace.commands.HoloRaceCommand;
import online.racesmp.holorace.listeners.PlayerListener;
import online.racesmp.holorace.listeners.RaceEffectListener;
import online.racesmp.holorace.managers.LangManager;
import online.racesmp.holorace.managers.PlayerDataManager;
import online.racesmp.holorace.managers.RaceManager;
import online.racesmp.holorace.managers.WeightManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class HoloRace extends JavaPlugin {

    private static HoloRace instance;
    private RaceManager raceManager;
    private PlayerDataManager playerDataManager;
    private WeightManager weightManager;
    private LangManager langManager;

    @Override
    public void onEnable() {
        instance = this;

        // Save default configs
        saveDefaultConfig();
        saveResource("lang.yml", false);
        saveResource("weight.yml", false);

        // Init managers
        langManager = new LangManager(this);
        raceManager = new RaceManager(this);
        weightManager = new WeightManager(this);
        playerDataManager = new PlayerDataManager(this);

        // Load races from /races/ folder
        raceManager.loadRaces();
        weightManager.load();

        // Register command
        getCommand("holorace").setExecutor(new HoloRaceCommand(this));

        // Register listeners
        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
        Bukkit.getPluginManager().registerEvents(new RaceEffectListener(this), this);

        // PlaceholderAPI
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new HoloRacePlaceholder(this).register();
            getLogger().info("Đã kết nối PlaceholderAPI!");
        }

        getLogger().info("HoloRace 0.1 đã khởi động! - RaceSMP.online");
    }

    @Override
    public void onDisable() {
        if (playerDataManager != null) {
            playerDataManager.saveAll();
        }
        getLogger().info("HoloRace đã tắt.");
    }

    public static HoloRace getInstance() { return instance; }
    public RaceManager getRaceManager() { return raceManager; }
    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public WeightManager getWeightManager() { return weightManager; }
    public LangManager getLangManager() { return langManager; }
}
