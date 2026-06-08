package online.racesmp.holorace.listeners;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.managers.LangManager;
import online.racesmp.holorace.managers.PlayerDataManager;
import online.racesmp.holorace.race.PlayerData;
import online.racesmp.holorace.race.Race;
import online.racesmp.holorace.utils.ItemUtils;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class PlayerListener implements Listener {

    private final HoloRace plugin;
    private final LangManager lang;
    private final PlayerDataManager pdm;

    public PlayerListener(HoloRace plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLangManager();
        this.pdm = plugin.getPlayerDataManager();
    }

    // ===================== Random Race Item - Chuột phải =====================
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR &&
                event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        if (!ItemUtils.isRandomRaceItem(item)) return;

        event.setCancelled(true);
        Player player = event.getPlayer();

        // Check cooldown (bỏ qua nếu OP)
        if (!player.hasPermission("holorace.cooldown.bypass")) {
            PlayerData data = pdm.getData(player.getUniqueId());
            long cooldownSec = plugin.getConfig().getLong("random-cooldown", 1800);
            long now = System.currentTimeMillis();
            long elapsed = (now - data.getLastRandomTime()) / 1000;
            if (elapsed < cooldownSec) {
                long remaining = cooldownSec - elapsed;
                player.sendMessage(lang.get("random-cooldown")
                        .replace("{time}", ItemUtils.formatTime(remaining)));
                return;
            }
        }

        // Random race
        Race newRace = plugin.getWeightManager().randomRace();
        if (newRace == null) {
            player.sendMessage(lang.get("no-races-available"));
            return;
        }

        // Folia: chạy trên entity scheduler
        player.getScheduler().run(plugin, scheduledTask -> {
            PlayerData data = pdm.getData(player.getUniqueId());
            String oldRaceId = data.getCurrentRace();

            // Ghi đè race cũ
            if (oldRaceId != null) {
                Race oldRace = plugin.getRaceManager().getRace(oldRaceId);
                String oldName = oldRace != null ? lang.color(oldRace.getName()) : oldRaceId;
                player.sendMessage(lang.get("random-replace")
                        .replace("{old}", oldName)
                        .replace("{new}", lang.color(newRace.getName())));
            } else {
                player.sendMessage(lang.get("random-success")
                        .replace("{race}", lang.color(newRace.getName())));
            }

            data.setCurrentRace(newRace.getId());
            data.addHistory(newRace.getId(), plugin.getConfig().getInt("max-history", 10));
            data.incrementRandoms();
            data.setLastRandomTime(System.currentTimeMillis());

            // Tiêu thụ 1 item
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                player.getInventory().setItemInMainHand(null);
            }

            // Apply race effects
            applyRaceEffects(player, newRace.getId());
            pdm.savePlayer(player.getUniqueId());
        }, null);
    }

    // ===================== GUI Click - chonrace =====================
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("gui.title", "&6&lChọn Chủng Tộc"));

        if (!event.getView().getTitle().equals(title)) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        ItemMeta meta = clicked.getItemMeta();
        NamespacedKey key = new NamespacedKey(plugin, "gui_race_id");
        if (!meta.getPersistentDataContainer().has(key, PersistentDataType.STRING)) return;

        String raceId = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        Race race = plugin.getRaceManager().getRace(raceId);
        if (race == null) return;

        // Check nếu race không randomable thì cần admin
        if (!plugin.getWeightManager().isRandomable(raceId) && !player.hasPermission("holorace.admin")) {
            player.sendMessage(lang.get("no-permission"));
            return;
        }

        player.closeInventory();

        // Folia safe
        player.getScheduler().run(plugin, scheduledTask -> {
            PlayerData data = pdm.getData(player.getUniqueId());
            data.setCurrentRace(raceId);
            pdm.savePlayer(player.getUniqueId());

            player.sendMessage(lang.get("chonrace-select")
                    .replace("{race}", lang.color(race.getName())));

            applyRaceEffects(player, raceId);
        }, null);
    }

    private void applyRaceEffects(Player player, String raceId) {
        // Xóa hết effect cũ trước
        removeAllRaceEffects(player);
        // Effect sẽ được apply bởi RaceEffectListener (tick-based)
        // Chỉ cần trigger lại bằng cách scheduler
        plugin.getServer().getGlobalRegionScheduler().run(plugin, t ->
                plugin.getServer().getPluginManager().callEvent(
                        new online.racesmp.holorace.listeners.RaceEffectListener.ApplyEffectEvent(player)
                )
        );
    }

    private void removeAllRaceEffects(Player player) {
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.RESISTANCE);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.STRENGTH);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.DOLPHINS_GRACE);
    }
}
