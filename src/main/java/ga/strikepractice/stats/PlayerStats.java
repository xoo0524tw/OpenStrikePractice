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
    void checkMatchLimitUpdate(boolean limitRanked, boolean limitUnranked);

    void checkAndResetNow();

    int getRankedsLeft();

    int getUnrankedsLeft();

    long getLimitsUpdated();

    void setRankedsLeft(int rankedsLeft);

    void setUnrankedsLeft(int unrankedsLeft);

    boolean removeRanked();

    boolean removeUnranked();

    int getKills();

    void setKills(int kills);

    int getDeaths();

    void setDeaths(int deaths);

    int getBracketsWins();

    void setBracketsWins(int bracketsWins);

    int getPartyVsPartyWins();

    void setPartyVsPartyWins(int partyVsPartyWins);

    int getLMSWins();

    void setLmsWins(int lmsWins);

    int getGlobalElo();

    int getPremiumMatches();

    void setPremiumMatches(int premiumMatches);

    @Deprecated
    default HashMap<String, Integer> getElos() {
        Map<String, Integer> playerElos = this.getPlayerElos();
        return (HashMap<String, Integer>) playerElos;
    }

    Map<String, Integer> getPlayerElos();

    @Deprecated
    default void setElos(HashMap<String, Integer> eloByKit) {
        this.setPlayerElos(eloByKit);
    }

    void setPlayerElos(Map<String, Integer> eloByKit);

    int getSumoWins();

    void setSumoWins(int sumoWins);

    int getJuggernautWins();

    void setJuggernautWins(int juggernautWins);

    default int getEventWins() {
        return this.getLMSWins() + this.getBracketsWins() + this.getJuggernautWins() + this.getSumoWins();
    }

    boolean isOnCooldown(String cooldownKey);

    boolean isOnCooldown(String cooldownKey, boolean notifyPlayer);

    String getCooldownString(String name);

    void putOnCooldown(String name, long duration);

    int getElo(String kitName);

    int getElo(BattleKit kit);

    UUID getUUID();

    void save();

    boolean shouldSave();

    @Deprecated
    default HashMap<String, Long> getCooldowns() {
        Map<String, Long> playerCooldowns = this.getPlayerCooldowns();
        return (HashMap<String, Long>) playerCooldowns;
    }

    Map<String, Long> getPlayerCooldowns();

    PlayerStats.CachedStatistic<Integer> getLosses();

    PlayerStats.CachedStatistic<Integer> getWins();

    PlayerStats.CachedStatistic<Integer> getWins(BattleKit kit);

    PlayerStats.CachedStatistic<Integer> getLosses(BattleKit kit);

    PlayerStats.CachedStatistic<Integer> getWinStreak();

    PlayerStats.CachedStatistic<Integer> getWinStreak(BattleKit kit);

    void save(boolean async);

    @APIClass
    abstract class CachedStatistic<T> {
        private static final ExecutorService executor = ForkJoinPool.commonPool();
        private static final long CACHE_MAX_AGE = TimeUnit.SECONDS.toMillis(StrikePractice.getInstance()
                .getConfiguration().getLong("cached-stats-max-age"));
        private static final boolean NO_QUERY_STATS =
                StrikePractice.getInstance().getConfiguration().getBoolean("disable-queried-stats");
        protected long lastUpdateStarted;
        protected T cached;
        protected Supplier<T> fetcher;

        protected CachedStatistic(Supplier<T> fetcher) {
            this.fetcher = fetcher;
        }

        public T getCached() {
            return this.cached;
        }

        public T getAndRequestUpdate(long updateInterval) {
            this.requestUpdate(null, updateInterval);
            return this.getCached();
        }

        public T getAndRequestUpdate() {
            return this.getAndRequestUpdate(CACHE_MAX_AGE);
        }

        protected void setCached(T cachedValue) {
            this.cached = cachedValue;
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

        public void requestUpdate(Consumer<T> consumer, long updateInterval) {
            if (!(!NO_QUERY_STATS && StrikePractice.getInstance().isMySQL
                    && StrikePractice.getInstance().mySQL.shouldSaveFights)) {
                return;
            }

            if (System.currentTimeMillis() - this.lastUpdateStarted < updateInterval) {
                if (consumer != null && this.cached != null) {
                    consumer.accept(this.cached);
                }
            } else {
                this.lastUpdateStarted = System.currentTimeMillis();
                executor.submit(() -> {
                    Object fetchedValue = this.fetcher.get();
                    this.setCached((T) fetchedValue);
                    if (consumer != null) {
                        consumer.accept((T) fetchedValue);
                    }
                });
            }
        }

        public void requestUpdate(Consumer<T> consumer) {
            this.requestUpdate(consumer, CACHE_MAX_AGE);
        }
    }
}
