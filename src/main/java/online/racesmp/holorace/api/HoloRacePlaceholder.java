package online.racesmp.holorace.api;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.race.PlayerData;
import online.racesmp.holorace.race.Race;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class HoloRacePlaceholder extends PlaceholderExpansion {

    private final HoloRace plugin;

    public HoloRacePlaceholder(HoloRace plugin) {
        this.plugin = plugin;
    }

    @Override public @NotNull String getIdentifier() { return "holorace"; }
    @Override public @NotNull String getAuthor() { return "RaceSMP"; }
    @Override public @NotNull String getVersion() { return "0.1"; }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        PlayerData data = plugin.getPlayerDataManager().getData(player.getUniqueId());

        switch (params.toLowerCase()) {
            case "namerace" -> {
                // %holorace_namerace% - tên race hiển thị (có màu)
                String raceId = data.getCurrentRace();
                if (raceId == null) return ChatColor.GRAY + "Không có";
                Race race = plugin.getRaceManager().getRace(raceId);
                if (race == null) return raceId;
                return ChatColor.translateAlternateColorCodes('&', race.getName());
            }
            case "raceid" -> {
                // %holorace_raceid% - ID thuần
                return data.getCurrentRace() != null ? data.getCurrentRace() : "none";
            }
            case "totalrandoms" -> {
                // %holorace_totalrandoms% - tổng số lần random
                return String.valueOf(data.getTotalRandoms());
            }
        }
        return null;
    }
}
