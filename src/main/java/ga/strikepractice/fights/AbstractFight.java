package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.CachedBlockChange;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@APIClass
public abstract class AbstractFight implements Fight {
    public static final String currentFight = "StrikePracticeCurrentFight";
    private static final ConcurrentMap<UUID, Fight> fights = new ConcurrentHashMap<>();
    protected final Set<UUID> playersInFight = ConcurrentHashMap.newKeySet();
    protected Map<Location, DefaultCachedBlockChange> blockChanges = new HashMap<>(128);
    protected Map<UUID, FightStatistics> statistics = new HashMap<>(2);
    protected boolean bed1Broken;
    protected boolean bed2Broken;
    protected BattleKit kit;
    protected Arena arena;
    protected long started;
    protected long ended;
    protected boolean blockLimitReached;
    private boolean blockLimitMessageSent = false;
    protected MatchDurationLimit durationLimit;
    protected int maxBlockChanges = 0;

    @Override
    public List<Player> getPlayersInFight() {
        return this.playersInFight.stream().<Player>map(Bukkit::getPlayer)
                .filter(Objects::nonNull).collect(Collectors.toList());
    }

    protected int getMaxBlockChanges() {
        if (this.maxBlockChanges == 0) {
            int maxBlockChanges = StrikePractice.getInstance().getConfiguration().getInt("max-block-changes");
            if (maxBlockChanges != 0) {
                this.maxBlockChanges = maxBlockChanges;
            } else {
                try {
                    this.maxBlockChanges = 5000 + this.getPlayerNames().size() * 1000;
                } catch (Exception ignored) {
                    this.maxBlockChanges = 3000;
                }
            }
        }
        return this.maxBlockChanges;
    }

    public static ConcurrentMap<UUID, Fight> getFights() {
        return fights;
    }

    @Override
    public void start() {
        this.durationLimit = new DefaultMatchDurationLimit(this, StrikePractice.getInstance());
        this.durationLimit.onFightStart();
    }

    @Override
    public Arena getArena() {
        return this.arena;
    }

    @Override
    public void setArena(Arena arena) {
        this.arena = arena;
    }

    @Override
    public void setKit(BattleKit kit) {
        this.kit = kit;
    }

    @Override
    public FightStatistics getStatistics(UUID playerId) {
        FightStatistics fightStatistics = this.statistics.get(playerId);
        if (fightStatistics != null) {
            return fightStatistics;
        }
        FightStatistics newStatistics = new FightStatistics();
        this.statistics.put(playerId, newStatistics);
        return newStatistics;
    }

    @Override
    public FightStatistics getStatistics(Player player) {
        return this.getStatistics(player.getUniqueId());
    }

