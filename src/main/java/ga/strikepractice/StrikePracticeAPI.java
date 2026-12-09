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

    public static UUID getCurrentFightsPlaybackUUID(Player var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        Fight var2 = AbstractFight.getCurrentFight(var0);
        if (var2 != null && var2 instanceof Duel) {
            Duel var3 = (Duel) var2;
            if (var3.getRecorder() != null && var3.getRecorder().getRecordedMatch() != null) {
                return var3.getRecorder().getRecordedMatch().getUUID();
            }
        }
        return null;
    }

    public static boolean startPlayback(Player var0, UUID var1) {
        for (List var3 :
                StrikePractice.getInstance()
                        .getRecordedMatchesManager()
                        .getRecordedDuels()
                        .values()) {
            for (RecordedMatch var5 : (Iterable<RecordedMatch>) (var3)) {
                if (var5.getUUID().equals(var1)) {
                    ReplayFight var6 = var5.startPlayback(0);
                    if (var6 != null) {
                        var6.addSpectator(var0);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static Party getParty(Player var0) {
        return Party.getParty(var0);
    }

    public static void spawnBot(
            Location var0, String var1, String var2, List<UUID> var3, String var4, Fight var5) {
        CitizensNPC var6 = new CitizensNPC(var1, var2, var0);
        var6.startCombatTask(var3, var5, CitizensNPC.Difficulty.valueOf(var4.toUpperCase()));
    }

    public static void forceWin(Player var0) {
        Fight var1 = AbstractFight.getCurrentFight(var0);
        if (var1 != null) {
            if (var1 instanceof Duel) {
                String var2 = ((Duel) var1).getP1();
                if (var2 == null || var2.equals(var0.getName())) {
                    var2 = ((Duel) var1).getP2();
                }
                var1.handleDeath(Bukkit.getPlayer(var2));
            } else if (var1 instanceof BotDuel) {
                for (NPC var3 : NPCUtil.getNPCRegistry()) {
                    if (var3.getEntity() != null && !var3.getEntity().isDead()) {
                        Fight var4 = AbstractFight.getCurrentFight(var3.getEntity().getUniqueId());
                        if (var4 != null && var4 == var1) {
                            ((BotDuel) var1).handleBotDeath(var3.getEntity());
                        }
                    }
                }
            } else if (var1 instanceof PartyVsBots) {
                for (NPC var12 : NPCUtil.getNPCRegistry()) {
                    if (var12.getEntity() != null && !var12.getEntity().isDead()) {
                        Fight var18 =
                                AbstractFight.getCurrentFight(var12.getEntity().getUniqueId());
                        if (var18 != null && var18 == var1) {
                            ((PartyVsBots) var1).handleBotDeath(var12.getEntity());
                        }
                    }
                }
                teleportParty(Party.getParty(var0));
            } else if (var1 instanceof PartyFFA) {
                for (String var13 : ((PartyFFA) var1).getParty().getMembersNames()) {
                    Player var19 = PlayerUtil.getPlayer(var13);
                    if (var19 != null && var19 != var0) {
                        var1.handleDeath(var19);
                    }
                }
                teleportParty(Party.getParty(var0));
            } else if (var1 instanceof PartySplit) {
                if (!contains(((PartySplit) var1).getTeam1(), var0.getName())) {
                    for (String var15 : ((PartySplit) var1).getTeam1()) {
                        Player var21 = PlayerUtil.getPlayer(var15);
                        if (var21 != null && var21 != var0) {
                            var1.handleDeath(var21);
                        }
                    }
                } else if (!contains(((PartySplit) var1).getTeam2(), var0.getName())) {
                    for (String var14 : ((PartySplit) var1).getTeam2()) {
                        Player var20 = PlayerUtil.getPlayer(var14);
                        if (var20 != null && var20 != var0) {
                            var1.handleDeath(var20);
                        }
                    }
                }
                teleportParty(Party.getParty(var0));
            } else if (var1 instanceof PartyVsParty) {
                if (!((PartyVsParty) var1).getParty1().getMembersNames().contains(var0.getName())) {
                    for (String var16 : ((PartyVsParty) var1).getParty1().getMembersNames()) {
                        Player var22 = PlayerUtil.getPlayer(var16);
                        if (var22 != null && var22 != var0) {
                            var1.handleDeath(var22);
                        }
                    }
                }
                if (!((PartyVsParty) var1).getParty2().getMembersNames().contains(var0.getName())) {
                    for (String var17 : ((PartyVsParty) var1).getParty2().getMembersNames()) {
                        Player var23 = PlayerUtil.getPlayer(var17);
                        if (var23 != null && var23 != var0) {
                            var1.handleDeath(var23);
                        }
                    }
                }
                teleportParty(((PartyVsParty) var1).getParty1());
                teleportParty(((PartyVsParty) var1).getParty2());
            }
        }
    }

    private static boolean contains(Iterable<String> var0, String var1) {
        for (String var3 : var0) {
            if (var3.equals(var1)) {
                return true;
            }
        }
        return false;
    }

    private static void teleportParty(final Party var0) {
        (new BukkitRunnable() {

                    public void run() {
                        for (String var2 : var0.getMembersNames()) {
                            Player var3 = Bukkit.getPlayer(var2);
                            if (var3 != null) {
                                StrikePracticeAPI.removeSpectator(var3, false);
                                StrikePracticeAPI.clear(var3, true, true);
                            }
                        }
                    }
                })
                .runTaskLater(
                        getStrikePractice(),
                        getStrikePractice()
                                        .getConfiguration()
                                        .getInt("wait-before-telepot")
                                        .intValue()
                                * 20L);
    }

    public static boolean isEditingKit(Player var0) {
        return KitEditorManager.isEditing(var0);
    }

    public static BattleKit getEditingKit(Player var0) {
        return KitEditorManager.getKitEditing(var0);
    }

    public void joinQueue(Player var1, BattleKit var2, boolean var3) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(var1, var2, var3);
    }

    public static void joinQueue(Player var0, BattleKit var1) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(var0, var1, false);
    }

    public static void joinPremiumQueue(Player var0, BattleKit var1) {
        StrikePractice.getInstance().queueManager.tryJoinQueue(var0, var1, true);
    }

    public static void cancelFight(Player var0, String var1) {
        Fight var2 = AbstractFight.getCurrentFight(var0);
        if (var2 != null) {
            var2.forceEnd(var1);
        }
    }

    public static PlayerStats getPlayerStats(Player var0) {
        return DefaultPlayerStats.getStats(var0.getUniqueId());
    }

    public static PlayerStats getPlayerStats(UUID var0, boolean var1, boolean var2) {
        return DefaultPlayerStats.getStats(var0, var1, var2);
    }

    public static void clear(Player var0, boolean var1, boolean var2) {
        StrikePractice.getInstance().clear(var0, var1, var2);
    }

    public static Location getSpawnLocation() {
        return StrikePractice.getInstance().practiceUtils.getLobby();
    }

    public static boolean isSpectator(Player var0) {
        return StrikePractice.getInstance().getSpectatorHandler().isSpectator(var0);
    }

    public static void addSpectator(Player var0) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(var0);
    }

    public static void addSpectator(Player var0, Player var1) {
        StrikePractice.getInstance().getSpectatorHandler().addSpectator(var0, var1);
    }

    public static void removeSpectator(Player var0, boolean var1) {
        StrikePractice.getInstance().getSpectatorHandler().removeSpectator(var0, var1);
    }

    public static boolean isInFight(Player var0) {
        return AbstractFight.isInFight(var0);
    }

    public static boolean isInEvent(Player var0) {
        return PvPEvent.isInEvent(var0);
    }

    public static String getLanguage(Player var0) {
        return PlayerSettings.getPlayerSettings(var0.getUniqueId()).getLanguage();
    }

    public static boolean isRanked(Player var0) {
        Fight var1 = AbstractFight.getCurrentFight(var0);
        if (var1 != null) {
            return var1.getKit().isElo();
        }
        if (isInQueue(var0)) {
            DuelQueueRunnable var2 = DuelQueueRunnable.getRanked(var0);
            if (var2 != null) {
                return var2.getKit() != null && var2.getKit().isElo();
            }
        }
        BattleKit var3 = BattleKit.getCurrentKit(var0);
        return var3 != null ? var3.isElo() : false;
    }

    public static boolean isInQueue(Player var0) {
        return var0.hasMetadata("StrikePracticeWaitingQueue");
    }

    public static void setLanguage(Player var0, String var1, boolean var2) {
        PlayerSettings.getPlayerSettings(var0.getUniqueId())
                .setLanguage(var1, StrikePractice.getInstance(), var2);
    }

    public static Fight getFight(Player var0) {
        return AbstractFight.getCurrentFight(var0);
    }

    public static BattleKit getKit(Player var0) {
        return BattleKit.getCurrentKit(var0);
    }

    public static StrikePractice getStrikePractice() {
        return StrikePractice.getInstance();
    }

    public static Player getDuelOpponent(Player var0) {
        Fight var1 = AbstractFight.getCurrentFight(var0);
        if (var1 != null && var1 instanceof Duel) {
            Duel var2 = (Duel) var1;
            return var2.getP1().equals(var0.getName())
                    ? Bukkit.getPlayer(var2.getP2())
                    : Bukkit.getPlayer(var2.getP1());
        } else {
            return null;
        }
    }
}
