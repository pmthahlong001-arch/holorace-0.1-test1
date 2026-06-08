package online.racesmp.holorace.race;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    private String currentRace; // null = chưa có race
    private final List<String> raceHistory = new ArrayList<>(); // lịch sử random
    private int totalRandoms = 0; // tổng số lần đã random
    private long lastRandomTime = 0L; // timestamp ms

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() { return uuid; }

    public String getCurrentRace() { return currentRace; }
    public void setCurrentRace(String raceId) { this.currentRace = raceId; }

    public List<String> getRaceHistory() { return raceHistory; }

    public void addHistory(String raceId, int maxHistory) {
        raceHistory.add(0, raceId); // thêm vào đầu
        while (raceHistory.size() > maxHistory) {
            raceHistory.remove(raceHistory.size() - 1);
        }
    }

    public int getTotalRandoms() { return totalRandoms; }
    public void incrementRandoms() { totalRandoms++; }

    public long getLastRandomTime() { return lastRandomTime; }
    public void setLastRandomTime(long time) { this.lastRandomTime = time; }

    public void resetRace() {
        this.currentRace = null;
    }
}
