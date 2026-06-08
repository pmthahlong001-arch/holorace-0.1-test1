package online.racesmp.holorace.race;

import org.bukkit.configuration.file.FileConfiguration;
import java.util.List;

public class Race {

    private final String id;
    private final String name;
    private final String nameApi; // tên raw cho API
    private final List<String> description;
    private final String icon;
    private final String color;

    public Race(String id, FileConfiguration config) {
        this.id = id;
        this.name = config.getString("name", "&fUnknown Race");
        this.nameApi = config.getString("name", "Unknown");
        this.description = config.getStringList("description");
        this.icon = config.getString("icon", "PAPER");
        this.color = config.getString("color", "FFFFFF");
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getNameApi() { return nameApi; }
    public List<String> getDescription() { return description; }
    public String getIcon() { return icon; }
    public String getColor() { return color; }
}
