package ga.strikepractice.api;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.BedWars;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.duel.DuelRequestSender;
import ga.strikepractice.fights.elo.EloCalculator;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueManager;
import ga.strikepractice.fights.queue.DuelQueueRunnable;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.fights.requests.DuelRequest;
import ga.strikepractice.fights.requests.FightRequest;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.replay.ReplayFight;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.party.DefaultParty;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.PlayerStats;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.SPDebugger;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.stream.Collectors;

public class DefaultStrikePracticeAPI implements StrikePracticeAPI {

    @Override
    public UUID getCurrentFightsPlaybackUUID(Player var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1);
        if (var2 instanceof Duel) {
            Duel var3 = (Duel) var2;
            if (var3.getRecorder() != null && var3.getRecorder().getRecordedMatch() != null) {
                return var3.getRecorder().getRecordedMatch().getUUID();
            }
        }
        return null;
    }

    @Override
    public boolean startPlayback(Player var1, UUID var2) {
        for (List var4 :
                StrikePractice.getInstance()
                        .getRecordedMatchesManager()
                        .getRecordedDuels()
                        .values()) {
            for (RecordedMatch var6 : (Iterable<RecordedMatch>) (var4)) {
                if (var6.getUUID().equals(var2)) {
                    ReplayFight var7 = var6.startPlayback(0);
                    if (var7 != null) {
                        var7.addSpectator(var1);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Nullable
    @Override
    public Party getParty(Player var1) {
        return Party.getParty(var1);
    }

    @Override
    public Party createParty(Player var1) {
        return new DefaultParty(var1, StrikePractice.getInstance());
    }

    @Override
    public void spawnBot(
            Location var1, String var2, String var3, List<UUID> var4, String var5, Fight var6) {
        CitizensNPC var7 = new CitizensNPC(var2, var3, var1);
        var7.startCombatTask(var4, var6, CitizensNPC.Difficulty.valueOf(var5.toUpperCase()));
    }

    @Deprecated
    @Override
    public void forceWin(Player var1) {
        this.forceWinRound(var1);
    }

    @Override
    public void forceWinFight(Player var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1);
        if (var2 instanceof BestOfFight) {
            BestOfFight var3 = (BestOfFight) var2;
            var3.setBestOf(null);
        }
        this.forceWinRound(var1);
    }

    @Override
    public void forceWinRound(Player var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1);
        if (var2 != null) {
            SPDebugger.debug(var1.getName() + " set to force win in " + var2);
            if (var2 instanceof Duel) {
                var2.handleDeath(((Duel) var2).getOpponent(var1));
            } else if (var2 instanceof BotDuel) {
                for (NPC var4 : NPCUtil.getNPCRegistry()) {
                    if (var4.getEntity() != null && !var4.getEntity().isDead()) {
                        Fight var5 = AbstractFight.getCurrentFight(var1);
                        if (var5 != null && var5 == var2) {
                            ((BotDuel) var2).handleBotDeath(var4.getEntity());
                        }
                    }
                }
            } else if (var2 instanceof PartyVsBots) {
                PartyVsBots var7 = (PartyVsBots) var2;
                if (!var7.getPlayersInFight().contains(var1)) {
                    for (String var19 : var7.getAlivePlayers()) {
                        Player var25 = Bukkit.getPlayer(var19);
                        var2.handleDeath(var25);
                    }
                } else {
                    for (NPC var18 : NPCUtil.getNPCRegistry()) {
                        if (var18.getEntity() != null && !var18.getEntity().isDead()) {
                            Fight var6 = AbstractFight.getCurrentFight(var1);
                            if (var6 != null && var6 == var2) {
                                var7.handleBotDeath(var18.getEntity());
                            }
                        }
                    }
                }
                this.teleportParty(Party.getParty(var1));
            } else if (var2 instanceof PartyFFA) {
                PartyFFA var8 = (PartyFFA) var2;
                for (String var20 : var8.getParty().getMembersNames()) {
                    Player var26 = PlayerUtil.getPlayer(var20);
                    if (var26 != null && var26 != var1) {
                        var2.handleDeath(var26);
                    }
                }
                this.teleportParty(Party.getParty(var1));
            } else if (var2 instanceof PartySplit) {
                PartySplit var9 = (PartySplit) var2;
                if (!var9.getTeam1().contains(var1.getName())) {
                    for (String var22 : var9.getTeam1()) {
                        Player var28 = PlayerUtil.getPlayer(var22);
                        if (var28 != null) {
                            var2.handleDeath(var28);
                        }
                    }
                } else if (!var9.getTeam2().contains(var1.getName())) {
                    for (String var21 : var9.getTeam2()) {
                        Player var27 = PlayerUtil.getPlayer(var21);
                        if (var27 != null) {
                            var2.handleDeath(var27);
                        }
                    }
                }
                this.teleportParty(Party.getParty(var1));
            } else if (var2 instanceof PartyVsParty) {
                PartyVsParty var10 = (PartyVsParty) var2;
                if (!var10.getParty1().getMembersNames().contains(var1.getName())) {
                    for (String var23 : new HashSet<>(var10.getPartyAlive1())) {
                        Player var29 = PlayerUtil.getPlayer(var23);
                        if (var29 != null) {
                            var2.handleDeath(var29);
                        }
                    }
                }
                if (!var10.getParty2().getMembersNames().contains(var1.getName())) {
                    for (String var24 : new HashSet<>(var10.getPartyAlive2())) {
                        Player var30 = PlayerUtil.getPlayer(var24);
                        if (var30 != null) {
                            var2.handleDeath(var30);
                        }
                    }
                }
                this.teleportParty(var10.getParty1());
                this.teleportParty(var10.getParty2());
            }
        }
    }

    private void teleportParty(final Party var1) {
        (new BukkitRunnable() {

                    public void run() {
                        for (String var2 : var1.getMembersNames()) {
                            Player var3 = Bukkit.getPlayer(var2);
                            if (var3 != null) {
                                DefaultStrikePracticeAPI.this.removeSpectator(var3, false);
                                DefaultStrikePracticeAPI.this.clear(var3, true, true);
                            }
                        }
                    }
                })
                .runTaskLater(
                        this.getStrikePractice(),
                        this.getStrikePractice()
                                        .getConfiguration()
                                        .getInt("wait-before-telepot")
                                        .intValue()
                                * 20L);
    }

    @Override
    public boolean isEditingKit(Player var1) {
        return KitEditorManager.isEditing(var1);
    }

    @Override
    public BattleKit getEditingKit(Player var1) {
        return KitEditorManager.getKitEditing(var1);
    }

    @Override
    public void startEditing(Player var1, BattleKit var2) {
        if (!var2.isEditable()) {
            throw new IllegalStateException(var2.getName() + " is not editable kit. ");
        }
        KitEditorManager.startEditing(var1, var2);
    }

    @Override
    public void joinQueue(Player var1, BattleKit var2, boolean var3) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(var1, var2, var3);
    }

    @Override
    public void joinQueue(Player var1, BattleKit var2) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(var1, var2, false);
    }

    @Override
    public void joinPremiumQueue(Player var1, BattleKit var2) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(var1, var2, true);
    }

    @Override
    public void cancelFight(Player var1, String var2) {
        Fight var3 = AbstractFight.getCurrentFight(var1);
        if (var3 != null) {
            var3.forceEnd(var2);
        }
    }

    @Override
    public PlayerStats getPlayerStats(Player var1) {
        return DefaultPlayerStats.getStats(var1.getUniqueId());
    }

    @Override
    public PlayerStats getPlayerStats(UUID var1, boolean var2, boolean var3) {
        return DefaultPlayerStats.getStats(var1, var2, var3);
    }

    @Override
    public void clear(Player var1, boolean var2, boolean var3) {
        StrikePractice.getInstance().clear(var1, var2, var3);
    }

    @Override
    public Location getSpawnLocation() {
        return StrikePractice.getInstance().practiceUtils.getLobby();
    }

    @Override
    public boolean isSpectator(Player var1) {
        return StrikePractice.getInstance().getSpectatorHandler().isSpectator(var1);
    }

    @Override
    public Fight getSpectating(Player var1) {
        return StrikePractice.getInstance()
                .getSpectatorHandler()
                .getSpectatingMap()
                .get(var1.getUniqueId());
    }

    @Override
    public void addSpectator(Player var1) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(var1);
    }

    @Override
    public void addSpectator(Player var1, Player var2) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(var1, var2);
    }

    @Override
    public void removeSpectator(Player var1, boolean var2) {
        StrikePractice.getInstance().getSpectatorHandler().removeSpectator(var1, var2);
    }

    @Override
    public boolean isInFight(Player var1) {
        return AbstractFight.isInFight(var1);
    }

    @Override
    public boolean isInEvent(Player var1) {
        return PvPEvent.isInEvent(var1);
    }

    @Override
    public String getLanguage(Player var1) {
        return PlayerSettings.getPlayerSettings(var1.getUniqueId()).getLanguage();
    }

    @Override
    public boolean isRanked(Player var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1);
        if (var2 != null) {
            return var2.getKit().isElo();
        }
        if (this.isInQueue(var1)) {
            DuelQueueRunnable var3 = DuelQueueRunnable.getRanked(var1);
            if (var3 != null) {
                return var3.getKit() != null && var3.getKit().isElo();
            }
        }
        BattleKit var4 = BattleKit.getCurrentKit(var1);
        return var4 != null ? var4.isElo() : false;
    }

    @Override
    public Map<BattleKit, String> getUnrankedQueue() {
        return Collections.unmodifiableMap(QueueManager.eloQueue);
    }

    @Override
    public Map<BattleKit, Collection<DuelQueueRunnable>> getRankedQueue() {
        return Collections.unmodifiableMap(QueueManager.unrankedQueue);
    }

    @Override
    public BattleKit getQueuedKit(Player var1) {
        DuelQueueRunnable var2 = DuelQueueRunnable.getRanked(var1);
        if (var2 != null) {
            return var2.getKit();
        }
        for (Entry var4 : QueueManager.eloQueue.entrySet()) {
            if (var4.getValue() != null && ((String) var4.getValue()).equals(var1.getName())) {
                return (BattleKit) var4.getKey();
            }
        }
        Party var5 = Party.getParty(var1);
        if (var5 != null) {
            BattleKit var6 =
                    PartyQueueManager.unrankedQueue.entrySet().stream()
                            .filter(
                                    var1x ->
                                            var1x.getValue() != null
                                                    && var1x.getValue().equals(var5))
                            .findFirst()
                            .map(Entry::getKey)
                            .orElse(null);
            if (var6 == null) {
                var6 =
                        PartyQueueManager.rankedQueue.entrySet().stream()
                                .filter(
                                        var1x ->
                                                var1x.getValue().stream()
                                                        .anyMatch(
                                                                var1xx ->
                                                                        var1xx.getParty()
                                                                                .equals(var5)))
                                .findFirst()
                                .map(Entry::getKey)
                                .orElse(null);
            }
            return var6;
        } else {
            return null;
        }
    }

    @Override
    public boolean isInQueue(Player var1) {
        return var1.hasMetadata("StrikePracticeWaitingQueue")
                || var1.hasMetadata("StrikePracticeWaiting2v2Queue");
    }

    @Override
    public void setLanguage(Player var1, String var2, boolean var3) {
        PlayerSettings.getPlayerSettings(var1.getUniqueId())
                .setLanguage(var2, StrikePractice.getInstance(), var3);
    }

    @Override
    public Fight getFight(Player var1) {
        return AbstractFight.getCurrentFight(var1);
    }

    @Override
    public BattleKit getKit(Player var1) {
        return BattleKit.getCurrentKit(var1);
    }

    public StrikePractice getStrikePractice() {
        return StrikePractice.getInstance();
    }

    @Override
    public Player getDuelOpponent(Player var1) {
        Fight var2 = AbstractFight.getCurrentFight(var1);
        if (var2 instanceof Duel) {
            Duel var3 = (Duel) var2;
            return var3.getP1().equals(var1.getName())
                    ? Bukkit.getPlayer(var3.getP2())
                    : Bukkit.getPlayer(var3.getP1());
        } else {
            return null;
        }
    }

    @Override
    public Arena getArena(String var1) {
        return StrikePractice.getInstance().getArenasManager().getArena(var1);
    }

    @Override
    public List<Arena> getArenas() {
        return StrikePractice.getInstance().getArenasManager().getArenas().stream()
                .map(var0 -> (Arena) var0)
                .collect(Collectors.toList());
    }

    @Override
    public BattleKit getKit(String var1) {
        return BattleKit.getKit(var1);
    }

    @Override
    public List<BattleKit> getKits(ItemStack var1) {
        return BattleKit.getKits(var1);
    }

    @Override
    public List<BattleKit> getKits() {
        return StrikePractice.getInstance().kits.stream()
                .map(var0 -> (BattleKit) var0)
                .collect(Collectors.toList());
    }

    @Override
    public EloCalculator getEloCalculator() {
        return EloCalculator.getEloCalculator();
    }

    @Override
    public void setEloCalculator(EloCalculator var1) {
        EloCalculator.setEloCalculator(var1);
    }

    @Override
    public PlayerSettings getPlayerSettings(Player var1) {
        return PlayerSettings.getPlayerSettings(var1.getUniqueId());
    }

    @Override
    public PlayerKits loadPlayerKits(UUID var1) {
        return StrikePractice.getInstance().getPlayerKitsHandler().loadFromFile(var1);
    }

    @Override
    public PlayerKits getPlayerKits(Player var1) {
        return StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(var1, true);
    }

    @Override
    public Duel sendDuelRequest(
            Player var1, Player var2, BattleKit var3, Arena var4, boolean var5) {
        return this.sendDuelRequest(var1, var2, var3, var4, var3.getBestOf(), var5);
    }

    @Override
    public Duel sendDuelRequest(
            Player var1, Player var2, BattleKit var3, Arena var4, int var5, boolean var6) {
        if (var3.isRandomKit()) {
            Bukkit.getLogger()
                    .warning(
                            "Currently random kits are not supported with API#sendDuelRequest because the system does not know which kits are allowed in this case.");
        }
        Duel var7 = new Duel(StrikePractice.getInstance(), var1, var2);
        var7.setKit(var3);
        var7.setBestOf(new BestOf(var5));
        var7.setArena(var4);
        FightRequest.addDuelRequest(var2, new DuelRequest(var1, var2, var7));
        if (!var6) {
            DuelRequestSender.sendDuelRequestMessages(var1, var2, var7.getKit(), var4);
        }
        return var7;
    }

    @Nullable
    @Override
    public BattleKit getLastSelectedEditedKit(Player var1) {
        KitEditorGUI.KitEditorSession var2 = KitEditorGUI.selectedKits.get(var1.getUniqueId());
        if (var2 != null) {
            PlayerKits var3 = this.getPlayerKits(var1);
            return var3.getEditedKit(var2.getKitName());
        } else {
            return null;
        }
    }

    @Override
    public void respawnInFight(Player var1) {
        BedWars.respawnDefault(var1);
    }
}