    @Override
    public HashMap<UUID, FightStatistics> getStatistics() {
        return (HashMap<UUID, FightStatistics>) this.statistics;
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    public boolean isBed1Broken() {
        return this.bed1Broken;
    }

    public boolean isBed2Broken() {
        return this.bed2Broken;
    }

    public void setBed1Broken(boolean bed1Broken) {
        this.bed1Broken = bed1Broken;
    }

    public void setBed2Broken(boolean bed2Broken) {
        this.bed2Broken = bed2Broken;
    }

    @Override
    public long getStarted() {
        return this.started;
    }

    @Override
    public long getEnded() {
        return this.ended;
    }

    @Override
    public void setStartedAfterCountdown() {
        this.started = System.currentTimeMillis() + StrikePractice.getInstance()
                .getConfiguration().getInt("countdown-time").intValue() * 1000L + 1000L;
    }

    @Override
    public boolean skipRoundCountdown() {
        boolean skipped = Countdown.skipCountdown(this);
        if (skipped && this.started > System.currentTimeMillis()) {
            this.started = System.currentTimeMillis();
        }
        return skipped;
    }

    @Override
    public long getDuration() {
        if (!this.hasStarted()) {
            return 0L;
        }
        return this.hasEnded() ? this.ended - this.started : System.currentTimeMillis() - this.started;
    }

    @Override
    public Set<DefaultCachedBlockChange> getBlockChanges() {
        return new HashSet<>(this.blockChanges.values());
    }

    @Override
    public Map<Location, DefaultCachedBlockChange> getBlockChangesMap() {
        return this.blockChanges;
    }

    @Override
    public MatchDurationLimit getDurationLimit() {
        return this.durationLimit;
    }

    @Override
    public boolean addBlockChange(DefaultCachedBlockChange defaultCachedBlockChange) {
        if (!this.blockLimitReached) {
            if (defaultCachedBlockChange.isResetSupported()) {
                this.blockChanges.putIfAbsent(defaultCachedBlockChange.getLocation(), defaultCachedBlockChange);
                this.handleDisappear(defaultCachedBlockChange);
                this.blockLimitReached = this.blockChanges.size() > this.getMaxBlockChanges();
                return true;
            }
        } else if (!this.blockLimitMessageSent) {
            this.blockLimitMessageSent = true;
            StrikePractice.getInstance().sendMessage(Bukkit.getConsoleSender(), "block-limit-reached");
            Bukkit.getLogger()
                    .warning("You can set max-block-changes: 999999 in the config to increase the limit.");
            for (Player player : this.getPlayersInFight()) {
                StrikePractice.getInstance().sendMessage(player, "block-limit-reached");
            }
            for (Player player : this.getSpectators()) {
                StrikePractice.getInstance().sendMessage(player, "block-limit-reached");
            }
        }
        return false;
    }

    protected void handleDisappear(CachedBlockChange cachedBlockChange) {
        if (!(this.kit.getBlockDisappear() > 0 && this.kit.isBuild())) {
            return;
        }

        Scheduler.runLater(() -> {
            if (!this.hasEnded()) {
                Block block = cachedBlockChange.getLocation().getBlock();
                if (block != null && block.getType() != null && block.getType() != Material.AIR) {
                    cachedBlockChange.reset(true);
                    this.blockChanges.remove(cachedBlockChange.getLocation());
                }
            }
        },
        this.kit.getBlockDisappear());
    }

    @Override
    public void clearBlockChanges() {
        this.blockChanges = new HashMap<>(1);
        this.blockLimitReached = false;
    }

    protected void resetFightStatisticsForNextRound() {
        for (FightStatistics fightStatistics : this.statistics.values()) {
            if (fightStatistics != null) {
                fightStatistics.setHits(0);
                fightStatistics.setCurrentCombo(0);
            }
        }
    }

    public void setMaxBlockChanges(int maxBlockChanges) {
        this.maxBlockChanges = maxBlockChanges;
    }

    private boolean sameParty(Player player, Party[] parties) {
        Party party = Party.getParty(player);
        for (Party currentParty : parties) {
            if (party == currentParty) {
                return true;
            }
        }
        return false;
    }

    public static Fight getCurrentFight(Player player) {
        return getCurrentFight(player.getUniqueId());
    }

    public static Fight getCurrentFight(UUID playerId) {
        return fights.get(playerId);
    }

    public static void setCurrentFight(Player player, Fight fight) {
        UUID playerId = player.getUniqueId();
        Fight previousFight = fights.get(playerId);
        if (fight == null) {
            if (previousFight instanceof FFAFight) {
                ((FFAFight) previousFight).getPlayers().remove(playerId);
            }
            if (previousFight instanceof AbstractFight) {
                ((AbstractFight) previousFight).playersInFight.remove(playerId);
            }
            fights.remove(playerId);
            if (previousFight != null && previousFight.getArena() != null) {
                StrikePractice.getInstance()
                        .removeEnderPearls(previousFight.getArena().getCenter().getWorld(), player);
            }
        } else {
            if (previousFight != fight && previousFight instanceof AbstractFight) {
                ((AbstractFight) previousFight).playersInFight.remove(playerId);
            }
            fights.put(playerId, fight);
            if (fight instanceof AbstractFight) {
                ((AbstractFight) fight).playersInFight.add(playerId);
            }
        }
    }

    public static boolean isInFight(Player player) {
        return getCurrentFight(player) != null;
    }
}
