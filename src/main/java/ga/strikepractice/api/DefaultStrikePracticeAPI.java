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
    public UUID getCurrentFightsPlaybackUUID(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight instanceof Duel) {
            Duel duel = (Duel) fight;
            if (duel.getRecorder() != null && duel.getRecorder().getRecordedMatch() != null) {
                return duel.getRecorder().getRecordedMatch().getUUID();
            }
        }
        return null;
    }

    @Override
    public boolean startPlayback(Player player, UUID replayId) {
        for (List<RecordedMatch> playerMatches
                : StrikePractice.getInstance().getRecordedMatchesManager().getRecordedDuels().values()) {
            for (RecordedMatch recordedMatch : (Iterable<RecordedMatch>) (playerMatches)) {
                if (recordedMatch.getUUID().equals(replayId)) {
                    ReplayFight replayFight = recordedMatch.startPlayback(0);
                    if (replayFight != null) {
                        replayFight.addSpectator(player);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Nullable
    @Override
    public Party getParty(Player player) {
        return Party.getParty(player);
    }

    @Override
    public Party createParty(Player player) {
        return new DefaultParty(player, StrikePractice.getInstance());
    }

    @Override
    public void spawnBot(Location location, String name, String skinName,
            List<UUID> targets, String difficulty, Fight fight) {
        CitizensNPC citizensNPC = new CitizensNPC(name, skinName, location);
        citizensNPC.startCombatTask(targets, fight, CitizensNPC.Difficulty.valueOf(difficulty.toUpperCase()));
    }

    @Deprecated
    @Override
    public void forceWin(Player player) {
        this.forceWinRound(player);
    }

    @Override
    public void forceWinFight(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight instanceof BestOfFight) {
            BestOfFight bestOfFight = (BestOfFight) fight;
            bestOfFight.setBestOf(null);
        }
        this.forceWinRound(player);
    }

    @Override
    public void forceWinRound(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        SPDebugger.debug(player.getName() + " set to force win in " + fight);
        if (fight instanceof Duel) {
            fight.handleDeath(((Duel) fight).getOpponent(player));
        } else if (fight instanceof BotDuel) {
            for (NPC npc : NPCUtil.getNPCRegistry()) {
                if (npc.getEntity() != null && !npc.getEntity().isDead()) {
                    Fight participantFight = AbstractFight.getCurrentFight(player);
                    if (participantFight != null && participantFight == fight) {
                        ((BotDuel) fight).handleBotDeath(npc.getEntity());
                    }
                }
            }
        } else if (fight instanceof PartyVsBots) {
            PartyVsBots partyVsBots = (PartyVsBots) fight;
            if (!partyVsBots.getPlayersInFight().contains(player)) {
                for (String playerName : partyVsBots.getAlivePlayers()) {
                    Player targetPlayer = Bukkit.getPlayer(playerName);
                    fight.handleDeath(targetPlayer);
                }
            } else {
                for (NPC npc : NPCUtil.getNPCRegistry()) {
                    if (npc.getEntity() != null && !npc.getEntity().isDead()) {
                        Fight participantFight = AbstractFight.getCurrentFight(player);
                        if (participantFight != null && participantFight == fight) {
                            partyVsBots.handleBotDeath(npc.getEntity());
                        }
                    }
                }
            }
            this.teleportParty(Party.getParty(player));
        } else if (fight instanceof PartyFFA) {
            PartyFFA partyFFA = (PartyFFA) fight;
            for (String playerName : partyFFA.getParty().getMembersNames()) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null && targetPlayer != player) {
                    fight.handleDeath(targetPlayer);
                }
            }
            this.teleportParty(Party.getParty(player));
        } else if (fight instanceof PartySplit) {
            PartySplit partySplit = (PartySplit) fight;
            if (!partySplit.getTeam1().contains(player.getName())) {
                for (String playerName : partySplit.getTeam1()) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            } else if (!partySplit.getTeam2().contains(player.getName())) {
                for (String playerName : partySplit.getTeam2()) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            }
            this.teleportParty(Party.getParty(player));
        } else if (fight instanceof PartyVsParty) {
            PartyVsParty partyVsParty = (PartyVsParty) fight;
            if (!partyVsParty.getParty1().getMembersNames().contains(player.getName())) {
                for (String playerName : new HashSet<>(partyVsParty.getPartyAlive1())) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            }
            if (!partyVsParty.getParty2().getMembersNames().contains(player.getName())) {
                for (String playerName : new HashSet<>(partyVsParty.getPartyAlive2())) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            }
            this.teleportParty(partyVsParty.getParty1());
            this.teleportParty(partyVsParty.getParty2());
        }
    }

    private void teleportParty(final Party party) {
        (new BukkitRunnable() {
            public void run() {
                for (String playerName : party.getMembersNames()) {
                    Player player = Bukkit.getPlayer(playerName);
                    if (player != null) {
                        DefaultStrikePracticeAPI.this.removeSpectator(player, false);
                        DefaultStrikePracticeAPI.this.clear(player, true, true);
                    }
                }
            }
        }).runTaskLater(this.getStrikePractice(),
                this.getStrikePractice().getConfiguration().getInt("wait-before-telepot").intValue() * 20L);
    }

    @Override
    public boolean isEditingKit(Player player) {
        return KitEditorManager.isEditing(player);
    }

    @Override
    public BattleKit getEditingKit(Player player) {
        return KitEditorManager.getKitEditing(player);
    }

    @Override
    public void startEditing(Player player, BattleKit kit) {
        if (!kit.isEditable()) {
            throw new IllegalStateException(kit.getName() + " is not editable kit. ");
        }
        KitEditorManager.startEditing(player, kit);
    }

    @Override
    public void joinQueue(Player player, BattleKit kit, boolean premium) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(player, kit, premium);
    }

    @Override
    public void joinQueue(Player player, BattleKit kit) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(player, kit, false);
    }

    @Override
    public void joinPremiumQueue(Player player, BattleKit kit) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(player, kit, true);
    }

    @Override
    public void cancelFight(Player player, String reason) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null) {
            fight.forceEnd(reason);
        }
    }

    @Override
    public PlayerStats getPlayerStats(Player player) {
        return DefaultPlayerStats.getStats(player.getUniqueId());
    }

    @Override
    public PlayerStats getPlayerStats(UUID playerId, boolean createIfMissing, boolean loadAsync) {
        return DefaultPlayerStats.getStats(playerId, createIfMissing, loadAsync);
    }

    @Override
    public void clear(Player player, boolean returnToLobby, boolean deselectKit) {
        StrikePractice.getInstance().clear(player, returnToLobby, deselectKit);
    }

    @Override
    public Location getSpawnLocation() {
        return StrikePractice.getInstance().practiceUtils.getLobby();
    }

    @Override
    public boolean isSpectator(Player player) {
        return StrikePractice.getInstance().getSpectatorHandler().isSpectator(player);
    }

    @Override
    public Fight getSpectating(Player player) {
        return StrikePractice.getInstance().getSpectatorHandler().getSpectatingMap().get(player.getUniqueId());
    }

    @Override
    public void addSpectator(Player player) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(player);
    }

    @Override
    public void addSpectator(Player spectator, Player target) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(spectator, target);
    }

    @Override
    public void removeSpectator(Player player, boolean resetPlayer) {
        StrikePractice.getInstance().getSpectatorHandler().removeSpectator(player, resetPlayer);
    }

    @Override
    public boolean isInFight(Player player) {
        return AbstractFight.isInFight(player);
    }

    @Override
    public boolean isInEvent(Player player) {
        return PvPEvent.isInEvent(player);
    }

    @Override
    public String getLanguage(Player player) {
        return PlayerSettings.getPlayerSettings(player.getUniqueId()).getLanguage();
    }

    @Override
    public boolean isRanked(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null) {
            return fight.getKit().isElo();
        }
        if (this.isInQueue(player)) {
            DuelQueueRunnable duelQueueRunnable = DuelQueueRunnable.getRanked(player);
            if (duelQueueRunnable != null) {
                return duelQueueRunnable.getKit() != null && duelQueueRunnable.getKit().isElo();
            }
        }
        BattleKit currentKit = BattleKit.getCurrentKit(player);
        return currentKit != null ? currentKit.isElo() : false;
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
    public BattleKit getQueuedKit(Player player) {
        DuelQueueRunnable duelQueueRunnable = DuelQueueRunnable.getRanked(player);
        if (duelQueueRunnable != null) {
            return duelQueueRunnable.getKit();
        }
        for (Entry<BattleKit, String> entry : QueueManager.eloQueue.entrySet()) {
            if (entry.getValue() != null && entry.getValue().equals(player.getName())) {
                return entry.getKey();
            }
        }
        Party party = Party.getParty(player);
        if (party == null) {
            return null;
        }

        BattleKit kit = PartyQueueManager.unrankedQueue.entrySet().stream()
                .filter(entry -> entry.getValue() != null && entry.getValue().equals(party))
                .findFirst().map(Entry::getKey).orElse(null);
        if (kit == null) {
            kit = PartyQueueManager.rankedQueue.entrySet().stream().filter(entry ->
                    entry.getValue().stream().anyMatch(partyQueueRunnable ->
                    partyQueueRunnable.getParty().equals(party))).findFirst().map(Entry::getKey).orElse(null);
        }
        return kit;
    }

    @Override
    public boolean isInQueue(Player player) {
        return player.hasMetadata("StrikePracticeWaitingQueue")
                || player.hasMetadata("StrikePracticeWaiting2v2Queue");
    }

    @Override
    public void setLanguage(Player player, String language, boolean notifyPlayer) {
        PlayerSettings.getPlayerSettings(player.getUniqueId())
                .setLanguage(language, StrikePractice.getInstance(), notifyPlayer);
    }

    @Override
    public Fight getFight(Player player) {
        return AbstractFight.getCurrentFight(player);
    }

    @Override
    public BattleKit getKit(Player player) {
        return BattleKit.getCurrentKit(player);
    }

    public StrikePractice getStrikePractice() {
        return StrikePractice.getInstance();
    }

    @Override
    public Player getDuelOpponent(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (!(fight instanceof Duel)) {
            return null;
        }

        Duel duel = (Duel) fight;
        return duel.getP1().equals(player.getName()) ? Bukkit.getPlayer(duel.getP2())
                : Bukkit.getPlayer(duel.getP1());
    }

    @Override
    public Arena getArena(String arenaName) {
        return StrikePractice.getInstance().getArenasManager().getArena(arenaName);
    }

    @Override
    public List<Arena> getArenas() {
        return StrikePractice.getInstance().getArenasManager().getArenas().stream()
                .map(arena -> arena).collect(Collectors.toList());
    }

    @Override
    public BattleKit getKit(String kitName) {
        return BattleKit.getKit(kitName);
    }

    @Override
    public List<BattleKit> getKits(ItemStack item) {
        return BattleKit.getKits(item);
    }

    @Override
    public List<BattleKit> getKits() {
        return StrikePractice.getInstance().kits.stream().map(kit -> kit).collect(Collectors.toList());
    }

    @Override
    public EloCalculator getEloCalculator() {
        return EloCalculator.getEloCalculator();
    }

    @Override
    public void setEloCalculator(EloCalculator eloCalculator) {
        EloCalculator.setEloCalculator(eloCalculator);
    }

    @Override
    public PlayerSettings getPlayerSettings(Player player) {
        return PlayerSettings.getPlayerSettings(player.getUniqueId());
    }

    @Override
    public PlayerKits loadPlayerKits(UUID playerId) {
        return StrikePractice.getInstance().getPlayerKitsHandler().loadFromFile(playerId);
    }

    @Override
    public PlayerKits getPlayerKits(Player player) {
        return StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(player, true);
    }

    @Override
    public Duel sendDuelRequest(Player challenger, Player opponent, BattleKit kit, Arena arena, boolean silent) {
        return this.sendDuelRequest(challenger, opponent, kit, arena, kit.getBestOf(), silent);
    }

    @Override
    public Duel sendDuelRequest(Player challenger, Player opponent, BattleKit kit,
            Arena arena, int bestOf, boolean silent) {
        if (kit.isRandomKit()) {
            Bukkit.getLogger().warning(
                    "Currently random kits are not supported with API#sendDuelRequest because the system does not know which kits are allowed in this case.");
        }
        Duel duel = new Duel(StrikePractice.getInstance(), challenger, opponent);
        duel.setKit(kit);
        duel.setBestOf(new BestOf(bestOf));
        duel.setArena(arena);
        FightRequest.addDuelRequest(opponent, new DuelRequest(challenger, opponent, duel));
        if (!silent) {
            DuelRequestSender.sendDuelRequestMessages(challenger, opponent, duel.getKit(), arena);
        }
        return duel;
    }

    @Nullable
    @Override
    public BattleKit getLastSelectedEditedKit(Player player) {
        KitEditorGUI.KitEditorSession kitEditorSession = KitEditorGUI.selectedKits.get(player.getUniqueId());
        if (kitEditorSession == null) {
            return null;
        }

        PlayerKits playerKits = this.getPlayerKits(player);
        return playerKits.getEditedKit(kitEditorSession.getKitName());
    }

    @Override
    public void respawnInFight(Player player) {
        BedWars.respawnDefault(player);
    }
}
