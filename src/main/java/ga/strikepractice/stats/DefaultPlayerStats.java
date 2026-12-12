package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.flatfile.PlayerDataFile;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class DefaultPlayerStats implements PlayerStats {
    public static boolean resettable = false;

    public static final String[] COOLDOWN_EVENTS = new String[] {"brackets", "sumo", "lms", "juggernaut", "koth"};

    private static final Map<UUID, DefaultPlayerStats> stats = new ConcurrentHashMap<>();

    private final Map<String, Long> playerCooldowns = new HashMap<>();

    private int kills;
    private int deaths;
    private int bracketsWins;
    private int partyVsPartyWins;
    private int lmsWins;
    private int rankedsLeft;
    private int unrankedsLeft;
    private int premiumMatches;
    private int sumoWins;
    private int juggernautWins;
    public boolean loaded;
    private UUID uuid;
    private long limitsUpdatedAt;

    private final PlayerStats.CachedStatistic<Integer> wins = new PlayerStats.CachedStatistic<Integer>(() ->
            StrikePractice.getInstance().getDatabaseManager().getQuerier()
            .countWins(this.uuid, (BattleKit) null)) {};

    private final PlayerStats.CachedStatistic<Integer> losses = new PlayerStats.CachedStatistic<Integer>(() ->
            StrikePractice.getInstance().getDatabaseManager().getQuerier().countLosses(this.uuid, null)) {};

    private final PlayerStats.CachedStatistic<Integer> winStreak = new PlayerStats.CachedStatistic<Integer>(() ->
            StrikePractice.getInstance().getDatabaseManager().getQuerier().countWinStreak(this.uuid, null)) {};

    private final Map<BattleKit, PlayerStats.CachedStatistic<Integer>> winsByKit =
            Collections.synchronizedMap(new HashMap<>(0));

    private final Map<BattleKit, PlayerStats.CachedStatistic<Integer>> lossesByKit =
            Collections.synchronizedMap(new HashMap<>(0));

    private final Map<BattleKit, PlayerStats.CachedStatistic<Integer>> winStreaksByKit =
            Collections.synchronizedMap(new HashMap<>(0));

    private Map<String, Integer> playerElos = new HashMap<>();

    private int lastSavedHash = 0;

    public DefaultPlayerStats(UUID uuid, boolean loadAsync) {
        this.uuid = uuid;
        stats.put(uuid, this);
        if (loadAsync) {
            Scheduler.runAsync(this::load);
        } else {
            this.load();
        }
    }

    public static Map<UUID, DefaultPlayerStats> getStats() {
        return stats;
    }

    public static DefaultPlayerStats getStats(UUID playerId, boolean createIfMissing) {
        return getStats(playerId, createIfMissing, true);
    }

    public static DefaultPlayerStats getStats(UUID playerId, boolean createIfMissing, boolean loadAsync) {
        DefaultPlayerStats cachedStats = stats.get(playerId);
        return cachedStats == null && createIfMissing ? new DefaultPlayerStats(playerId, loadAsync) : cachedStats;
    }

    public static DefaultPlayerStats getStats(UUID playerId) {
        return getStats(playerId, true);
    }

    @Deprecated
    public static HashMap<String, LinkedHashMap<String, Double>> getTop() {
        return new HashMap<>(getTopStats());
    }

    public static Map<String, LinkedHashMap<String, Double>> getTopStats() {
        return TopStatsCache.getTopStats();
    }

    private void load() {
        StrikePractice plugin = StrikePractice.getInstance();
        plugin.getDatabaseManager().loadStats(this);
        PlayerDataFile playerDataFile = new PlayerDataFile(plugin, this.uuid);
        YamlConfiguration config = playerDataFile.getConfig();
        this.limitsUpdatedAt = config.getLong("limits-updated");
        this.rankedsLeft = config.getInt("rankeds-left");
        this.unrankedsLeft = config.getInt("unrankeds-left");
        this.premiumMatches = config.getInt("premium-matches");
        for (String cooldown : config.getStringList("cooldowns")) {
            String[] parts = cooldown.split(":");
            if (parts.length == 2) {
                try {
                    long expiresAt = Long.parseLong(parts[1]);
                    this.playerCooldowns.put(parts[0], expiresAt);
                } catch (Exception ignored) {
                }
            }
        }
        this.checkMatchLimitUpdate(plugin.getConfiguration().getBoolean("limit-rankeds"),
                plugin.getConfiguration().getBoolean("limit-unrankeds"));
        this.loaded = true;
        this.updateWinsLosses();
        if (!plugin.getConfiguration().getBoolean("elo-is-global-elo")) {
            return;
        }

        Optional<BattleKit> matchingKit = plugin.kits.stream().filter(BattleKit::isElo).findFirst();
        if (!matchingKit.isPresent()) {
            return;
        }

        int elo = this.getElo(matchingKit.get());
        plugin.kits.forEach(kit -> {
            if (kit.isElo()) {
                this.getPlayerElos().put(Stats.eloColumn(kit), elo);
            }
        });
    }

    @Override
    public void checkMatchLimitUpdate(boolean limitRanked, boolean limitUnranked) {
        long dayMillis = 86400000L;
        if (!(System.currentTimeMillis() - this.limitsUpdatedAt > dayMillis)) {
            return;
        }

        Player player = Bukkit.getPlayer(this.getUUID());
        if (player != null) {
            this.calculateRankedsAndUnrankeds(player, limitRanked, limitUnranked);
        }
    }

    @Override
    public void checkAndResetNow() {
        Player player = Bukkit.getPlayer(this.getUUID());
        if (player != null) {
            this.calculateRankedsAndUnrankeds(player, true, true);
        }
    }

    private void calculateRankedsAndUnrankeds(Player player, boolean limitRanked, boolean limitUnranked) {
        int rankedsLeft = StrikePractice.getInstance().getConfiguration().getInt("rankeds-per-day");
        int unrankedsLeft = StrikePractice.getInstance().getConfiguration().getInt("unrankeds-per-day");
        if (player != null) {
            int rankedLimit = 0;
            int unrankedLimit = 0;
            for (PermissionAttachmentInfo permissionAttachmentInfo : player.getEffectivePermissions()) {
                if (permissionAttachmentInfo.getPermission().toLowerCase()
                        .startsWith("strikepractice.extrarankeds.")) {
                    try {
                        int rankedPermission = Integer.parseInt(permissionAttachmentInfo.getPermission()
                                .toLowerCase().replace("strikepractice.extrarankeds.", ""));
                        if (rankedPermission > rankedLimit) {
                            rankedLimit = rankedPermission;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                } else if (permissionAttachmentInfo.getPermission().toLowerCase()
                        .startsWith("strikepractice.extraunrankeds.")) {
                    try {
                        int unrankedPermission = Integer.parseInt(permissionAttachmentInfo.getPermission()
                                .toLowerCase().replace("strikepractice.extraunrankeds.", ""));
                        if (unrankedPermission > unrankedLimit) {
                            unrankedLimit = unrankedPermission;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            unrankedsLeft += unrankedLimit;
            rankedsLeft += rankedLimit;
        }
        this.limitsUpdatedAt = System.currentTimeMillis();
        if (rankedsLeft > this.rankedsLeft && limitRanked) {
            this.rankedsLeft = rankedsLeft;
        }
        if (unrankedsLeft > this.unrankedsLeft && limitUnranked) {
            this.unrankedsLeft = unrankedsLeft;
        }
    }

    @Override
    public int getRankedsLeft() {
        return this.rankedsLeft;
    }

    @Override
    public int getUnrankedsLeft() {
        return this.unrankedsLeft;
    }

    @Override
    public long getLimitsUpdated() {
        this.checkMatchLimitUpdate(true, true);
        return this.limitsUpdatedAt;
    }

    @Override
    public void setUnrankedsLeft(int unrankedsLeft) {
        this.unrankedsLeft = unrankedsLeft;
    }

    @Override
    public boolean removeRanked() {
        if (this.rankedsLeft > 0) {
            this.rankedsLeft--;
            return true;
        }
        return false;
    }

    @Override
    public boolean removeUnranked() {
        if (this.unrankedsLeft > 0) {
            this.unrankedsLeft--;
            return true;
        }
        return false;
    }

    @Override
    public int getKills() {
        return this.kills;
    }

    @Override
    public void setKills(int kills) {
        this.kills = kills;
        this.updateWinsLosses();
    }

    @Override
    public int getDeaths() {
        return this.deaths;
    }

    @Override
    public void setDeaths(int deaths) {
        this.deaths = deaths;
        this.updateWinsLosses();
    }

    @Override
    public int getBracketsWins() {
        return this.bracketsWins;
    }

    @Override
    public void setBracketsWins(int bracketsWins) {
        this.bracketsWins = bracketsWins;
    }

    @Override
    public int getPartyVsPartyWins() {
        return this.partyVsPartyWins;
    }

    @Override
    public void setPartyVsPartyWins(int partyVsPartyWins) {
        this.partyVsPartyWins = partyVsPartyWins;
    }

    @Override
    public int getLMSWins() {
        return this.lmsWins;
    }

    @Override
    public void setLmsWins(int lmsWins) {
        this.lmsWins = lmsWins;
    }

    @Override
    public int getGlobalElo() {
        int totalElo = 0;
        int count = 0;
        for (BattleKit kit : StrikePractice.getInstance().kits) {
            if (kit.isElo()) {
                int elo = this.getElo(kit);
                if (!resettable || elo != DatabaseManager.startingElo) {
                    totalElo += elo;
                    count++;
                }
            }
        }
        return count == 0 ? DatabaseManager.startingElo : totalElo / count;
    }

    @Override
    public int getPremiumMatches() {
        return this.premiumMatches;
    }

    @Override
    public void setPremiumMatches(int premiumMatches) {
        this.premiumMatches = premiumMatches;
    }

    @Deprecated
    @Override
    public HashMap<String, Integer> getElos() {
        return (HashMap<String, Integer>) this.playerElos;
    }

    @Override
    public Map<String, Integer> getPlayerElos() {
        return this.playerElos;
    }

    @Override
    public void setElos(HashMap<String, Integer> playerElos) {
        this.playerElos = playerElos;
    }

    @Override
    public void setPlayerElos(Map<String, Integer> playerElos) {
        this.playerElos = playerElos;
    }

    @Override
    public int getSumoWins() {
        return this.sumoWins;
    }

    @Override
    public void setSumoWins(int sumoWins) {
        this.sumoWins = sumoWins;
    }

    @Override
    public int getJuggernautWins() {
        return this.juggernautWins;
    }

    @Override
    public void setJuggernautWins(int juggernautWins) {
        this.juggernautWins = juggernautWins;
    }

    @Override
    public boolean isOnCooldown(String cooldownKey) {
        return this.playerCooldowns.containsKey(cooldownKey)
                && this.playerCooldowns.get(cooldownKey) > System.currentTimeMillis();
    }

    @Override
    public boolean isOnCooldown(String cooldownKey, boolean notifyPlayer) {
        boolean isOnCooldown = this.isOnCooldown(cooldownKey);
        if (isOnCooldown && notifyPlayer) {
            Player player = Bukkit.getPlayer(this.getUUID());
            if (player != null) {
                StrikePractice plugin = StrikePractice.getInstance();
                long remainingMillis = this.playerCooldowns.get(cooldownKey) - System.currentTimeMillis();
                plugin.sendMessage(player, "cooldown-message",
                        MapUtil.mapOf("<time>", this.formatMillis(remainingMillis)));
            }
        }
        return isOnCooldown;
    }

    @Override
    public String getCooldownString(String name) {
        if (this.isOnCooldown(name)) {
            Player player = Bukkit.getPlayer(this.getUUID());
            if (player != null) {
                long remainingMillis = this.playerCooldowns.get(name) - System.currentTimeMillis();
                return this.formatMillis(remainingMillis);
            }
        }
        return this.formatMillis(0L);
    }

    @Override
    public void putOnCooldown(String name, long duration) {
        this.playerCooldowns.put(name, duration);
    }

    @Override
    public int getElo(String kitName) {
        return this.playerElos.getOrDefault(Stats.eloColumn(kitName), DatabaseManager.startingElo);
    }

    @Override
    public int getElo(BattleKit kit) {
        return this.getElo(kit.getName());
    }

    @Override
    public UUID getUUID() {
        if (this.uuid == null) {
            for (Entry<UUID, DefaultPlayerStats> entry : stats.entrySet()) {
                if (entry.getValue().equals(this)) {
                    this.uuid = entry.getKey();
                }
            }
        }
        return this.uuid;
    }

    @Override
    public void save() {
        this.lastSavedHash = this.hashCode();
        UUID playerId = this.getUUID();
        this.checkMatchLimitUpdate(true, true);
        if (playerId == null) {
            Bukkit.getLogger().warning("Failed to save stats: uuid not found");
        } else {
            if (!this.loaded) {
                return;
            }

            StrikePractice plugin = StrikePractice.getInstance();
            plugin.getDatabaseManager().saveStats(this);
            PlayerDataFile playerDataFile = new PlayerDataFile(plugin, playerId);
            YamlConfiguration config = playerDataFile.getConfig();
            config.set("limits-updated", this.limitsUpdatedAt);
            config.set("rankeds-left", this.rankedsLeft);
            config.set("unrankeds-left", this.unrankedsLeft);
            config.set("premium-matches", this.premiumMatches);
            ArrayList<String> cooldowns = new ArrayList<>(this.playerCooldowns.size());
            for (Entry<String, Long> entry : this.playerCooldowns.entrySet()) {
                if (this.isOnCooldown(entry.getKey())) {
                    cooldowns.add(entry.getKey() + ":" + entry.getValue());
                }
            }
            config.set("cooldowns", cooldowns);
            playerDataFile.save();
            TopStatsCache.updatePlayerStats(this);
        }
    }

    @Override
    public boolean shouldSave() {
        return this.lastSavedHash == 0 || this.lastSavedHash != this.hashCode();
    }

    @Deprecated
    @Override
    public HashMap<String, Long> getCooldowns() {
        return (HashMap<String, Long>) this.playerCooldowns;
    }

    @Override
    public Map<String, Long> getPlayerCooldowns() {
        return this.playerCooldowns;
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getLosses() {
        return this.losses;
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getWins() {
        return this.wins;
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getWins(BattleKit kit) {
        return this.winsByKit.computeIfAbsent(kit, candidateKit ->
                new PlayerStats.CachedStatistic<Integer>(() -> StrikePractice.getInstance()
                .getDatabaseManager().getQuerier().countWins(this.uuid, candidateKit)) {});
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getLosses(BattleKit kit) {
        return this.lossesByKit.computeIfAbsent(kit, candidateKit ->
                new PlayerStats.CachedStatistic<Integer>(() -> StrikePractice.getInstance()
                .getDatabaseManager().getQuerier().countLosses(this.uuid, candidateKit)) {});
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getWinStreak() {
        return this.winStreak;
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getWinStreak(BattleKit kit) {
        return this.winStreaksByKit.computeIfAbsent(kit, candidateKit ->
                new PlayerStats.CachedStatistic<Integer>(() -> StrikePractice.getInstance()
                .getDatabaseManager().getQuerier().countWinStreak(this.uuid, candidateKit)) {});
    }

    @Override
    public void save(boolean async) {
        if (async) {
            Scheduler.runAsync(this::save);
        } else {
            this.save();
        }
    }

    @Override
    public void setRankedsLeft(int rankedsLeft) {
        this.rankedsLeft = rankedsLeft;
    }

    private String formatMillis(long millis) {
        return String.format("%02d:%02d:%02d", TimeUnit.MILLISECONDS.toHours(millis),
                TimeUnit.MILLISECONDS.toMinutes(millis)
                - TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(millis)),
                TimeUnit.MILLISECONDS.toSeconds(millis)
                - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis)));
    }

    private void updateWinsLosses() {
        Scheduler.runTaskLaterAsynchronously(() -> {
            this.getWins().requestUpdate(null, 0L);
            this.getLosses().requestUpdate(null, 0L);
            this.getWinStreak().requestUpdate(null, 0L);
            for (BattleKit kit : StrikePractice.getInstance().kits) {
                this.getWins(kit).requestUpdate(null, 0L);
                this.getLosses(kit).requestUpdate(null, 0L);
                this.getWinStreak(kit).requestUpdate(null, 0L);
            }
        },
        80L);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other != null && this.getClass() == other.getClass())) {
            return false;
        }

        DefaultPlayerStats stats = (DefaultPlayerStats) other;
        return this.kills == stats.kills && this.deaths == stats.deaths
                && this.bracketsWins == stats.bracketsWins && this.partyVsPartyWins == stats.partyVsPartyWins
                && this.lmsWins == stats.lmsWins && this.rankedsLeft == stats.rankedsLeft
                && this.unrankedsLeft == stats.unrankedsLeft && this.premiumMatches == stats.premiumMatches
                && this.loaded == stats.loaded && this.limitsUpdatedAt == stats.limitsUpdatedAt
                && this.playerCooldowns.equals(stats.playerCooldowns) && this.uuid.equals(stats.uuid)
                && this.sumoWins == stats.sumoWins && this.juggernautWins == stats.juggernautWins
                && this.playerElos.equals(stats.playerElos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.playerCooldowns, this.kills, this.deaths,
                this.bracketsWins, this.partyVsPartyWins, this.lmsWins, this.rankedsLeft,
                this.unrankedsLeft, this.premiumMatches, this.loaded, this.uuid, this.limitsUpdatedAt,
        this.playerElos, this.juggernautWins, this.sumoWins);
    }
}
