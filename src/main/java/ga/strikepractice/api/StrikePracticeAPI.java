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
    UUID getCurrentFightsPlaybackUUID(Player var1);

    boolean startPlayback(Player var1, UUID var2);

    @Nullable
    Party getParty(Player var1);

    Party createParty(Player var1);

    void spawnBot(
            Location var1, String var2, String var3, List<UUID> var4, String var5, Fight var6);

    @Deprecated
    void forceWin(Player var1);

    void forceWinFight(Player var1);

    void forceWinRound(Player var1);

    boolean isEditingKit(Player var1);

    @Nullable
    BattleKit getEditingKit(Player var1);

    void startEditing(Player var1, BattleKit var2);

    void joinQueue(Player var1, BattleKit var2, boolean var3);

    void joinQueue(Player var1, BattleKit var2);

    void joinPremiumQueue(Player var1, BattleKit var2);

    void cancelFight(Player var1, String var2);

    PlayerStats getPlayerStats(Player var1);

    @Nullable
    PlayerStats getPlayerStats(UUID var1, boolean var2, boolean var3);

    void clear(Player var1, boolean var2, boolean var3);

    Location getSpawnLocation();

    boolean isSpectator(Player var1);

    @Nullable
    Fight getSpectating(Player var1);

    void addSpectator(Player var1);

    void addSpectator(Player var1, Player var2);

    void removeSpectator(Player var1, boolean var2);

    boolean isInFight(Player var1);

    boolean isInEvent(Player var1);

    String getLanguage(Player var1);

    boolean isRanked(Player var1);

    Map<BattleKit, String> getUnrankedQueue();

    Map<BattleKit, Collection<DuelQueueRunnable>> getRankedQueue();

    @Nullable
    BattleKit getQueuedKit(Player var1);

    boolean isInQueue(Player var1);

    void setLanguage(Player var1, String var2, boolean var3);

    @Nullable
    Fight getFight(Player var1);

    @Nullable
    BattleKit getKit(Player var1);

    JavaPlugin getStrikePractice();

    @Nullable
    Player getDuelOpponent(Player var1);

    @Nullable
    Arena getArena(String var1);

    List<Arena> getArenas();

    @Nullable
    BattleKit getKit(String var1);

    @Nullable
    List<BattleKit> getKits(ItemStack var1);

    List<BattleKit> getKits();

    EloCalculator getEloCalculator();

    void setEloCalculator(EloCalculator var1);

    PlayerSettings getPlayerSettings(Player var1);

    PlayerKits loadPlayerKits(UUID var1);

    PlayerKits getPlayerKits(Player var1);

    Duel sendDuelRequest(Player var1, Player var2, BattleKit var3, Arena var4, boolean var5);

    Duel sendDuelRequest(
            Player var1, Player var2, BattleKit var3, Arena var4, int var5, boolean var6);

    @Nullable
    BattleKit getLastSelectedEditedKit(Player var1);

    void respawnInFight(Player var1);
}
