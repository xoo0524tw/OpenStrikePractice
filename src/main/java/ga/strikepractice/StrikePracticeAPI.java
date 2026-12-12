package ga.strikepractice;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.fights.queue.DuelQueueRunnable;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.replay.ReplayFight;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.PlayerStats;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.PlayerUtil;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;
import java.util.UUID;

@Deprecated
public class StrikePracticeAPI {
    public static UUID getCurrentFightsPlaybackUUID(Player player) {
        StrikePractice.getInstance();
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null && fight instanceof Duel) {
            Duel duel = (Duel) fight;
            if (duel.getRecorder() != null && duel.getRecorder().getRecordedMatch() != null) {
                return duel.getRecorder().getRecordedMatch().getUUID();
            }
        }
        return null;
    }

    public static boolean startPlayback(Player player, UUID replayId) {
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

    public static Party getParty(Player player) {
        return Party.getParty(player);
    }

    public static void spawnBot(Location location, String name, String skinName,
            List<UUID> targets, String difficulty, Fight fight) {
        CitizensNPC citizensNPC = new CitizensNPC(name, skinName, location);
        citizensNPC.startCombatTask(targets, fight, CitizensNPC.Difficulty.valueOf(difficulty.toUpperCase()));
    }

    public static void forceWin(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight == null) {
            return;
        }

        if (fight instanceof Duel) {
            String p1 = ((Duel) fight).getP1();
            if (p1 == null || p1.equals(player.getName())) {
                p1 = ((Duel) fight).getP2();
            }
            fight.handleDeath(Bukkit.getPlayer(p1));
        } else if (fight instanceof BotDuel) {
            for (NPC npc : NPCUtil.getNPCRegistry()) {
                if (npc.getEntity() != null && !npc.getEntity().isDead()) {
                    Fight participantFight = AbstractFight.getCurrentFight(npc.getEntity().getUniqueId());
                    if (participantFight != null && participantFight == fight) {
                        ((BotDuel) fight).handleBotDeath(npc.getEntity());
                    }
                }
            }
        } else if (fight instanceof PartyVsBots) {
            for (NPC npc : NPCUtil.getNPCRegistry()) {
                if (npc.getEntity() != null && !npc.getEntity().isDead()) {
                    Fight participantFight = AbstractFight.getCurrentFight(npc.getEntity().getUniqueId());
                    if (participantFight != null && participantFight == fight) {
                        ((PartyVsBots) fight).handleBotDeath(npc.getEntity());
                    }
                }
            }
            teleportParty(Party.getParty(player));
        } else if (fight instanceof PartyFFA) {
            for (String playerName : ((PartyFFA) fight).getParty().getMembersNames()) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null && targetPlayer != player) {
                    fight.handleDeath(targetPlayer);
                }
            }
            teleportParty(Party.getParty(player));
        } else if (fight instanceof PartySplit) {
            if (!contains(((PartySplit) fight).getTeam1(), player.getName())) {
                for (String playerName : ((PartySplit) fight).getTeam1()) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null && targetPlayer != player) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            } else if (!contains(((PartySplit) fight).getTeam2(), player.getName())) {
                for (String playerName : ((PartySplit) fight).getTeam2()) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null && targetPlayer != player) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            }
            teleportParty(Party.getParty(player));
        } else if (fight instanceof PartyVsParty) {
            if (!((PartyVsParty) fight).getParty1().getMembersNames().contains(player.getName())) {
                for (String playerName : ((PartyVsParty) fight).getParty1().getMembersNames()) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null && targetPlayer != player) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            }
            if (!((PartyVsParty) fight).getParty2().getMembersNames().contains(player.getName())) {
                for (String playerName : ((PartyVsParty) fight).getParty2().getMembersNames()) {
                    Player targetPlayer = PlayerUtil.getPlayer(playerName);
                    if (targetPlayer != null && targetPlayer != player) {
                        fight.handleDeath(targetPlayer);
                    }
                }
            }
            teleportParty(((PartyVsParty) fight).getParty1());
            teleportParty(((PartyVsParty) fight).getParty2());
        }
    }

    private static boolean contains(Iterable<String> names, String name) {
        for (String candidate : names) {
            if (candidate.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static void teleportParty(final Party party) {
        (new BukkitRunnable() {
            public void run() {
                for (String playerName : party.getMembersNames()) {
                    Player player = Bukkit.getPlayer(playerName);
                    if (player != null) {
                        StrikePracticeAPI.removeSpectator(player, false);
                        StrikePracticeAPI.clear(player, true, true);
                    }
                }
            }
        }).runTaskLater(getStrikePractice(),
                getStrikePractice().getConfiguration().getInt("wait-before-telepot").intValue() * 20L);
    }

    public static boolean isEditingKit(Player player) {
        return KitEditorManager.isEditing(player);
    }

    public static BattleKit getEditingKit(Player player) {
        return KitEditorManager.getKitEditing(player);
    }

    public void joinQueue(Player player, BattleKit kit, boolean premium) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(player, kit, premium);
    }

    public static void joinQueue(Player player, BattleKit kit) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(player, kit, false);
    }

    public static void joinPremiumQueue(Player player, BattleKit kit) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(player, kit, true);
    }

    public static void cancelFight(Player player, String reason) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null) {
            fight.forceEnd(reason);
        }
    }

    public static PlayerStats getPlayerStats(Player player) {
        return DefaultPlayerStats.getStats(player.getUniqueId());
    }

    public static PlayerStats getPlayerStats(UUID playerId, boolean createIfMissing, boolean loadAsync) {
        return DefaultPlayerStats.getStats(playerId, createIfMissing, loadAsync);
    }

    public static void clear(Player player, boolean returnToLobby, boolean deselectKit) {
        StrikePractice.getInstance().clear(player, returnToLobby, deselectKit);
    }

    public static Location getSpawnLocation() {
        return StrikePractice.getInstance().practiceUtils.getLobby();
    }

    public static boolean isSpectator(Player player) {
        return StrikePractice.getInstance().getSpectatorHandler().isSpectator(player);
    }

    public static void addSpectator(Player player) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(player);
    }

    public static void addSpectator(Player spectator, Player target) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(spectator, target);
    }

    public static void removeSpectator(Player player, boolean resetPlayer) {
        StrikePractice.getInstance().getSpectatorHandler().removeSpectator(player, resetPlayer);
    }

    public static boolean isInFight(Player player) {
        return AbstractFight.isInFight(player);
    }

    public static boolean isInEvent(Player player) {
        return PvPEvent.isInEvent(player);
    }

    public static String getLanguage(Player player) {
        return PlayerSettings.getPlayerSettings(player.getUniqueId()).getLanguage();
    }

    public static boolean isRanked(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (fight != null) {
            return fight.getKit().isElo();
        }
        if (isInQueue(player)) {
            DuelQueueRunnable duelQueueRunnable = DuelQueueRunnable.getRanked(player);
            if (duelQueueRunnable != null) {
                return duelQueueRunnable.getKit() != null && duelQueueRunnable.getKit().isElo();
            }
        }
        BattleKit currentKit = BattleKit.getCurrentKit(player);
        return currentKit != null ? currentKit.isElo() : false;
    }

    public static boolean isInQueue(Player player) {
        return player.hasMetadata("StrikePracticeWaitingQueue");
    }

    public static void setLanguage(Player player, String language, boolean notifyPlayer) {
        PlayerSettings.getPlayerSettings(player.getUniqueId())
                .setLanguage(language, StrikePractice.getInstance(), notifyPlayer);
    }

    public static Fight getFight(Player player) {
        return AbstractFight.getCurrentFight(player);
    }

    public static BattleKit getKit(Player player) {
        return BattleKit.getCurrentKit(player);
    }

    public static StrikePractice getStrikePractice() {
        return StrikePractice.getInstance();
    }

    public static Player getDuelOpponent(Player player) {
        Fight fight = AbstractFight.getCurrentFight(player);
        if (!(fight != null && fight instanceof Duel)) {
            return null;
        }

        Duel duel = (Duel) fight;
        return duel.getP1().equals(player.getName()) ? Bukkit.getPlayer(duel.getP2())
                : Bukkit.getPlayer(duel.getP1());
    }
}
