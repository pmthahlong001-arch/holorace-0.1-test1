package online.racesmp.holorace.managers;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.race.Race;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class WeightManager {

    private final HoloRace plugin;
    private final Map<String, Integer> weights = new HashMap<>();
    private File weightFile;

    public WeightManager(HoloRace plugin) {
        this.plugin = plugin;
    }

    public void load() {
        weights.clear();
        weightFile = new File(plugin.getDataFolder(), "weight.yml");
        if (!weightFile.exists()) {
            plugin.saveResource("weight.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(weightFile);
        if (config.getConfigurationSection("weights") != null) {
            for (String key : config.getConfigurationSection("weights").getKeys(false)) {
                weights.put(key, config.getInt("weights." + key, 0));
            }
        }
        plugin.getLogger().info("Đã load " + weights.size() + " race weight.");
    }

    /**
     * Random 1 race theo tỉ lệ. Chỉ random các race có trong weight.yml VÀ đã load trong RaceManager.
     */
    public Race randomRace() {
        List<String> pool = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : weights.entrySet()) {
            Race race = plugin.getRaceManager().getRace(entry.getKey());
            if (race == null) continue;
            int w = entry.getValue();
            for (int i = 0; i < w; i++) {
                pool.add(entry.getKey());
            }
        }
        if (pool.isEmpty()) return null;
        String picked = pool.get(new Random().nextInt(pool.size()));
        return plugin.getRaceManager().getRace(picked);
    }

    /**
     * Race có trong weight.yml không? Nếu không thì chỉ admin dùng được.
     */
    public boolean isRandomable(String raceId) {
        return weights.containsKey(raceId) && weights.get(raceId) > 0;
    }
}
