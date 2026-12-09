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

    public static final String[] COOLDOWN_EVENTS =
            new String[] {"brackets", "sumo", "lms", "juggernaut", "koth"};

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

    private final PlayerStats.CachedStatistic<Integer> wins =
            new PlayerStats.CachedStatistic<Integer>(
                    () ->
                            StrikePractice.getInstance()
                                    .getDatabaseManager()
                                    .getQuerier()
                                    .countWins(this.uuid, (BattleKit) null)) {};

    private final PlayerStats.CachedStatistic<Integer> losses =
            new PlayerStats.CachedStatistic<Integer>(
                    () ->
                            StrikePractice.getInstance()
                                    .getDatabaseManager()
                                    .getQuerier()
                                    .countLosses(this.uuid, null)) {};

    private final PlayerStats.CachedStatistic<Integer> winStreak =
            new PlayerStats.CachedStatistic<Integer>(
                    () ->
                            StrikePractice.getInstance()
                                    .getDatabaseManager()
                                    .getQuerier()
                                    .countWinStreak(this.uuid, null)) {};

    private final Map<BattleKit, PlayerStats.CachedStatistic<Integer>> winsByKit =
            Collections.synchronizedMap(new HashMap<>(0));

    private final Map<BattleKit, PlayerStats.CachedStatistic<Integer>> lossesByKit =
            Collections.synchronizedMap(new HashMap<>(0));

    private final Map<BattleKit, PlayerStats.CachedStatistic<Integer>> winStreaksByKit =
            Collections.synchronizedMap(new HashMap<>(0));

    private Map<String, Integer> playerElos = new HashMap<>();

    private int lastSavedHash = 0;

    public DefaultPlayerStats(UUID var1, boolean var2) {
        this.uuid = var1;
        stats.put(var1, this);
        if (var2) {
            Scheduler.runAsync(this::load);
        } else {
            this.load();
        }
    }

    public static Map<UUID, DefaultPlayerStats> getStats() {
        return stats;
    }

    public static DefaultPlayerStats getStats(UUID var0, boolean var1) {
        return getStats(var0, var1, true);
    }

    public static DefaultPlayerStats getStats(UUID var0, boolean var1, boolean var2) {
        DefaultPlayerStats var3 = stats.get(var0);
        return var3 == null && var1 ? new DefaultPlayerStats(var0, var2) : var3;
    }

    public static DefaultPlayerStats getStats(UUID var0) {
        return getStats(var0, true);
    }

    @Deprecated
    public static HashMap<String, LinkedHashMap<String, Double>> getTop() {
        return new HashMap<>(getTopStats());
    }

    public static Map<String, LinkedHashMap<String, Double>> getTopStats() {
        return TopStatsCache.getTopStats();
    }

    private void load() {
        StrikePractice var1 = StrikePractice.getInstance();
        var1.getDatabaseManager().loadStats(this);
        PlayerDataFile var2 = new PlayerDataFile(var1, this.uuid);
        YamlConfiguration var3 = var2.getConfig();
        this.limitsUpdatedAt = var3.getLong("limits-updated");
        this.rankedsLeft = var3.getInt("rankeds-left");
        this.unrankedsLeft = var3.getInt("unrankeds-left");
        this.premiumMatches = var3.getInt("premium-matches");
        for (String var5 : var3.getStringList("cooldowns")) {
            String[] var6 = var5.split(":");
            if (var6.length == 2) {
                try {
                    long var7 = Long.parseLong(var6[1]);
                    this.playerCooldowns.put(var6[0], var7);
                } catch (Exception var9) {
                }
            }
        }
        this.checkMatchLimitUpdate(
                var1.getConfiguration().getBoolean("limit-rankeds"),
                var1.getConfiguration().getBoolean("limit-unrankeds"));
        this.loaded = true;
        this.updateWinsLosses();
        if (var1.getConfiguration().getBoolean("elo-is-global-elo")) {
            Optional var10 = var1.kits.stream().filter(BattleKit::isElo).findFirst();
            if (var10.isPresent()) {
                int var11 = this.getElo((BattleKit) var10.get());
                var1.kits.forEach(
                        var2x -> {
                            if (var2x.isElo()) {
                                this.getPlayerElos().put(Stats.eloColumn(var2x), var11);
                            }
                        });
            }
        }
    }

    @Override
    public void checkMatchLimitUpdate(boolean var1, boolean var2) {
        long var3 = 86400000L;
        if (System.currentTimeMillis() - this.limitsUpdatedAt > var3) {
            Player var5 = Bukkit.getPlayer(this.getUUID());
            if (var5 != null) {
                this.calculateRankedsAndUnrankeds(var5, var1, var2);
            }
        }
    }

    @Override
    public void checkAndResetNow() {
        Player var1 = Bukkit.getPlayer(this.getUUID());
        if (var1 != null) {
            this.calculateRankedsAndUnrankeds(var1, true, true);
        }
    }

    private void calculateRankedsAndUnrankeds(Player var1, boolean var2, boolean var3) {
        int var4 = StrikePractice.getInstance().getConfiguration().getInt("rankeds-per-day");
        int var5 = StrikePractice.getInstance().getConfiguration().getInt("unrankeds-per-day");
        if (var1 != null) {
            int var6 = 0;
            int var7 = 0;
            for (PermissionAttachmentInfo var9 : var1.getEffectivePermissions()) {
                if (var9.getPermission().toLowerCase().startsWith("strikepractice.extrarankeds.")) {
                    try {
                        int var10 =
                                Integer.parseInt(
                                        var9.getPermission()
                                                .toLowerCase()
                                                .replace("strikepractice.extrarankeds.", ""));
                        if (var10 > var6) {
                            var6 = var10;
                        }
                    } catch (NumberFormatException var12) {
                    }
                } else if (var9.getPermission()
                        .toLowerCase()
                        .startsWith("strikepractice.extraunrankeds.")) {
                    try {
                        int var13 =
                                Integer.parseInt(
                                        var9.getPermission()
                                                .toLowerCase()
                                                .replace("strikepractice.extraunrankeds.", ""));
                        if (var13 > var7) {
                            var7 = var13;
                        }
                    } catch (NumberFormatException var11) {
                    }
                }
            }
            var5 += var7;
            var4 += var6;
        }
        this.limitsUpdatedAt = System.currentTimeMillis();
        if (var4 > this.rankedsLeft && var2) {
            this.rankedsLeft = var4;
        }
        if (var5 > this.unrankedsLeft && var3) {
            this.unrankedsLeft = var5;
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
    public void setUnrankedsLeft(int var1) {
        this.unrankedsLeft = var1;
    }

    @Override
    public boolean removeRanked() {
        if (this.rankedsLeft > 0) {
            this.rankedsLeft--;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean removeUnranked() {
        if (this.unrankedsLeft > 0) {
            this.unrankedsLeft--;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public int getKills() {
        return this.kills;
    }

    @Override
    public void setKills(int var1) {
        this.kills = var1;
        this.updateWinsLosses();
    }

    @Override
    public int getDeaths() {
        return this.deaths;
    }

    @Override
    public void setDeaths(int var1) {
        this.deaths = var1;
        this.updateWinsLosses();
    }

    @Override
    public int getBracketsWins() {
        return this.bracketsWins;
    }

    @Override
    public void setBracketsWins(int var1) {
        this.bracketsWins = var1;
    }

    @Override
    public int getPartyVsPartyWins() {
        return this.partyVsPartyWins;
    }

    @Override
    public void setPartyVsPartyWins(int var1) {
        this.partyVsPartyWins = var1;
    }

    @Override
    public int getLMSWins() {
        return this.lmsWins;
    }

    @Override
    public void setLmsWins(int var1) {
        this.lmsWins = var1;
    }

    @Override
    public int getGlobalElo() {
        int var1 = 0;
        int var2 = 0;
        for (BattleKit var4 : StrikePractice.getInstance().kits) {
            if (var4.isElo()) {
                int var5 = this.getElo(var4);
                if (!resettable || var5 != DatabaseManager.startingElo) {
                    var1 += var5;
                    var2++;
                }
            }
        }
        return var2 == 0 ? DatabaseManager.startingElo : var1 / var2;
    }

    @Override
    public int getPremiumMatches() {
        return this.premiumMatches;
    }

    @Override
    public void setPremiumMatches(int var1) {
        this.premiumMatches = var1;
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
    public void setElos(HashMap<String, Integer> var1) {
        this.playerElos = var1;
    }

    @Override
    public void setPlayerElos(Map<String, Integer> var1) {
        this.playerElos = var1;
    }

    @Override
    public int getSumoWins() {
        return this.sumoWins;
    }

    @Override
    public void setSumoWins(int var1) {
        this.sumoWins = var1;
    }

    @Override
    public int getJuggernautWins() {
        return this.juggernautWins;
    }

    @Override
    public void setJuggernautWins(int var1) {
        this.juggernautWins = var1;
    }

    @Override
    public boolean isOnCooldown(String var1) {
        return this.playerCooldowns.containsKey(var1)
                && this.playerCooldowns.get(var1) > System.currentTimeMillis();
    }

    @Override
    public boolean isOnCooldown(String var1, boolean var2) {
        boolean var3 = this.isOnCooldown(var1);
        if (var3 && var2) {
            Player var4 = Bukkit.getPlayer(this.getUUID());
            if (var4 != null) {
                StrikePractice var5 = StrikePractice.getInstance();
                long var6 = this.playerCooldowns.get(var1) - System.currentTimeMillis();
                var5.sendMessage(
                        var4, "cooldown-message", MapUtil.mapOf("<time>", this.formatMillis(var6)));
            }
        }
        return var3;
    }

    @Override
    public String getCooldownString(String var1) {
        if (this.isOnCooldown(var1)) {
            Player var2 = Bukkit.getPlayer(this.getUUID());
            if (var2 != null) {
                long var3 = this.playerCooldowns.get(var1) - System.currentTimeMillis();
                return this.formatMillis(var3);
            }
        }
        return this.formatMillis(0L);
    }

    @Override
    public void putOnCooldown(String var1, long var2) {
        this.playerCooldowns.put(var1, var2);
    }

    @Override
    public int getElo(String var1) {
        return this.playerElos.getOrDefault(Stats.eloColumn(var1), DatabaseManager.startingElo);
    }

    @Override
    public int getElo(BattleKit var1) {
        return this.getElo(var1.getName());
    }

    @Override
    public UUID getUUID() {
        if (this.uuid == null) {
            for (Entry var2 : stats.entrySet()) {
                if (((DefaultPlayerStats) var2.getValue()).equals(this)) {
                    this.uuid = (UUID) var2.getKey();
                }
            }
        }
        return this.uuid;
    }

    @Override
    public void save() {
        this.lastSavedHash = this.hashCode();
        UUID var1 = this.getUUID();
        this.checkMatchLimitUpdate(true, true);
        if (var1 == null) {
            Bukkit.getLogger().warning("Failed to save stats: uuid not found");
        } else {
            if (this.loaded) {
                StrikePractice var2 = StrikePractice.getInstance();
                var2.getDatabaseManager().saveStats(this);
                PlayerDataFile var3 = new PlayerDataFile(var2, var1);
                YamlConfiguration var4 = var3.getConfig();
                var4.set("limits-updated", this.limitsUpdatedAt);
                var4.set("rankeds-left", this.rankedsLeft);
                var4.set("unrankeds-left", this.unrankedsLeft);
                var4.set("premium-matches", this.premiumMatches);
                ArrayList var5 = new ArrayList(this.playerCooldowns.size());
                for (Entry var7 : this.playerCooldowns.entrySet()) {
                    if (this.isOnCooldown((String) var7.getKey())) {
                        var5.add((String) var7.getKey() + ":" + var7.getValue());
                    }
                }
                var4.set("cooldowns", var5);
                var3.save();
                TopStatsCache.updatePlayerStats(this);
            }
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
    public PlayerStats.CachedStatistic<Integer> getWins(BattleKit var1) {
        return this.winsByKit.computeIfAbsent(
                var1,
                var1x ->
                        new PlayerStats.CachedStatistic<Integer>(
                                () ->
                                        StrikePractice.getInstance()
                                                .getDatabaseManager()
                                                .getQuerier()
                                                .countWins(this.uuid, var1x)) {});
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getLosses(BattleKit var1) {
        return this.lossesByKit.computeIfAbsent(
                var1,
                var1x ->
                        new PlayerStats.CachedStatistic<Integer>(
                                () ->
                                        StrikePractice.getInstance()
                                                .getDatabaseManager()
                                                .getQuerier()
                                                .countLosses(this.uuid, var1x)) {});
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getWinStreak() {
        return this.winStreak;
    }

    @Override
    public PlayerStats.CachedStatistic<Integer> getWinStreak(BattleKit var1) {
        return this.winStreaksByKit.computeIfAbsent(
                var1,
                var1x ->
                        new PlayerStats.CachedStatistic<Integer>(
                                () ->
                                        StrikePractice.getInstance()
                                                .getDatabaseManager()
                                                .getQuerier()
                                                .countWinStreak(this.uuid, var1x)) {});
    }

    @Override
    public void save(boolean var1) {
        if (var1) {
            Scheduler.runAsync(this::save);
        } else {
            this.save();
        }
    }

    @Override
    public void setRankedsLeft(int var1) {
        this.rankedsLeft = var1;
    }

    private String formatMillis(long var1) {
        return String.format(
                "%02d:%02d:%02d",
                TimeUnit.MILLISECONDS.toHours(var1),
                TimeUnit.MILLISECONDS.toMinutes(var1)
                        - TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(var1)),
                TimeUnit.MILLISECONDS.toSeconds(var1)
                        - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(var1)));
    }

    private void updateWinsLosses() {
        Scheduler.runTaskLaterAsynchronously(
                () -> {
                    this.getWins().requestUpdate(null, 0L);
                    this.getLosses().requestUpdate(null, 0L);
                    this.getWinStreak().requestUpdate(null, 0L);
                    for (BattleKit var2 : StrikePractice.getInstance().kits) {
                        this.getWins(var2).requestUpdate(null, 0L);
                        this.getLosses(var2).requestUpdate(null, 0L);
                        this.getWinStreak(var2).requestUpdate(null, 0L);
                    }
                },
                80L);
    }

    @Override
    public boolean equals(Object var1) {
        if (this == var1) {
            return true;
        } else if (var1 != null && this.getClass() == var1.getClass()) {
            DefaultPlayerStats var2 = (DefaultPlayerStats) var1;
            return this.kills == var2.kills
                    && this.deaths == var2.deaths
                    && this.bracketsWins == var2.bracketsWins
                    && this.partyVsPartyWins == var2.partyVsPartyWins
                    && this.lmsWins == var2.lmsWins
                    && this.rankedsLeft == var2.rankedsLeft
                    && this.unrankedsLeft == var2.unrankedsLeft
                    && this.premiumMatches == var2.premiumMatches
                    && this.loaded == var2.loaded
                    && this.limitsUpdatedAt == var2.limitsUpdatedAt
                    && this.playerCooldowns.equals(var2.playerCooldowns)
                    && this.uuid.equals(var2.uuid)
                    && this.sumoWins == var2.sumoWins
                    && this.juggernautWins == var2.juggernautWins
                    && this.playerElos.equals(var2.playerElos);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                this.playerCooldowns,
                this.kills,
                this.deaths,
                this.bracketsWins,
                this.partyVsPartyWins,
                this.lmsWins,
                this.rankedsLeft,
                this.unrankedsLeft,
                this.premiumMatches,
                this.loaded,
                this.uuid,
                this.limitsUpdatedAt,
                this.playerElos,
                this.juggernautWins,
                this.sumoWins);
    }
}
