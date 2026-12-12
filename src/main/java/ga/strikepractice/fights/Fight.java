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

    void setArena(Arena arena);

    void setKit(BattleKit kit);

    FightStatistics getStatistics(UUID playerId);

    FightStatistics getStatistics(Player player);

    @Deprecated
    HashMap<UUID, FightStatistics> getStatistics();

    default Map<UUID, FightStatistics> getFightStatistics() {
        return this.getStatistics();
    }

    @Nullable
    default FightStatistics getFightStatistics(Player player) {
        return this.getFightStatistics().get(player.getUniqueId());
    }

    boolean hasEnded();

    default boolean hasStarted() {
        return System.currentTimeMillis() > this.getStarted();
    }

    boolean canStart();

    void handleDeath(Player player);

    void forceEnd(String reason);

    default void forceEndDelayed(String reason) {
        Scheduler.runLater(() -> this.forceEnd(reason), 5L);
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

    boolean addBlockChange(DefaultCachedBlockChange defaultCachedBlockChange);

    default void clearBlockChanges() {
        this.getBlockChanges().clear();
    }

    @Deprecated
    default LegacySavedFight saveFight(List<UUID> winnerIds, List<UUID> loserIds,
            List<FightInventory> winnerInventories, List<FightInventory> loserInventories, UUID playbackId) {
        return null;
    }

    default List<Player> getPlayersInFight() {
        ArrayList<Player> players = new ArrayList<>(2);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (AbstractFight.getCurrentFight(onlinePlayer) == this) {
                players.add(onlinePlayer);
            }
        }
        return players;
    }

    default List<String> getPlayerNames() {
        return this.getPlayersInFight().stream().<String>map(OfflinePlayer::getName).collect(Collectors.toList());
    }

    List<String> getTeammates(Player player);

    List<String> getOpponents(Player player);

    default boolean playersAreTeammates(Player firstPlayer, Player secondPlayer) {
        return this.getTeammates(firstPlayer).contains(secondPlayer.getName());
    }

    default boolean playersAreOpponents(Player firstPlayer, Player secondPlayer) {
        return this.getOpponents(firstPlayer).contains(secondPlayer.getName());
    }

    default boolean isActiveFighter(Player player) {
        return player != null && !StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)
                && this.getPlayersInFight().stream().anyMatch(candidatePlayer ->
                candidatePlayer.getUniqueId().equals(player.getUniqueId()));
    }

    default List<Player> getSpectators() {
        return StrikePractice.getInstance().getSpectatorHandler().getSpectating(this).stream()
                .<Player>map(Bukkit::getPlayer).filter(Objects::nonNull).collect(Collectors.toList());
    }
}
