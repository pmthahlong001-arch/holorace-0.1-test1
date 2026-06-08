package online.racesmp.holorace.managers;

import online.racesmp.holorace.HoloRace;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class LangManager {

    private final HoloRace plugin;
    private FileConfiguration lang;

    public LangManager(HoloRace plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File langFile = new File(plugin.getDataFolder(), "lang.yml");
        if (!langFile.exists()) plugin.saveResource("lang.yml", false);
        lang = YamlConfiguration.loadConfiguration(langFile);
    }

    public String get(String key) {
        String prefix = plugin.getConfig().getString("prefix", "&8[&6HoloRace&8] &r");
        String msg = lang.getString("messages." + key, "&cMissing lang key: " + key);
        return color(prefix + msg);
    }

    public String getRaw(String key) {
        return color(lang.getString("messages." + key, "&cMissing lang key: " + key));
    }

    public String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
