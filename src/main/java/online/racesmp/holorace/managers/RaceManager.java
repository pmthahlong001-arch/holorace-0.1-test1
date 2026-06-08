package online.racesmp.holorace.managers;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.race.Race;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class RaceManager {

    private final HoloRace plugin;
    private final Map<String, Race> races = new LinkedHashMap<>();
    private File racesFolder;

    public RaceManager(HoloRace plugin) {
        this.plugin = plugin;
    }

    public void loadRaces() {
        races.clear();
        racesFolder = new File(plugin.getDataFolder(), "races");
        if (!racesFolder.exists()) {
            racesFolder.mkdirs();
            // Copy default races
            plugin.saveResource("races/toc-nguoi.yml", false);
            plugin.saveResource("races/toc-ca.yml", false);
            plugin.saveResource("races/toc-quy.yml", false);
            plugin.saveResource("races/toc-khong-lo.yml", false);
        }

        File[] files = racesFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            String id = file.getName().replace(".yml", "");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            Race race = new Race(id, config);
            races.put(id, race);
            plugin.getLogger().info("Đã load race: " + id + " -> " + race.getName());
        }

        plugin.getLogger().info("Tổng cộng " + races.size() + " race đã được load!");
    }

    public Race getRace(String id) { return races.get(id); }
    public Collection<Race> getAllRaces() { return races.values(); }
    public Map<String, Race> getRaceMap() { return races; }
    public boolean hasRace(String id) { return races.containsKey(id); }
}
