package ga.strikepractice.fights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.savedfights.LegacySavedFight;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@APIClass
public interface Fight {

    void start();

    boolean allowSpectating();

    Arena getArena();

    void setArena(Arena var1);

    void setKit(BattleKit var1);

    FightStatistics getStatistics(UUID var1);

    FightStatistics getStatistics(Player var1);

    @Deprecated
    HashMap<UUID, FightStatistics> getStatistics();

    default Map<UUID, FightStatistics> getFightStatistics() {
        return this.getStatistics();
    }

    @Nullable
    default FightStatistics getFightStatistics(Player var1) {
        return this.getFightStatistics().get(var1.getUniqueId());
    }

    boolean hasEnded();

    default boolean hasStarted() {
        return System.currentTimeMillis() > this.getStarted();
    }

    boolean canStart();

    void handleDeath(Player var1);

    void forceEnd(String var1);

    default void forceEndDelayed(String var1) {
        Scheduler.runLater(() -> this.forceEnd(var1), 5L);
    }

    BattleKit getKit();

    long getStarted();

    long getEnded();

    void setStartedAfterCountdown();

    default boolean skipRoundCountdown() {
        return false;
    }

    long getDuration();

    @Deprecated
    Set<DefaultCachedBlockChange> getBlockChanges();

    Map<Location, DefaultCachedBlockChange> getBlockChangesMap();

    MatchDurationLimit getDurationLimit();

    boolean addBlockChange(DefaultCachedBlockChange var1);

    default void clearBlockChanges() {
        this.getBlockChanges().clear();
    }

    @Deprecated
    default LegacySavedFight saveFight(
            List<UUID> var1,
            List<UUID> var2,
            List<FightInventory> var3,
            List<FightInventory> var4,
            UUID var5) {
        return null;
    }

    default List<Player> getPlayersInFight() {
        ArrayList var1 = new ArrayList(2);
        for (Player var3 : Bukkit.getOnlinePlayers()) {
            if (AbstractFight.getCurrentFight(var3) == this) {
                var1.add(var3);
            }
        }
        return var1;
    }

    default List<String> getPlayerNames() {
        return this.getPlayersInFight().stream()
                .<String>map(OfflinePlayer::getName)
                .collect(Collectors.toList());
    }

    List<String> getTeammates(Player var1);

    List<String> getOpponents(Player var1);

    default boolean playersAreTeammates(Player var1, Player var2) {
        return this.getTeammates(var1).contains(var2.getName());
    }

    default boolean playersAreOpponents(Player var1, Player var2) {
        return this.getOpponents(var1).contains(var2.getName());
    }

    default boolean isActiveFighter(Player var1) {
        return var1 != null
                && !StrikePractice.getInstance().getSpectatorHandler().isSpectator(var1)
                && this.getPlayersInFight().stream()
                        .anyMatch(var1x -> var1x.getUniqueId().equals(var1.getUniqueId()));
    }

    default List<Player> getSpectators() {
        return StrikePractice.getInstance().getSpectatorHandler().getSpectating(this).stream()
                .<Player>map(Bukkit::getPlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
}
