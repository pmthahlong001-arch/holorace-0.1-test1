package online.racesmp.holorace.listeners;

import online.racesmp.holorace.HoloRace;
import online.racesmp.holorace.managers.PlayerDataManager;
import online.racesmp.holorace.race.PlayerData;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RaceEffectListener implements Listener {

    private final HoloRace plugin;
    private final PlayerDataManager pdm;

    // Đếm crit hit của tộc Quỷ: UUID -> số crit
    private final Map<UUID, Integer> critCounter = new HashMap<>();
    // Cooldown adrenaline tộc Người: UUID -> timestamp ms
    private final Map<UUID, Long> adrenalineCooldown = new HashMap<>();
    // Tộc Người: đang trong adrenaline
    private final Map<UUID, Boolean> adrenalineActive = new HashMap<>();

    private static final int EFFECT_DURATION = 300; // 15 giây tick (đủ lâu để vĩnh viễn cảm giác)
    private static final int PASSIVE_DURATION = 60;  // 3 giây, refresh mỗi 2s

    public RaceEffectListener(HoloRace plugin) {
        this.plugin = plugin;
        this.pdm = plugin.getPlayerDataManager();

        // Folia: dùng GlobalRegionScheduler để tick passive effects mỗi 40 tick (2 giây)
        plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                applyPassiveEffects(player);
            }
        }, 40L, 40L);
    }

    // ===================== Custom Event để trigger apply effects =====================
    public static class ApplyEffectEvent extends org.bukkit.event.Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final Player player;
        public ApplyEffectEvent(Player player) { this.player = player; }
        public Player getPlayer() { return player; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }

    @EventHandler
    public void onApplyEffect(ApplyEffectEvent event) {
        applyPassiveEffects(event.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Folia safe: delay 1 tick
        event.getPlayer().getScheduler().runDelayed(plugin, t ->
                applyPassiveEffects(event.getPlayer()), null, 20L);
    }

    // ===================== Passive Effects =====================
    private void applyPassiveEffects(Player player) {
        PlayerData data = pdm.getData(player.getUniqueId());
        String race = data.getCurrentRace();
        if (race == null) return;

        // Folia: effects phải chạy trên region của entity
        player.getScheduler().run(plugin, t -> {
            switch (race) {
                case "toc-nguoi" -> applyTocNguoi(player, data);
                case "toc-ca" -> applyTocCa(player);
                case "toc-quy" -> applyTocQuy(player);
                case "toc-khong-lo" -> applyTocKhongLo(player);
            }
        }, null);
    }

    // ====== TỘC NGƯỜI ======
    // Passive: Adrenaline khi <50% máu -> Strength 3 (5s) + Speed 3 (10s), cooldown 2 phút
    private void applyTocNguoi(Player player, PlayerData data) {
        double maxHp = player.getMaxHealth();
        double hp = player.getHealth();
        boolean lowHp = hp <= maxHp * 0.5;

        if (lowHp && !isAdrenalineActive(player)) {
            long cooldown = 120_000L; // 2 phút ms
            long last = adrenalineCooldown.getOrDefault(player.getUniqueId(), 0L);
            if (System.currentTimeMillis() - last >= cooldown) {
                // Kích hoạt Adrenaline
                addEffect(player, PotionEffectType.STRENGTH, 5 * 20, 2); // Strength III, 5s
                addEffect(player, PotionEffectType.SPEED, 10 * 20, 2);   // Speed III, 10s
                adrenalineCooldown.put(player.getUniqueId(), System.currentTimeMillis());
                adrenalineActive.put(player.getUniqueId(), true);

                player.sendMessage(ChatColor.RED + "⚡ " + ChatColor.GOLD + "Adrenaline kích hoạt!");

                // Reset flag sau 10 giây
                player.getScheduler().runDelayed(plugin, tt -> {
                    adrenalineActive.put(player.getUniqueId(), false);
                }, null, 200L);
            }
        }
    }

    private boolean isAdrenalineActive(Player player) {
        return adrenalineActive.getOrDefault(player.getUniqueId(), false);
    }

    // ====== TỘC CÁ ======
    // Trên cạn: Resistance I vĩnh viễn
    // Dưới nước: Dolphin's Grace II + Strength II + Speed II vĩnh viễn
    private void applyTocCa(Player player) {
        boolean inWater = player.isInWater();
        if (inWater) {
            addEffect(player, PotionEffectType.DOLPHINS_GRACE, PASSIVE_DURATION, 1); // Dolphin's Grace II
            addEffect(player, PotionEffectType.STRENGTH, PASSIVE_DURATION, 1);       // Strength II
            addEffect(player, PotionEffectType.SPEED, PASSIVE_DURATION, 1);          // Speed II
            // Xóa resistance khi dưới nước (tuỳ chọn, theo logic "mất khi lên cạn")
        } else {
            addEffect(player, PotionEffectType.RESISTANCE, PASSIVE_DURATION, 0);     // Resistance I
            // Xóa hiệu ứng nước
            player.removePotionEffect(PotionEffectType.DOLPHINS_GRACE);
            // Strength và Speed do nước cũng tự hết sau PASSIVE_DURATION nếu không refresh
        }
    }

    // ====== TỘC QUỶ ======
    // Ban đêm: Speed II vĩnh viễn (crit được xử lý ở onDamage)
    private void applyTocQuy(Player player) {
        World world = player.getWorld();
        long time = world.getTime();
        boolean isNight = time >= 13000 && time <= 23000;

        if (isNight) {
            addEffect(player, PotionEffectType.SPEED, PASSIVE_DURATION, 1); // Speed II
        } else {
            // Ban ngày xóa speed nếu đang có (chỉ xóa nếu do race tộc quỷ)
            // Để tránh xóa effect khác, kiểm tra amplifier = 1
            PotionEffect speed = player.getPotionEffect(PotionEffectType.SPEED);
            if (speed != null && speed.getAmplifier() == 1) {
                player.removePotionEffect(PotionEffectType.SPEED);
            }
        }
    }

    // ====== TỘC KHỔNG LỒ ======
    // Slowness I + Strength II vĩnh viễn, scale to +25%
    private void applyTocKhongLo(Player player) {
        addEffect(player, PotionEffectType.SLOWNESS, PASSIVE_DURATION, 0);  // Slowness I
        addEffect(player, PotionEffectType.STRENGTH, PASSIVE_DURATION, 1);  // Strength II
        // Scale +25% dùng Attribute.SCALE (Paper/Folia 1.21.4)
        setScale(player, 1.25);
    }

    // ===================== Combat Events =====================
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof Player victim)) return;

        PlayerData data = pdm.getData(attacker.getUniqueId());
        if (!"toc-quy".equals(data.getCurrentRace())) return;

        // Kiểm tra crit hit (player đang rơi, không đứng trên đất, không dưới nước)
        boolean isCrit = !attacker.isOnGround()
                && attacker.getFallDistance() > 0
                && !attacker.isInWater();

        if (!isCrit) return;

        // Đếm crit
        int crits = critCounter.getOrDefault(attacker.getUniqueId(), 0) + 1;
        critCounter.put(attacker.getUniqueId(), crits);

        // Mỗi 10 crit -> hút 30% máu
        if (crits >= 10) {
            critCounter.put(attacker.getUniqueId(), 0);

            double victimHp = victim.getHealth();
            double drain = victimHp * 0.30;
            double newAttackerHp = Math.min(attacker.getMaxHealth(), attacker.getHealth() + drain);

            attacker.getScheduler().run(plugin, t -> {
                attacker.setHealth(newAttackerHp);
                attacker.sendMessage(ChatColor.DARK_RED + "🩸 " + ChatColor.RED +
                        "Hút máu! +" + String.format("%.1f", drain) + " HP");
            }, null);
        }
    }

    // ===================== Khi thay đổi race: reset scale =====================
    public static void resetScale(Player player) {
        setScale(player, 1.0);
    }

    private static void setScale(Player player, double scale) {
        AttributeInstance attr = player.getAttribute(Attribute.SCALE);
        if (attr != null) attr.setBaseValue(scale);
    }

    // Helper: add effect không ambient, không particle spam
    private void addEffect(Player player, PotionEffectType type, int duration, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, duration, amplifier, true, false, true));
    }
}
