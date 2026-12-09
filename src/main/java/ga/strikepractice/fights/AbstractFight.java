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
        return this.playersInFight.stream()
                .<Player>map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    protected int getMaxBlockChanges() {
        if (this.maxBlockChanges == 0) {
            int var1 = StrikePractice.getInstance().getConfiguration().getInt("max-block-changes");
            if (var1 != 0) {
                this.maxBlockChanges = var1;
            } else {
                try {
                    this.maxBlockChanges = 5000 + this.getPlayerNames().size() * 1000;
                } catch (Exception var3) {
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
    public void setArena(Arena var1) {
        this.arena = var1;
    }

    @Override
    public void setKit(BattleKit var1) {
        this.kit = var1;
    }

    @Override
    public FightStatistics getStatistics(UUID var1) {
        FightStatistics var2 = this.statistics.get(var1);
        if (var2 != null) {
            return var2;
        }
        FightStatistics var3 = new FightStatistics();
        this.statistics.put(var1, var3);
        return var3;
    }

    @Override
    public FightStatistics getStatistics(Player var1) {
        return this.getStatistics(var1.getUniqueId());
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

    public void setBed1Broken(boolean var1) {
        this.bed1Broken = var1;
    }

    public void setBed2Broken(boolean var1) {
        this.bed2Broken = var1;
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
        this.started =
                System.currentTimeMillis()
                        + StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getInt("countdown-time")
                                        .intValue()
                                * 1000L
                        + 1000L;
    }

    @Override
    public boolean skipRoundCountdown() {
        boolean var1 = Countdown.skipCountdown(this);
        if (var1 && this.started > System.currentTimeMillis()) {
            this.started = System.currentTimeMillis();
        }
        return var1;
    }

    @Override
    public long getDuration() {
        if (!this.hasStarted()) {
            return 0L;
        } else {
            return this.hasEnded()
                    ? this.ended - this.started
                    : System.currentTimeMillis() - this.started;
        }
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
    public boolean addBlockChange(DefaultCachedBlockChange var1) {
        if (!this.blockLimitReached) {
            if (var1.isResetSupported()) {
                this.blockChanges.putIfAbsent(var1.getLocation(), var1);
                this.handleDisappear(var1);
                this.blockLimitReached = this.blockChanges.size() > this.getMaxBlockChanges();
                return true;
            }
        } else if (!this.blockLimitMessageSent) {
            this.blockLimitMessageSent = true;
            StrikePractice.getInstance()
                    .sendMessage(Bukkit.getConsoleSender(), "block-limit-reached");
            Bukkit.getLogger()
                    .warning(
                            "You can set max-block-changes: 999999 in the config to increase the limit.");
            for (Player var3 : this.getPlayersInFight()) {
                StrikePractice.getInstance().sendMessage(var3, "block-limit-reached");
            }
            for (Player var5 : this.getSpectators()) {
                StrikePractice.getInstance().sendMessage(var5, "block-limit-reached");
            }
        }
        return false;
    }

    protected void handleDisappear(CachedBlockChange var1) {
        if (this.kit.getBlockDisappear() > 0 && this.kit.isBuild()) {
            Scheduler.runLater(
                    () -> {
                        if (!this.hasEnded()) {
                            Block var2 = var1.getLocation().getBlock();
                            if (var2 != null
                                    && var2.getType() != null
                                    && var2.getType() != Material.AIR) {
                                var1.reset(true);
                                this.blockChanges.remove(var1.getLocation());
                            }
                        }
                    },
                    this.kit.getBlockDisappear());
        }
    }

    @Override
    public void clearBlockChanges() {
        this.blockChanges = new HashMap<>(1);
        this.blockLimitReached = false;
    }

    protected void resetFightStatisticsForNextRound() {
        for (FightStatistics var2 : this.statistics.values()) {
            if (var2 != null) {
                var2.setHits(0);
                var2.setCurrentCombo(0);
            }
        }
    }

    public void setMaxBlockChanges(int var1) {
        this.maxBlockChanges = var1;
    }

    private boolean sameParty(Player var1, Party[] var2) {
        Party var3 = Party.getParty(var1);
        for (Party var7 : var2) {
            if (var3 == var7) {
                return true;
            }
        }
        return false;
    }

    public static Fight getCurrentFight(Player var0) {
        return getCurrentFight(var0.getUniqueId());
    }

    public static Fight getCurrentFight(UUID var0) {
        return fights.get(var0);
    }

    public static void setCurrentFight(Player var0, Fight var1) {
        UUID var2 = var0.getUniqueId();
        Fight var3 = fights.get(var2);
        if (var1 == null) {
            if (var3 instanceof FFAFight) {
                ((FFAFight) var3).getPlayers().remove(var2);
            }
            if (var3 instanceof AbstractFight) {
                ((AbstractFight) var3).playersInFight.remove(var2);
            }
            fights.remove(var2);
            if (var3 != null && var3.getArena() != null) {
                StrikePractice.getInstance()
                        .removeEnderPearls(var3.getArena().getCenter().getWorld(), var0);
            }
        } else {
            if (var3 != var1 && var3 instanceof AbstractFight) {
                ((AbstractFight) var3).playersInFight.remove(var2);
            }
            fights.put(var2, var1);
            if (var1 instanceof AbstractFight) {
                ((AbstractFight) var1).playersInFight.add(var2);
            }
        }
    }

    public static boolean isInFight(Player var0) {
        return getCurrentFight(var0) != null;
    }
}
