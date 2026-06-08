package online.racesmp.holorace.utils;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.race.PlayerData;
import online.racesmp.holorace.race.Race;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class RaceGUI {

    private final HoloRace plugin;

    public RaceGUI(HoloRace plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        int rows = plugin.getConfig().getInt("gui.rows", 6);
        String title = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("gui.title", "&6&lChọn Chủng Tộc"));

        Inventory inv = Bukkit.createInventory(null, rows * 9, title);

        // Fill background
        String fillMat = plugin.getConfig().getString("gui.fill-item", "BLACK_STAINED_GLASS_PANE");
        ItemStack filler = new ItemStack(Material.matchMaterial(fillMat) != null
                ? Material.matchMaterial(fillMat) : Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.setDisplayName(" ");
        filler.setItemMeta(fillerMeta);

        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler);

        // Add race items
        Collection<Race> races = plugin.getRaceManager().getAllRaces();
        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());

        int slot = 10;
        for (Race race : races) {
            // Check if race is randomable (non-randomable = admin only)
            boolean randomable = plugin.getWeightManager().isRandomable(race.getId());
            if (!randomable && !player.hasPermission("holorace.admin")) continue;

            Material mat = Material.matchMaterial(race.getIcon());
            if (mat == null) mat = Material.PAPER;
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();

            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', race.getName()));

            List<String> lore = new ArrayList<>();
            for (String l : race.getDescription()) {
                lore.add(ChatColor.translateAlternateColorCodes('&', l));
            }
            lore.add("");

            // Đánh dấu race hiện tại
            if (race.getId().equals(data.getCurrentRace())) {
                lore.add(ChatColor.GREEN + "✔ Race hiện tại của bạn");
            } else {
                lore.add(ChatColor.YELLOW + "▶ Click để chọn tộc này");
            }

            if (!randomable) {
                lore.add(ChatColor.RED + "[Chỉ Admin]");
            }

            meta.setLore(lore);
            // Tag race ID vào item để nhận khi click
            meta.getPersistentDataContainer().set(
                    new org.bukkit.NamespacedKey(plugin, "gui_race_id"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    race.getId()
            );
            item.setItemMeta(meta);

            inv.setItem(slot, item);
            slot++;
            if (slot % 9 == 8) slot += 2; // skip borders
            if (slot >= inv.getSize() - 9) break;
        }

        player.openInventory(inv);
    }
}
