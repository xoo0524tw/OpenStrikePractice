package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

@APIClass
public interface PlayerStats {

    void checkMatchLimitUpdate(boolean var1, boolean var2);

    void checkAndResetNow();

    int getRankedsLeft();

    int getUnrankedsLeft();

    long getLimitsUpdated();

    void setRankedsLeft(int var1);

    void setUnrankedsLeft(int var1);

    boolean removeRanked();

    boolean removeUnranked();

    int getKills();

    void setKills(int var1);

    int getDeaths();

    void setDeaths(int var1);

    int getBracketsWins();

    void setBracketsWins(int var1);

    int getPartyVsPartyWins();

    void setPartyVsPartyWins(int var1);

    int getLMSWins();

    void setLmsWins(int var1);

    int getGlobalElo();

    int getPremiumMatches();

    void setPremiumMatches(int var1);

    @Deprecated
    default HashMap<String, Integer> getElos() {
        Map var1 = this.getPlayerElos();
        return (HashMap<String, Integer>) var1;
    }

    Map<String, Integer> getPlayerElos();

    @Deprecated
    default void setElos(HashMap<String, Integer> var1) {
        this.setPlayerElos(var1);
    }

    void setPlayerElos(Map<String, Integer> var1);

    int getSumoWins();

    void setSumoWins(int var1);

    int getJuggernautWins();

    void setJuggernautWins(int var1);

    default int getEventWins() {
        return this.getLMSWins()
                + this.getBracketsWins()
                + this.getJuggernautWins()
                + this.getSumoWins();
    }

    boolean isOnCooldown(String var1);

    boolean isOnCooldown(String var1, boolean var2);

    String getCooldownString(String var1);

    void putOnCooldown(String var1, long var2);

    int getElo(String var1);

    int getElo(BattleKit var1);

    UUID getUUID();

    void save();

    boolean shouldSave();

    @Deprecated
    default HashMap<String, Long> getCooldowns() {
        Map var1 = this.getPlayerCooldowns();
        return (HashMap<String, Long>) var1;
    }

    Map<String, Long> getPlayerCooldowns();

    PlayerStats.CachedStatistic<Integer> getLosses();

    PlayerStats.CachedStatistic<Integer> getWins();

    PlayerStats.CachedStatistic<Integer> getWins(BattleKit var1);

    PlayerStats.CachedStatistic<Integer> getLosses(BattleKit var1);

    PlayerStats.CachedStatistic<Integer> getWinStreak();

    PlayerStats.CachedStatistic<Integer> getWinStreak(BattleKit var1);

    void save(boolean var1);

    @APIClass
    abstract class CachedStatistic<T> {
        private static final ExecutorService executor = ForkJoinPool.commonPool();
        private static final long CACHE_MAX_AGE =
                TimeUnit.SECONDS.toMillis(
                        StrikePractice.getInstance()
                                .getConfiguration()
                                .getLong("cached-stats-max-age"));
        private static final boolean NO_QUERY_STATS =
                StrikePractice.getInstance().getConfiguration().getBoolean("disable-queried-stats");
        protected long lastUpdateStarted;
        protected T cached;
        protected Supplier<T> fetcher;

        protected CachedStatistic(Supplier<T> var1) {
            this.fetcher = var1;
        }

        public T getCached() {
            return this.cached;
        }

        public T getAndRequestUpdate(long var1) {
            this.requestUpdate(null, var1);
            return this.getCached();
        }

        public T getAndRequestUpdate() {
            return this.getAndRequestUpdate(CACHE_MAX_AGE);
        }

        protected void setCached(T var1) {
            this.cached = (T) var1;
            this.lastUpdateStarted = System.currentTimeMillis();
        }

        public void invalidateCache() {
            this.lastUpdateStarted = 0L;
            this.cached = null;
        }

        public long getLastUpdateStarted() {
            return this.lastUpdateStarted;
        }

        @Deprecated
        public long getLastUpdate() {
            return this.lastUpdateStarted;
        }

        public void requestUpdate(Consumer<T> var1, long var2) {
            if (!NO_QUERY_STATS
                    && StrikePractice.getInstance().isMySQL
                    && StrikePractice.getInstance().mySQL.shouldSaveFights) {
                if (System.currentTimeMillis() - this.lastUpdateStarted < var2) {
                    if (var1 != null && this.cached != null) {
                        var1.accept(this.cached);
                    }
                } else {
                    this.lastUpdateStarted = System.currentTimeMillis();
                    executor.submit(
                            () -> {
                                Object var2x = this.fetcher.get();
                                this.setCached((T) var2x);
                                if (var1 != null) {
                                    var1.accept((T) var2x);
                                }
                            });
                }
            }
        }

        public void requestUpdate(Consumer<T> var1) {
            this.requestUpdate(var1, CACHE_MAX_AGE);
        }
    }
}
