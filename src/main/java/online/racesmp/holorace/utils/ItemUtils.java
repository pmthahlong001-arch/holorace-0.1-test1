package online.racesmp.holorace.utils;

import online.racesmp.holorace.HoloRace;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ItemUtils {

    public static final NamespacedKey RANDOM_RACE_KEY = new NamespacedKey(HoloRace.getInstance(), "random_race_item");

    public static ItemStack createRandomRaceItem(int amount) {
        HoloRace plugin = HoloRace.getInstance();

        ItemStack item = new ItemStack(Material.NETHER_STAR, amount);
        ItemMeta meta = item.getItemMeta();

        // Tên item từ lang.yml
        String name = plugin.getLangManager().getRaw("item-random-name");
        meta.setDisplayName(name);

        // Lore từ lang.yml
        List<String> lore = new ArrayList<>();
        for (String l : getLoreFromLang(plugin)) {
            lore.add(ChatColor.translateAlternateColorCodes('&', l));
        }
        meta.setLore(lore);

        // Không thể đặt, không hiện attributes
        meta.addItemFlags(
                ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_ENCHANTS,
                ItemFlag.HIDE_UNBREAKABLE,
                ItemFlag.HIDE_ADDITIONAL_TOOLTIP
        );
        meta.setUnbreakable(true);

        // Tag nhận diện item
        meta.getPersistentDataContainer().set(RANDOM_RACE_KEY, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    private static List<String> getLoreFromLang(HoloRace plugin) {
        try {
            File langFile = new File(plugin.getDataFolder(), "lang.yml");
            YamlConfiguration lc = YamlConfiguration.loadConfiguration(langFile);
            List<String> lore = lc.getStringList("messages.item-random-lore");
            if (!lore.isEmpty()) return lore;
        } catch (Exception ignored) {}
        return List.of("&7Chuột phải để random chủng tộc", "&7Cooldown: &e30 phút");
    }

    public static boolean isRandomRaceItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(RANDOM_RACE_KEY, PersistentDataType.BYTE);
    }

    public static String formatTime(long seconds) {
        long mins = seconds / 60;
        long secs = seconds % 60;
        if (mins > 0) return mins + " phút " + (secs > 0 ? secs + " giây" : "");
        return secs + " giây";
    }
}
