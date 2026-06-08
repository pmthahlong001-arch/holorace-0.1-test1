package online.racesmp.holorace.commands;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.managers.LangManager;
import online.racesmp.holorace.managers.PlayerDataManager;
import online.racesmp.holorace.race.PlayerData;
import online.racesmp.holorace.race.Race;
import online.racesmp.holorace.utils.ItemUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.List;

public class HoloRaceCommand implements CommandExecutor {

    private final HoloRace plugin;
    private final LangManager lang;
    private final PlayerDataManager pdm;

    public HoloRaceCommand(HoloRace plugin) {
        this.plugin = plugin;
        this.lang = plugin.getLangManager();
        this.pdm = plugin.getPlayerDataManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            showHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help" -> showHelp(sender);
            case "check" -> cmdCheck(sender, args);
            case "give" -> cmdGive(sender, args);
            case "resetrace" -> cmdResetRace(sender, args);
            case "chonrace" -> cmdChonRace(sender, args);
            default -> showHelp(sender);
        }
        return true;
    }

    // ===================== /holorace help =====================
    private void showHelp(CommandSender sender) {
        sender.sendMessage(lang.getRaw("help-header"));
        sender.sendMessage(lang.getRaw("help-check"));
        if (sender.hasPermission("holorace.give"))
            sender.sendMessage(lang.getRaw("help-give"));
        if (sender.hasPermission("holorace.resetrace"))
            sender.sendMessage(lang.getRaw("help-resetrace"));
        if (sender.hasPermission("holorace.chonrace"))
            sender.sendMessage(lang.getRaw("help-chonrace"));
        sender.sendMessage(lang.getRaw("help-footer"));
    }

    // ===================== /holorace check =====================
    private void cmdCheck(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(lang.get("player-only"));
            return;
        }

        PlayerData data = pdm.getData(player.getUniqueId());
        int maxHistory = plugin.getConfig().getInt("max-history", 10);

        player.sendMessage(lang.getRaw("check-header"));

        // Race hiện tại
        if (data.getCurrentRace() != null) {
            Race race = plugin.getRaceManager().getRace(data.getCurrentRace());
            String raceName = race != null ? race.getName() : data.getCurrentRace();
            player.sendMessage(lang.getRaw("check-current")
                    .replace("{race}", lang.color(raceName)));
        } else {
            player.sendMessage(lang.getRaw("check-no-race"));
        }

        // Số lần random
        player.sendMessage(lang.getRaw("check-random-count")
                .replace("{count}", String.valueOf(data.getTotalRandoms())));

        // Lịch sử
        player.sendMessage(lang.getRaw("check-history-header"));
        List<String> history = data.getRaceHistory();
        if (history.isEmpty()) {
            player.sendMessage(lang.getRaw("check-history-empty"));
        } else {
            for (int i = 0; i < history.size(); i++) {
                Race r = plugin.getRaceManager().getRace(history.get(i));
                String name = r != null ? lang.color(r.getName()) : history.get(i);
                player.sendMessage(lang.getRaw("check-history-entry")
                        .replace("{index}", String.valueOf(i + 1))
                        .replace("{race}", name));
            }
        }
        player.sendMessage(lang.getRaw("check-footer"));
    }

    // ===================== /holorace give <name> <amount> =====================
    private void cmdGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("holorace.give")) {
            sender.sendMessage(lang.get("no-permission"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(lang.color("&cCách dùng: /holorace give <tên> <số lượng>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(lang.get("player-not-found").replace("{player}", args[1]));
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
            if (amount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            sender.sendMessage(lang.get("invalid-amount"));
            return;
        }

        ItemStack item = ItemUtils.createRandomRaceItem(amount);
        target.getInventory().addItem(item);

        sender.sendMessage(lang.get("give-success-sender")
                .replace("{amount}", String.valueOf(amount))
                .replace("{player}", target.getName()));
        target.sendMessage(lang.get("give-success-receiver")
                .replace("{amount}", String.valueOf(amount)));
    }

    // ===================== /holorace resetrace <name> =====================
    private void cmdResetRace(CommandSender sender, String[] args) {
        if (!sender.hasPermission("holorace.resetrace")) {
            sender.sendMessage(lang.get("no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(lang.color("&cCách dùng: /holorace resetrace <tên>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(lang.get("player-not-found").replace("{player}", args[1]));
            return;
        }

        PlayerData data = pdm.getData(target.getUniqueId());
        data.resetRace();
        pdm.savePlayer(target.getUniqueId());

        // Remove race effects
        plugin.getServer().getGlobalRegionScheduler().run(plugin, scheduledTask ->
                removeAllRaceEffects(target));

        sender.sendMessage(lang.get("reset-success-sender").replace("{player}", target.getName()));
        target.sendMessage(lang.get("reset-success-receiver"));
    }

    // ===================== /holorace chonrace =====================
    private void cmdChonRace(CommandSender sender, String[] args) {
        if (!sender.hasPermission("holorace.chonrace")) {
            sender.sendMessage(lang.get("no-permission"));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(lang.get("player-only"));
            return;
        }

        Collection<Race> allRaces = plugin.getRaceManager().getAllRaces();
        if (allRaces.isEmpty()) {
            player.sendMessage(lang.get("chonrace-no-races"));
            return;
        }

        // Mở GUI - chạy trên entity scheduler (Folia safe)
        player.getScheduler().run(plugin, scheduledTask ->
                new online.racesmp.holorace.utils.RaceGUI(plugin).open(player), null);
    }

    private void removeAllRaceEffects(Player player) {
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.RESISTANCE);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.STRENGTH);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.SPEED);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS);
        player.removePotionEffect(org.bukkit.potion.PotionEffectType.DOLPHINS_GRACE);
    }
}
