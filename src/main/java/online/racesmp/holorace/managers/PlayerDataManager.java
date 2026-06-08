package online.racesmp.holorace.managers;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.race.PlayerData;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerDataManager {

    private final HoloRace plugin;
    private final Map<UUID, PlayerData> cache = new HashMap<>();
    private File dataFile;
    private YamlConfiguration dataConfig;

    public PlayerDataManager(HoloRace plugin) {
        this.plugin = plugin;
        dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        if (!dataFile.exists()) {
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        loadAll();
    }

    private void loadAll() {
        if (dataConfig.getConfigurationSection("players") == null) return;
        for (String uuidStr : dataConfig.getConfigurationSection("players").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                PlayerData data = new PlayerData(uuid);
                String path = "players." + uuidStr;

                data.setCurrentRace(dataConfig.getString(path + ".current-race", null));
                data.setLastRandomTime(dataConfig.getLong(path + ".last-random-time", 0L));

                List<String> history = dataConfig.getStringList(path + ".history");
                int max = plugin.getConfig().getInt("max-history", 10);
                for (String h : history) {
                    data.addHistory(h, max);
                }
                // Fix: history added in order, reverse needed
                // Re-load cleanly
                cache.put(uuid, data);
            } catch (Exception e) {
                plugin.getLogger().warning("Lỗi load playerdata: " + uuidStr);
            }
        }
    }

    public PlayerData getData(UUID uuid) {
        return cache.computeIfAbsent(uuid, PlayerData::new);
    }

    public void savePlayer(UUID uuid) {
        PlayerData data = cache.get(uuid);
        if (data == null) return;
        String path = "players." + uuid.toString();
        dataConfig.set(path + ".current-race", data.getCurrentRace());
        dataConfig.set(path + ".last-random-time", data.getLastRandomTime());
        dataConfig.set(path + ".total-randoms", data.getTotalRandoms());
        dataConfig.set(path + ".history", data.getRaceHistory());
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void saveAll() {
        for (UUID uuid : cache.keySet()) {
            savePlayer(uuid);
        }
    }
}
