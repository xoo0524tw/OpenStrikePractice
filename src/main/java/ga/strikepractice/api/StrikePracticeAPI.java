package ga.strikepractice.api;

import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.elo.EloCalculator;
import ga.strikepractice.fights.queue.DuelQueueRunnable;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.stats.PlayerStats;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@APIClass
public interface StrikePracticeAPI {
    @Nullable
    UUID getCurrentFightsPlaybackUUID(Player player);

    boolean startPlayback(Player player, UUID replayId);

    @Nullable
    Party getParty(Player player);

    Party createParty(Player player);

    void spawnBot(Location location, String name, String skinName, List<UUID> targets,
            String difficulty, Fight fight);

    @Deprecated
    void forceWin(Player player);

    void forceWinFight(Player player);

    void forceWinRound(Player player);

    boolean isEditingKit(Player player);

    @Nullable
    BattleKit getEditingKit(Player player);

    void startEditing(Player player, BattleKit kit);

    void joinQueue(Player player, BattleKit kit, boolean premium);

    void joinQueue(Player player, BattleKit kit);

    void joinPremiumQueue(Player player, BattleKit kit);

    void cancelFight(Player player, String reason);

    PlayerStats getPlayerStats(Player player);

    @Nullable
    PlayerStats getPlayerStats(UUID playerId, boolean createIfMissing, boolean loadAsync);

    void clear(Player player, boolean returnToLobby, boolean deselectKit);

    Location getSpawnLocation();

    boolean isSpectator(Player player);

    @Nullable
    Fight getSpectating(Player player);

    void addSpectator(Player player);

    void addSpectator(Player spectator, Player target);

    void removeSpectator(Player player, boolean resetPlayer);

    boolean isInFight(Player player);

    boolean isInEvent(Player player);

    String getLanguage(Player player);

    boolean isRanked(Player player);

    Map<BattleKit, String> getUnrankedQueue();

    Map<BattleKit, Collection<DuelQueueRunnable>> getRankedQueue();

    @Nullable
    BattleKit getQueuedKit(Player player);

    boolean isInQueue(Player player);

    void setLanguage(Player player, String language, boolean notifyPlayer);

    @Nullable
    Fight getFight(Player player);

    @Nullable
    BattleKit getKit(Player player);

    JavaPlugin getStrikePractice();

    @Nullable
    Player getDuelOpponent(Player player);

    @Nullable
    Arena getArena(String arenaName);

    List<Arena> getArenas();

    @Nullable
    BattleKit getKit(String kitName);

    @Nullable
    List<BattleKit> getKits(ItemStack item);

    List<BattleKit> getKits();

    EloCalculator getEloCalculator();

    void setEloCalculator(EloCalculator eloCalculator);

    PlayerSettings getPlayerSettings(Player player);

    PlayerKits loadPlayerKits(UUID playerId);

    PlayerKits getPlayerKits(Player player);

    Duel sendDuelRequest(Player challenger, Player opponent, BattleKit kit, Arena arena, boolean silent);

    Duel sendDuelRequest(Player challenger, Player opponent, BattleKit kit,
            Arena arena, int bestOf, boolean silent);

    @Nullable
    BattleKit getLastSelectedEditedKit(Player player);

    void respawnInFight(Player player);
}
