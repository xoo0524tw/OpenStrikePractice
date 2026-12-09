package ga.strikepractice.placeholders;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.bot.BotSettings;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.epearlcooldown.PearlListener;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.BedWars;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.other.FFAFight;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueManager;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueRunnable;
import ga.strikepractice.fights.queue.DuelQueueRunnable;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.fights.queue.QueueRunnable;
import ga.strikepractice.fights.ranks.Rank;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEventTask;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEventType;
import ga.strikepractice.hostedevents.brackets.Brackets;
import ga.strikepractice.hostedevents.juggernaut.Juggernaut;
import ga.strikepractice.hostedevents.koth.KOTH;
import ga.strikepractice.hostedevents.lms.LMS;
import ga.strikepractice.hostedevents.sumo.Sumo;
import ga.strikepractice.misc.ClicksPerSecond;
import ga.strikepractice.misc.ReportHook;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.TopStatsCache;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.TPSUtil;
import ga.strikepractice.utils.TimeUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public class Placeholders {

    public Map<String, String> commonPlaceholders = new HashMap<>();

    public final Map<String, Function<PlaceholderContext, Object>> playerPlaceholders =
            new HashMap<>();

    private final Set<String> failedPlaceholders = new HashSet<>();

    private long commonsUpdated;

    private final boolean mysqlEnabled = StrikePractice.getInstance().isMySQL;

    public Placeholders() {
        String var1 =
                CommonUtil.translateColors(
                        StrikePractice.getInstance().getConfiguration().getString("unlimited"));
        StrikePractice var2 = StrikePractice.getInstance();
        this.playerPlaceholders.put("ping", var2x -> this.getPingString(var2x.getPlayer(), var2));
        this.playerPlaceholders.put("kills", var0 -> var0.getStats().getKills());
        this.playerPlaceholders.put("deaths", var0 -> var0.getStats().getDeaths());
        this.playerPlaceholders.put("brackets_wins", var0 -> var0.getStats().getBracketsWins());
        this.playerPlaceholders.put("lms_wins", var0 -> var0.getStats().getLMSWins());
        this.playerPlaceholders.put("event_wins", var0 -> var0.getStats().getEventWins());
        this.playerPlaceholders.put(
                "party_vs_party_wins", var0 -> var0.getStats().getPartyVsPartyWins());
        this.playerPlaceholders.put("player", var0 -> var0.getPlayer().getName());
        this.playerPlaceholders.put("custom_name", var0 -> var0.getPlayer().getCustomName());
        this.playerPlaceholders.put("display_name", var0 -> var0.getPlayer().getDisplayName());
        this.playerPlaceholders.put("premiummatches", var0 -> var0.getStats().getPremiumMatches());
        this.playerPlaceholders.put("cps", var0 -> ClicksPerSecond.getCPS(var0.getPlayer()));
        this.playerPlaceholders.put(
                "rankeds_left",
                var1x ->
                        var1x.getStats().getRankedsLeft() > 1000
                                ? var1
                                : var1x.getStats().getRankedsLeft());
        this.playerPlaceholders.put(
                "unrankeds_left",
                var1x ->
                        var1x.getStats().getUnrankedsLeft() > 1000
                                ? var1
                                : var1x.getStats().getUnrankedsLeft());
        this.playerPlaceholders.put("supports_all_stats", var1x -> this.mysqlEnabled);
        this.playerPlaceholders.put(
                "wins",
                var1x ->
                        this.mysqlEnabled
                                ? var1x.getStats().getWins().getAndRequestUpdate()
                                : null);
        this.playerPlaceholders.put(
                "win_streak",
                var1x ->
                        this.mysqlEnabled
                                ? var1x.getStats().getWinStreak().getAndRequestUpdate()
                                : null);
        this.playerPlaceholders.put(
                "losses",
                var1x ->
                        this.mysqlEnabled
                                ? var1x.getStats().getLosses().getAndRequestUpdate()
                                : null);
        this.playerPlaceholders.put(
                "wlr",
                var1x -> {
                    if (!this.mysqlEnabled) {
                        return null;
                    } else {
                        Integer var2x = var1x.getStats().getWins().getAndRequestUpdate();
                        Integer var3 = var1x.getStats().getLosses().getAndRequestUpdate();
                        if (var2x == null || var3 == null) {
                            return null;
                        } else {
                            return var3 == 0 ? var2x : (double) var2x.intValue() / var3.intValue();
                        }
                    }
                });
        this.playerPlaceholders.put(
                "kdr",
                var0 ->
                        TPSUtil.round(
                                var0.getStats().getKills()
                                        / Math.max(1.0, var0.getStats().getDeaths()),
                                2));
        this.playerPlaceholders.put(
                "limits_update",
                var0 -> {
                    long var1x =
                            86400000L
                                    - (System.currentTimeMillis()
                                            - var0.getStats().getLimitsUpdated()
                                            + StrikePractice.dateFix);
                    return new SimpleDateFormat("HH:mm").format(new Date(var1x));
                });
        this.playerPlaceholders.put(
                "elo_rank",
                var1x -> {
                    if (var2.getRankManager() != null) {
                        Rank var2x = var2.getRankManager().getRank(var1x.getPlayer());
                        if (var2x != null) {
                            return var2x.getName();
                        }
                    }
                    return "[display=false]";
                });
        this.playerPlaceholders.put("global_elo", var0 -> var0.getStats().getGlobalElo());
        for (BattleKit var4 : var2.kits) {
            if (var4.isElo()) {
                this.playerPlaceholders.put(
                        "elo_" + var4.getName(), var1x -> var1x.getStats().getElo(var4));
            }
            this.playerPlaceholders.put(
                    "wins_" + var4.getName(),
                    var2x ->
                            !this.mysqlEnabled
                                    ? null
                                    : var2x.getStats().getWins(var4).getAndRequestUpdate());
            this.playerPlaceholders.put(
                    "losses_" + var4.getName(),
                    var2x ->
                            !this.mysqlEnabled
                                    ? null
                                    : var2x.getStats().getLosses(var4).getAndRequestUpdate());
            this.playerPlaceholders.put(
                    "win_streak_" + var4.getName(),
                    var2x ->
                            !this.mysqlEnabled
                                    ? null
                                    : var2x.getStats().getWinStreak(var4).getAndRequestUpdate());
        }
        this.playerPlaceholders.put("is_party", var0 -> var0.getParty() != null);
        this.playerPlaceholders.put(
                "is_spectator", var1x -> var2.getSpectatorHandler().isSpectator(var1x.getPlayer()));
        this.playerPlaceholders.put(
                "scoreboard_mode", var0 -> PlaceholderMode.resolve(var0.getPlayer()));
        this.playerPlaceholders.put(
                "search_range1",
                var0 -> {
                    Player var1x = var0.getPlayer();
                    QueueRunnable var2x = null;
                    if (var0.getParty() != null) {
                        if (var1x.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                            var2x = PartyQueueRunnable.getRanked(var1x);
                        }
                    } else if (var0.getPlayer().hasMetadata("StrikePracticeWaitingQueue")) {
                        var2x = DuelQueueRunnable.getRanked(var1x);
                    }
                    if (var2x != null) {
                        return var2x.isAnyone() ? "-" : var2x.getFromRange();
                    } else {
                        return "-";
                    }
                });
        this.playerPlaceholders.put(
                "search_range2",
                var0 -> {
                    Player var1x = var0.getPlayer();
                    QueueRunnable var2x = null;
                    if (var0.getParty() != null) {
                        if (var1x.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                            var2x = PartyQueueRunnable.getRanked(var1x);
                        }
                    } else if (var0.getPlayer().hasMetadata("StrikePracticeWaitingQueue")) {
                        var2x = DuelQueueRunnable.getRanked(var1x);
                    }
                    if (var2x != null) {
                        return var2x.isAnyone() ? "-" : var2x.getToRange();
                    } else {
                        return "-";
                    }
                });
        Function<PlaceholderContext, Object> var14 =
                var0 -> {
                    if (var0.getEvent() != null && var0.getEvent().getKit() != null) {
                        return var0.getEvent().getKit();
                    }
                    if (var0.getFight() != null && var0.getFight().getKit() != null) {
                        return var0.getFight().getKit();
                    }
                    Player var1x = var0.getPlayer();
                    QueueRunnable var2x = null;
                    if (var0.getParty() != null) {
                        if (var1x.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                            var2x = PartyQueueRunnable.getRanked(var1x);
                            if (var2x == null) {
                                for (Entry var4x : PartyQueueManager.unrankedQueue.entrySet()) {
                                    if (var4x.getValue() != null
                                            && var4x.getValue() == var0.getParty()) {
                                        return (BattleKit) var4x.getKey();
                                    }
                                }
                            }
                        }
                    } else if (var0.getPlayer().hasMetadata("StrikePracticeWaitingQueue")) {
                        var2x = DuelQueueRunnable.getRanked(var1x);
                        if (var2x == null) {
                            for (Entry var6x : QueueManager.eloQueue.entrySet()) {
                                if (var6x.getValue() != null
                                        && ((String) var6x.getValue()).equals(var1x.getName())) {
                                    return (BattleKit) var6x.getKey();
                                }
                            }
                        }
                    }
                    return var2x != null ? var2x.getKit() : null;
                };
        this.playerPlaceholders.put(
                "kit",
                var1x -> {
                    BattleKit var2x = (BattleKit) var14.apply(var1x);
                    return var2x != null ? var2x.getFancyName() : "none";
                });
        this.playerPlaceholders.put(
                "is_in_queue",
                var0 -> {
                    Player var1x = var0.getPlayer();
                    return var1x.hasMetadata("StrikePracticeWaitingQueue")
                            || var1x.hasMetadata("StrikePracticeWaiting2v2Queue");
                });
        this.playerPlaceholders.put(
                "queuetype",
                var0 -> {
                    if (var0.getParty() != null) {
                        PartyQueueRunnable var1x = PartyQueueRunnable.getRanked(var0.getPlayer());
                        if (var1x != null) {
                            return "Ranked";
                        }
                    }
                    if (var0.getPlayer().hasMetadata("StrikePracticeWaitingQueue")
                            && DuelQueueRunnable.getRanked(var0.getPlayer()) != null) {
                        return "Ranked";
                    } else {
                        return var0.getFight() != null && var0.getFight().getKit().isElo()
                                ? "Ranked"
                                : "Unranked";
                    }
                });
        this.playerPlaceholders.put(
                "ranked",
                var0 -> {
                    if (var0.getParty() != null) {
                        PartyQueueRunnable var1x = PartyQueueRunnable.getRanked(var0.getPlayer());
                        if (var1x != null) {
                            return true;
                        }
                    }
                    if (var0.getPlayer().hasMetadata("StrikePracticeWaitingQueue")
                            && DuelQueueRunnable.getRanked(var0.getPlayer()) != null) {
                        return true;
                    } else {
                        return var0.getFight() != null && var0.getFight().getKit() != null
                                ? var0.getFight().getKit().isElo()
                                : false;
                    }
                });
        this.playerPlaceholders.put(
                "wait_time",
                var1x -> {
                    if (var1x.getParty() != null) {
                        MetadataValue var2x =
                                var2.getMetadata(
                                        var1x.getPlayer(), "StrikePracticeWaiting2v2Queue");
                        if (var2x != null && var2x.value() != null) {
                            return formatDuration(
                                    System.currentTimeMillis()
                                            - var2x.asLong()
                                            + StrikePractice.dateFix);
                        }
                    }
                    MetadataValue var3 =
                            var2.getMetadata(var1x.getPlayer(), "StrikePracticeWaitingQueue");
                    return var3 != null && var3.value() != null
                            ? formatDuration(
                                    System.currentTimeMillis()
                                            - var3.asLong()
                                            + StrikePractice.dateFix)
                            : "--:--";
                });
        this.playerPlaceholders.put(
                "party_members",
                var0 -> var0.isInParty() ? var0.getParty().getMembersNames().size() : 0);
        this.playerPlaceholders.put(
                "party_owner", var0 -> var0.isInParty() ? var0.getParty().getOwner() : "none");
        this.playerPlaceholders.put(
                "enderpearl_cooldown",
                var1x -> {
                    PearlListener var2x = var2.getPearlListener();
                    return var2x != null ? var2x.getCooldownFormatted(var1x.getPlayer()) : "--";
                });
        this.playerPlaceholders.put(
                "is_enderpearl_cooldown",
                var1x -> {
                    PearlListener var2x = var2.getPearlListener();
                    return var2x != null && var2x.hasCooldown(var1x.getPlayer());
                });
        Function<PlaceholderContext, Object> var15 =
                var0 -> {
                    if (var0.getEvent() instanceof Sumo) {
                        return ((Sumo) var0.getEvent()).getP1();
                    } else {
                        return var0.getEvent() instanceof Brackets
                                ? ((Brackets) var0.getEvent()).getP1()
                                : "none";
                    }
                };
        Function<PlaceholderContext, Object> var5 =
                var1x -> PlayerUtil.getPlayer((String) var15.apply(var1x));
        this.playerPlaceholders.put("current_fight_player1", var15::apply);
        this.playerPlaceholders.put(
                "player1_cps",
                var1x -> {
                    Player var2x = (Player) var5.apply(var1x);
                    return var2x != null ? ClicksPerSecond.getCPS(var2x) : "none";
                });
        this.playerPlaceholders.put(
                "player1_ping",
                var3 -> {
                    Player var4x = (Player) var5.apply(var3);
                    return var4x != null ? this.getPingString(var4x, var2) : "none";
                });
        Function<PlaceholderContext, Object> var6 =
                var0 -> {
                    if (var0.getEvent() instanceof Sumo) {
                        return ((Sumo) var0.getEvent()).getP2();
                    } else {
                        return var0.getEvent() instanceof Brackets
                                ? ((Brackets) var0.getEvent()).getP2()
                                : "none";
                    }
                };
        Function<PlaceholderContext, Object> var7 =
                var1x -> PlayerUtil.getPlayer((String) var6.apply(var1x));
        this.playerPlaceholders.put("current_fight_player2", var6::apply);
        this.playerPlaceholders.put(
                "player2_cps",
                var1x -> {
                    Player var2x = (Player) var7.apply(var1x);
                    return var2x != null ? ClicksPerSecond.getCPS(var2x) : null;
                });
        this.playerPlaceholders.put(
                "player2_ping",
                var3 -> {
                    Player var4x = (Player) var7.apply(var3);
                    return var4x != null ? this.getPingString(var4x, var2) : null;
                });
        this.playerPlaceholders.put(
                "total_duration",
                var0 ->
                        var0.getEvent() != null && var0.getEvent().hasStarted()
                                ? formatDuration(
                                        System.currentTimeMillis()
                                                - var0.getEvent().getStartTime()
                                                + StrikePractice.dateFix)
                                : null);
        this.playerPlaceholders.put(
                "duration",
                var0 -> {
                    if (var0.getEvent() != null && var0.getEvent().hasStarted()) {
                        return formatDuration(var0.getEvent().getPhaseDuration());
                    }
                    if (var0.getFight() == null) {
                        return null;
                    }
                    Fight var1x = var0.getFight();
                    boolean var2x =
                            var1x.getDurationLimit() != null
                                    && var1x.getDurationLimit().isEndingSoon();
                    return (var2x ? ChatColor.RED : "")
                            + formatDuration(var1x.getDuration() + StrikePractice.dateFix);
                });
        this.playerPlaceholders.put(
                "brackets_started",
                var0 -> var0.getEvent() != null && var0.getEvent().hasStarted());
        this.playerPlaceholders.put(
                "sumo_started", var0 -> var0.getEvent() != null && var0.getEvent().hasStarted());
        this.playerPlaceholders.put(
                "players_left",
                var0 -> var0.getEvent() != null ? var0.getEvent().getPlayersLeft() : 0);
        this.playerPlaceholders.put(
                "total_players",
                var0 -> var0.getEvent() != null ? var0.getEvent().getTotalPlayers() : 0);
        this.playerPlaceholders.put(
                "alive",
                var0 -> {
                    if (var0.getEvent() != null) {
                        return var0.getEvent().getPlayersLeft();
                    } else {
                        Fight var1x = var0.getFight();
                        if (var1x instanceof PartyVsBots) {
                            return ((PartyVsBots) var1x).getAlivePlayers().size();
                        } else if (var1x instanceof PartySplit) {
                            return ((PartySplit) var1x).getAlive1().size()
                                    + ((PartySplit) var1x).getAlive2().size();
                        } else if (var1x instanceof PartyVsParty) {
                            return ((PartyVsParty) var1x).getPartyAlive1().size()
                                    + ((PartyVsParty) var1x).getPartyAlive2().size();
                        } else if (var1x instanceof PartyFFA) {
                            return ((PartyFFA) var1x).getAlive().size();
                        } else if (var1x instanceof FFAFight) {
                            return ((FFAFight) var1x).getPlayers().size();
                        } else {
                            return !(var1x instanceof Duel) && !(var1x instanceof BotDuel)
                                    ? 0
                                    : (int)
                                            var1x.getPlayersInFight().stream()
                                                    .filter(var0x -> !var0x.isDead())
                                                    .count();
                        }
                    }
                });
        this.playerPlaceholders.put(
                "lms_players",
                var0 -> var0.getEvent() != null ? var0.getEvent().getTotalPlayers() : 0);
        this.playerPlaceholders.put(
                "koth_started", var0 -> var0.getEvent() != null && var0.getEvent().hasStarted());
        this.playerPlaceholders.put(
                "timer",
                var0 -> {
                    if (!(var0.getEvent() instanceof KOTH) && !var0.getEvent().hasStarted()) {
                        return "--:--";
                    }
                    KOTH var1x = (KOTH) var0.getEvent();
                    return formatDuration(var1x.counter * 1000L + StrikePractice.dateFix);
                });
        this.playerPlaceholders.put(
                "capper",
                var0 -> {
                    if (!(var0.getEvent() instanceof KOTH)) {
                        return "no one";
                    }
                    KOTH var1x = (KOTH) var0.getEvent();
                    return var1x.capper != null && Bukkit.getPlayer(var1x.capper) != null
                            ? Bukkit.getPlayer(var1x.capper).getName()
                            : "no one";
                });
        this.playerPlaceholders.put(
                "capper_team",
                var0 -> {
                    if (var0.getEvent() instanceof KOTH) {
                        KOTH var1x = (KOTH) var0.getEvent();
                        return var1x.cappingTeam == null
                                ? "none"
                                : var1x.getTeamName(var1x.cappingTeam);
                    } else {
                        return "no one";
                    }
                });
        this.playerPlaceholders.put(
                "juggernaut_started",
                var0 -> var0.getEvent() != null && var0.getEvent().hasStarted());
        this.playerPlaceholders.put(
                "juggernaut",
                var0 -> {
                    if (var0.getEvent() instanceof Juggernaut) {
                        Juggernaut var1x = (Juggernaut) var0.getEvent();
                        if (var1x.getJuggernautName() != null) {
                            return var1x.getJuggernautName();
                        }
                    }
                    return "no one";
                });
        this.playerPlaceholders.put(
                "ended", var0 -> var0.getFight() != null && var0.getFight().hasEnded());
        this.playerPlaceholders.put(
                "started",
                var0 ->
                        var0.getFight() != null
                                && var0.getFight().getStarted() > System.currentTimeMillis());
        this.playerPlaceholders.put("raw_arena", var0 -> var0.getFight().getArena().getName());
        this.playerPlaceholders.put(
                "arena",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x == null) {
                        PvPEvent var2x = PvPEvent.getEvent(var0.getPlayer());
                        if (var2x instanceof KOTH) {
                            KOTH var3 = (KOTH) var2x;
                            Arena var4x = var3.fight.getArena();
                            return var4x != null ? var4x.getDisplayName() : "KOTH";
                        } else {
                            return var2x instanceof LMS ? "LMS" : null;
                        }
                    } else {
                        return var1x.getArena().getDisplayName();
                    }
                });
        this.playerPlaceholders.put(
                "raw_kit",
                var1x -> {
                    BattleKit var2x = (BattleKit) var14.apply(var1x);
                    return var2x == null ? null : var2x.getName();
                });
        this.playerPlaceholders.put("build", var0 -> var0.getFight().getKit().isBuild());
        this.playerPlaceholders.put(
                "no_colors_kit",
                var1x -> {
                    Object var2x = this.playerPlaceholders.get("kit").apply(var1x);
                    return var2x != null ? ChatColor.stripColor(String.valueOf(var2x)) : null;
                });
        Function<PlaceholderContext, Object> var8 =
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof Duel) {
                        Duel var4x = (Duel) var1x;
                        String var5x = var4x.getP1();
                        if (var5x.equals(var0.getPlayer().getName())) {
                            var5x = var4x.getP2();
                        }
                        return var5x;
                    } else {
                        if (var1x instanceof BotDuel) {
                            return ((BotDuel) var1x).getBotName();
                        }
                        if (var1x instanceof PartyVsParty) {
                            Party var2x = Party.getParty(var0.getPlayer());
                            if (var2x == null) {
                                return null;
                            }
                            PartyVsParty var3 = (PartyVsParty) var1x;
                            return var3.p1 == var2x ? var3.p2.getOwner() : var3.p1.getOwner();
                        } else {
                            return null;
                        }
                    }
                };
        Function<PlaceholderContext, Object> var9 =
                var0 -> {
                    if (var0.getFight() instanceof Duel) {
                        Duel var3 = (Duel) var0.getFight();
                        String var2x = var3.getP1();
                        if (var2x.equals(var0.getPlayer().getName())) {
                            var2x = var3.getP2();
                        }
                        return PlayerUtil.getPlayer(var2x);
                    } else if (var0.getFight() instanceof BotDuel) {
                        PracticeBot var1x = ((BotDuel) var0.getFight()).getP2();
                        return var1x == null ? null : var1x.getBukkitEntity();
                    } else {
                        return null;
                    }
                };
        this.playerPlaceholders.put(
                "opponent",
                var1x -> {
                    String var2x = (String) var8.apply(var1x);
                    return var2x != null ? var2x : "--";
                });
        this.playerPlaceholders.put("team", var0 -> null);
        for (int var10 = 1; var10 <= 20; var10++) {
            int var11 = var10 - 1;
            this.playerPlaceholders.put(
                    "opponent" + var10,
                    var1x -> {
                        if (var1x.getFight() != null) {
                            List var2x = var1x.getFight().getOpponents(var1x.getPlayer());
                            return var2x.size() > var11 ? var2x.get(var11) : "[display=false]";
                        } else {
                            return "";
                        }
                    });
            this.playerPlaceholders.put(
                    "teammate" + var10,
                    var1x -> {
                        if (var1x.getFight() != null) {
                            List var2x = var1x.getFight().getTeammates(var1x.getPlayer());
                            return var2x.size() > var11 ? var2x.get(var11) : "[display=false]";
                        } else {
                            return "";
                        }
                    });
            this.playerPlaceholders.put(
                    "opponent_colored" + var10,
                    var1x -> {
                        if (var1x.getFight() != null) {
                            List var2x = var1x.getFight().getOpponents(var1x.getPlayer());
                            if (var2x.size() > var11) {
                                String var3 = (String) var2x.get(var11);
                                Player var4x = Bukkit.getPlayerExact(var3);
                                return var4x != null
                                        ? (AbstractFight.getCurrentFight(var4x) == var1x.getFight()
                                                        ? ChatColor.RED
                                                        : ChatColor.GRAY)
                                                + var4x.getName()
                                        : var3;
                            } else {
                                return null;
                            }
                        } else {
                            return "";
                        }
                    });
            this.playerPlaceholders.put(
                    "teammate_colored" + var10,
                    var1x -> {
                        if (var1x.getFight() != null) {
                            List var2x = var1x.getFight().getTeammates(var1x.getPlayer());
                            if (var2x.size() > var11) {
                                String var3 = (String) var2x.get(var11);
                                Player var4x = Bukkit.getPlayerExact(var3);
                                return var4x != null
                                        ? (AbstractFight.getCurrentFight(var4x) == var1x.getFight()
                                                        ? ChatColor.GREEN
                                                        : ChatColor.GRAY)
                                                + var4x.getName()
                                        : var3;
                            } else {
                                return null;
                            }
                        } else {
                            return "";
                        }
                    });
        }
        this.playerPlaceholders.put(
                "opponent_cps",
                var1x -> {
                    String var2x = (String) var8.apply(var1x);
                    Player var3 = PlayerUtil.getPlayer(var2x);
                    return var2x != null && var3 != null
                            ? ClicksPerSecond.getCPS(var3)
                            : "[display=false]";
                });
        this.playerPlaceholders.put(
                "opponent_ping",
                var3 -> {
                    String var4x = (String) var8.apply(var3);
                    Player var5x = PlayerUtil.getPlayer(var4x);
                    return var4x != null && var5x != null
                            ? this.getPingString(var5x, var2)
                            : "[display=false]";
                });
        this.playerPlaceholders.put(
                "opponent_elo",
                var1x -> {
                    String var2x = (String) var8.apply(var1x);
                    if (var2x != null) {
                        Player var3 = PlayerUtil.getPlayer(var2x);
                        if (var3 != null) {
                            DefaultPlayerStats var4x =
                                    DefaultPlayerStats.getStats(var3.getUniqueId(), false, false);
                            return String.valueOf(var4x.getGlobalElo());
                        }
                    }
                    return null;
                });
        this.playerPlaceholders.put(
                "opponent_rank",
                var2x -> {
                    if (var2.getRankManager() != null) {
                        String var3 = (String) var8.apply(var2x);
                        Player var4x = PlayerUtil.getPlayer(var3);
                        Rank var5x = var2.getRankManager().getRank(var4x);
                        if (var5x != null) {
                            return var5x.getName();
                        }
                    }
                    return "[display=false]";
                });
        this.playerPlaceholders.put(
                "hits",
                var0 -> {
                    Fight var1x = var0.getFight();
                    return var1x == null ? null : var1x.getStatistics(var0.getPlayer()).getHits();
                });
        this.playerPlaceholders.put(
                "hits_opponent",
                var1x -> {
                    Player var2x = (Player) var9.apply(var1x);
                    Fight var3 = var1x.getFight();
                    if (var3 == null) {
                        return null;
                    } else {
                        return var2x != null ? var3.getStatistics(var2x).getHits() : null;
                    }
                });
        this.playerPlaceholders.put(
                "hits_difference",
                var1x -> {
                    int var2x = (Integer) this.playerPlaceholders.get("hits").apply(var1x);
                    Object var3 = this.playerPlaceholders.get("hits_opponent").apply(var1x);
                    int var4x = var3 == null ? 0 : (Integer) var3;
                    int var5x = var2x - var4x;
                    return var5x >= 0
                            ? ChatColor.GREEN + "+" + var5x
                            : ChatColor.RED.toString() + var5x;
                });
        this.playerPlaceholders.put(
                "is_boxing",
                var0 -> var0.getFight() != null && var0.getFight().getKit().isBoxing());
        this.playerPlaceholders.put(
                "is_bedwars",
                var0 -> var0.getFight() != null && var0.getFight().getKit().isBedwars());
        this.playerPlaceholders.put(
                "is_bridges",
                var0 -> var0.getFight() != null && var0.getFight().getKit().isBridges());
        this.playerPlaceholders.put(
                "is_own_bed_broken",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (!(var1x instanceof Duel)) {
                        return null;
                    } else {
                        Duel var2x = (Duel) var1x;
                        int var3 = BedWars.getTeamNumber(var0.getPlayer(), var1x);
                        if (var3 == 1) {
                            return var2x.isBed1Broken();
                        } else {
                            return var3 == 2 ? var2x.isBed2Broken() : null;
                        }
                    }
                });
        this.playerPlaceholders.put(
                "own_bed_broken",
                var1x -> {
                    Object var2x = this.playerPlaceholders.get("is_own_bed_broken").apply(var1x);
                    if (var2x == null) {
                        return null;
                    } else {
                        return (Boolean) var2x ? ChatColor.RED + "❌" : ChatColor.GREEN + "✔️";
                    }
                });
        this.playerPlaceholders.put(
                "is_enemy_bed_broken",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (!(var1x instanceof Duel)) {
                        return null;
                    } else {
                        Duel var2x = (Duel) var1x;
                        int var3 = BedWars.getTeamNumber(var0.getPlayer(), var1x);
                        if (var3 == 1) {
                            return var2x.isBed2Broken();
                        } else {
                            return var3 == 2 ? var2x.isBed1Broken() : null;
                        }
                    }
                });
        this.playerPlaceholders.put(
                "enemy_bed_broken",
                var1x -> {
                    Object var2x = this.playerPlaceholders.get("is_enemy_bed_broken").apply(var1x);
                    if (var2x == null) {
                        return null;
                    } else {
                        return (Boolean) var2x ? ChatColor.RED + "❌" : ChatColor.GREEN + "✔️";
                    }
                });
        this.playerPlaceholders.put(
                "is_bestof",
                var0 ->
                        var0.getFight() instanceof BestOfFight
                                        && ((BestOfFight) var0.getFight()).getBestOf() != null
                                ? ((BestOfFight) var0.getFight()).getBestOf().getRounds() > 1
                                : false);
        this.playerPlaceholders.put(
                "total_rounds",
                var0 ->
                        var0.getFight() instanceof BestOfFight
                                        && ((BestOfFight) var0.getFight()).getBestOf() != null
                                ? ((BestOfFight) var0.getFight()).getBestOf().getRounds()
                                : null);
        this.playerPlaceholders.put(
                "round",
                var0 ->
                        var0.getFight() instanceof BestOfFight
                                        && ((BestOfFight) var0.getFight()).getBestOf() != null
                                ? ((BestOfFight) var0.getFight()).getBestOf().getCurrentRound()
                                : null);
        this.playerPlaceholders.put(
                "own_wins",
                var0 ->
                        var0.getFight() instanceof BestOfFight
                                        && ((BestOfFight) var0.getFight()).getBestOf() != null
                                ? ((BestOfFight) var0.getFight())
                                        .getBestOf()
                                        .getWins(var0.getPlayer())
                                : null);
        this.playerPlaceholders.put(
                "opponent_wins_circles",
                var1x -> {
                    Function var2x = this.playerPlaceholders.get("opponent_wins");
                    Object var3 = var2x == null ? null : var2x.apply(var1x);
                    int var4x = var3 == null ? 0 : (Integer) var3;
                    Function var5x = this.playerPlaceholders.get("total_rounds");
                    Object var6x = var5x == null ? null : var5x.apply(var1x);
                    int var7x = var6x == null ? 0 : (Integer) var6x;
                    return this.formatRoundsBar(
                            var4x, var7x, BedWars.getOpponentColor(var1x.getPlayer()).toString());
                });
        this.playerPlaceholders.put(
                "own_wins_circles",
                var1x -> {
                    Function var2x = this.playerPlaceholders.get("own_wins");
                    Object var3 = var2x == null ? null : var2x.apply(var1x);
                    int var4x = var3 == null ? 0 : (Integer) var3;
                    Function var5x = this.playerPlaceholders.get("total_rounds");
                    Object var6x = var5x == null ? null : var5x.apply(var1x);
                    int var7x = var6x == null ? 0 : (Integer) var6x;
                    return this.formatRoundsBar(
                            var4x, var7x, BedWars.getTeamColor(var1x.getPlayer()).toString());
                });
        this.playerPlaceholders.put(
                "opponent_wins",
                var1x -> {
                    if (var1x.getFight() instanceof BestOfFight) {
                        BestOfFight var2x = (BestOfFight) var1x.getFight();
                        if (var2x.getBestOf() == null) {
                            return null;
                        }
                        if (var2x instanceof BotDuel) {
                            return var2x.getBestOf()
                                    .getBotWins(PlayerUtil.getPlayer(((BotDuel) var2x).getP1()));
                        }
                        if (var2x instanceof PartyVsBots) {
                            return var2x.getBestOf().getBotWins(null);
                        }
                        if (var2x instanceof PartySplit) {
                            PartySplit var5x = (PartySplit) var2x;
                            boolean var4x = var5x.getTeam1().contains(var1x.getPlayer().getName());
                            return var2x.getBestOf()
                                    .getWins(
                                            var4x
                                                    ? var5x.getTeam2BestOfId()
                                                    : var5x.getTeam1BestOfId());
                        }
                        Player var3 = PlayerUtil.getPlayer((String) var8.apply(var1x));
                        if (var2x.getBestOf() != null && var3 != null) {
                            return var2x.getBestOf().getWins(var3);
                        }
                    }
                    return null;
                });
        this.playerPlaceholders.put(
                "team1_wins",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (!(var1x instanceof BestOfFight)) {
                        return null;
                    } else {
                        BestOfFight var2x = (BestOfFight) var1x;
                        if (var2x.getBestOf() == null) {
                            return null;
                        } else if (var2x instanceof Duel) {
                            return var2x.getBestOf()
                                    .getWins(PlayerUtil.getPlayer(((Duel) var2x).getP1()));
                        } else if (var2x instanceof BotDuel) {
                            return var2x.getBestOf()
                                    .getWins(PlayerUtil.getPlayer(((BotDuel) var2x).getP1()));
                        } else if (var2x instanceof PartyVsBots) {
                            PartyVsBots var4x = (PartyVsBots) var2x;
                            return var2x.getBestOf().getWins(var4x.getPartyBestOfId());
                        } else if (var2x instanceof PartySplit) {
                            PartySplit var3 = (PartySplit) var2x;
                            return var2x.getBestOf().getWins(var3.getTeam1BestOfId());
                        } else {
                            return null;
                        }
                    }
                });
        this.playerPlaceholders.put(
                "team2_wins",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (!(var1x instanceof BestOfFight)) {
                        return null;
                    } else {
                        BestOfFight var2x = (BestOfFight) var1x;
                        if (var2x.getBestOf() == null) {
                            return null;
                        } else if (var2x instanceof Duel) {
                            return var2x.getBestOf()
                                    .getWins(PlayerUtil.getPlayer(((Duel) var2x).getP2()));
                        } else if (var2x instanceof BotDuel) {
                            return var2x.getBestOf()
                                    .getBotWins(PlayerUtil.getPlayer(((BotDuel) var2x).getP1()));
                        } else if (var2x instanceof PartyVsBots) {
                            PartyVsBots var4x = (PartyVsBots) var2x;
                            return var2x.getBestOf().getWins(var4x.getBotsBestOfId());
                        } else if (var2x instanceof PartySplit) {
                            PartySplit var3 = (PartySplit) var2x;
                            return var2x.getBestOf().getWins(var3.getTeam2BestOfId());
                        } else {
                            return null;
                        }
                    }
                });
        this.playerPlaceholders.put(
                "difficulty",
                var1x -> {
                    if (!(var1x.getFight() instanceof BotFight)) {
                        return null;
                    }
                    BotFight var2x = (BotFight) var1x.getFight();
                    String var3 = var2x.difficulty();
                    boolean var4x = false;
                    Iterator var5x = var2x.getBots().iterator();
                    if (var5x.hasNext()) {
                        PracticeBot var6x = (PracticeBot) var5x.next();
                        var4x = var6x.isLegacy();
                    }
                    if (var4x) {
                        return CitizensNPC.Difficulty.of(var3).getDisplayName();
                    }
                    BotSettings var7x = var2.getBotManager().getSettings().get(var3);
                    return var7x != null
                                    && var7x.getIcon() != null
                                    && var7x.getIcon().hasItemMeta()
                                    && var7x.getIcon().getItemMeta().hasDisplayName()
                            ? var7x.getIcon().getItemMeta().getDisplayName()
                            : var3;
                });
        this.playerPlaceholders.put("is_botfight", var0 -> var0.getFight() instanceof BotFight);
        this.playerPlaceholders.put(
                "enemy_team_owner",
                var0 -> {
                    Party var1x = var0.getParty();
                    return var1x != null && var1x.getOpponent() != null
                            ? var1x.getOpponent().getOwner()
                            : null;
                });
        this.playerPlaceholders.put(
                "enemy_team_members",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof PartyVsBots) {
                        return ((PartyVsBots) var1x).getBots().size();
                    } else if (var1x instanceof PartySplit) {
                        PartySplit var4x = (PartySplit) var1x;
                        boolean var5x = var4x.getTeam1().contains(var0.getPlayer().getName());
                        return var5x ? var4x.getTeam2().size() : var4x.getTeam1().size();
                    } else if (var1x instanceof PartyVsParty) {
                        PartyVsParty var2x = (PartyVsParty) var1x;
                        boolean var3 = var2x.getParty1() == var0.getParty();
                        return var3
                                ? var2x.getParty2().getMembersNames().size()
                                : var2x.getParty1().getMembersNames().size();
                    } else {
                        return null;
                    }
                });
        this.playerPlaceholders.put(
                "own_team_members",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof PartyVsBots) {
                        return ((PartyVsBots) var1x).getPlayers().size();
                    } else if (var1x instanceof PartySplit) {
                        PartySplit var4x = (PartySplit) var1x;
                        boolean var5x = var4x.getTeam1().contains(var0.getPlayer().getName());
                        return var5x ? var4x.getTeam1().size() : var4x.getTeam2().size();
                    } else if (var1x instanceof PartyVsParty) {
                        PartyVsParty var2x = (PartyVsParty) var1x;
                        boolean var3 = var2x.getParty2() == var0.getParty();
                        return var3
                                ? var2x.getParty2().getMembersNames().size()
                                : var2x.getParty1().getMembersNames().size();
                    } else {
                        return null;
                    }
                });
        this.playerPlaceholders.put(
                "own_team_left",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof PartyVsBots) {
                        return ((PartyVsBots) var1x).getAlivePlayers().size();
                    } else if (var1x instanceof PartySplit) {
                        PartySplit var4x = (PartySplit) var1x;
                        boolean var5x = var4x.getTeam1().contains(var0.getPlayer().getName());
                        return var5x ? var4x.getAlive1().size() : var4x.getAlive2().size();
                    } else if (var1x instanceof PartyVsParty) {
                        PartyVsParty var2x = (PartyVsParty) var1x;
                        boolean var3 = var2x.getParty2() == var0.getParty();
                        return var3 ? var2x.getPartyAlive2().size() : var2x.getPartyAlive1().size();
                    } else {
                        return null;
                    }
                });
        this.playerPlaceholders.put(
                "enemy_team_left",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof PartyVsBots) {
                        return ((PartyVsBots) var1x).getBotsAlive().size();
                    } else if (var1x instanceof PartySplit) {
                        PartySplit var4x = (PartySplit) var1x;
                        boolean var5x = var4x.getTeam1().contains(var0.getPlayer().getName());
                        return var5x ? var4x.getAlive2().size() : var4x.getAlive1().size();
                    } else if (var1x instanceof PartyVsParty) {
                        PartyVsParty var2x = (PartyVsParty) var1x;
                        boolean var3 = var2x.getParty1() == var0.getParty();
                        return var3 ? var2x.getPartyAlive2().size() : var2x.getPartyAlive1().size();
                    } else {
                        return var1x instanceof PartyFFA
                                ? ((PartyFFA) var1x).getAlive().size() - 1
                                : null;
                    }
                });
        this.playerPlaceholders.put(
                "team1_alive",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof PartyVsBots) {
                        return ((PartyVsBots) var1x).getAlivePlayers().size();
                    } else if (var1x instanceof PartySplit) {
                        return ((PartySplit) var1x).getAlive1().size();
                    } else {
                        return var1x instanceof PartyVsParty
                                ? ((PartyVsParty) var1x).getPartyAlive1().size()
                                : null;
                    }
                });
        this.playerPlaceholders.put(
                "team2_alive",
                var0 -> {
                    Fight var1x = var0.getFight();
                    if (var1x instanceof PartyVsBots) {
                        return ((PartyVsBots) var1x).getBotsAlive().size();
                    } else if (var1x instanceof PartySplit) {
                        return ((PartySplit) var1x).getAlive2().size();
                    } else {
                        return var1x instanceof PartyVsParty
                                ? ((PartyVsParty) var1x).getPartyAlive2().size()
                                : null;
                    }
                });
        this.playerPlaceholders.put(
                "ffa_players",
                var0 -> {
                    if (var0.getFight() instanceof FFAFight) {
                        FFAFight var1x = (FFAFight) var0.getFight();
                        return var1x.getPlayers().size();
                    } else {
                        return null;
                    }
                });
        this.playerPlaceholders.put("is_ffa", var0 -> var0.getFight() instanceof FFAFight);
        this.playerPlaceholders.put(
                "ffa_rollback",
                var1x -> {
                    if (var1x.getFight() instanceof FFAFight
                            && var1x.getFight().getArena().isBuild()) {
                        long var2x = var2.getFFAManager().nextReset() + StrikePractice.dateFix;
                        if (var2x < 0L) {
                            var2x = 0L;
                        }
                        return formatDuration(var2x);
                    } else {
                        return null;
                    }
                });
        this.playerPlaceholders.put(
                "is_cooldown",
                var0 -> {
                    for (String var4x : DefaultPlayerStats.COOLDOWN_EVENTS) {
                        boolean var5x = var0.getStats().isOnCooldown(var4x);
                        if (var5x) {
                            return true;
                        }
                    }
                    return false;
                });
        for (String var13 : DefaultPlayerStats.COOLDOWN_EVENTS) {
            this.playerPlaceholders.put(
                    "is_cooldown_" + var13, var1x -> var1x.getStats().isOnCooldown(var13));
            this.playerPlaceholders.put(
                    "cooldown_" + var13, var1x -> var1x.getStats().getCooldownString(var13));
        }
    }

    public static String formatDuration(long var0) {
        long var2 = TimeUnit.MILLISECONDS.toMinutes(var0);
        long var4 =
                TimeUnit.MILLISECONDS.toSeconds(var0)
                        - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(var0));
        StringBuilder var6 = new StringBuilder(5);
        if (var2 < 10L) {
            var6.append("0");
        }
        var6.append(var2).append(":");
        if (var4 < 10L) {
            var6.append("0");
        }
        var6.append(var4);
        return var6.toString();
    }

    private String replaceMappedPlaceholders(
            Player var1, Map<String, String> var2, String var3, String var4) {
        if (var3 == null) {
            var3 = "";
        }
        StringBuilder var5 = new StringBuilder(var4);
        int var6 = 0;
        while (var6 < var5.length()) {
            int var7 = var5.indexOf("<", var6);
            if (var7 == -1) {
                break;
            }
            int var8 = var5.indexOf(">", var7);
            if (var8 == -1) {
                break;
            }
            String var9 = var5.substring(var7 + 1, var8);
            String var10 = "<" + var3 + var9 + ">";
            String var11 = (String) var2.get(var10);
            if (var11 != null) {
                var5.replace(var7, var8 + 1, var11);
                var6 = var7 + var11.length();
            } else {
                var6 = var8 + 1;
            }
        }
        return PlaceholderAPIManager.getManager().handlePlaceHolders(var1, var5.toString());
    }

    public String replacePlaceholders(Player var1, String var2, String var3, boolean var4) {
        if (var4) {
            var2 = this.doCommonPlaceholders(var1, var2, var3);
        }
        StringBuilder var5 = new StringBuilder(var2);
        PlaceholderContext var6 = null;
        boolean var7 = !var3.isEmpty();
        int var8 = 0;
        while (var8 < var5.length()) {
            int var9 = var5.indexOf("<", var8);
            if (var9 == -1) {
                break;
            }
            int var10 = var5.indexOf(">", var9);
            if (var10 == -1) {
                break;
            }
            String var11 = var5.substring(var9 + 1, var10);
            if (var7 && var11.startsWith(var3)) {
                var11 = var11.substring(var3.length());
            }
            Function<PlaceholderContext, Object> var12 = this.playerPlaceholders.get(var11);
            if (var12 == null) {
                var8 = var10 + 1;
            } else {
                try {
                    if (var6 == null) {
                        var6 = PlaceholderContext.of(var1);
                    }
                    Object var13 = var12.apply(var6);
                    String var14 = var13 == null ? "[display=false]" : var13.toString();
                    var5.replace(var9, var10 + 1, var14);
                    var8 = var9 + var14.length();
                } catch (Exception var15) {
                    if (!this.failedPlaceholders.contains(var11)) {
                        Bukkit.getLogger()
                                .warning("Failed to do placeholder " + var11 + " for text " + var5);
                        this.failedPlaceholders.add(var11);
                        var15.printStackTrace();
                    }
                    var5.replace(var9, var10 + 1, "<invalid>");
                    var8 = var9 + 9;
                }
            }
        }
        return var5.toString();
    }

    public String doCommonPlaceholders(Player var1, String var2, String var3) {
        return this.replaceMappedPlaceholders(var1, this.getCommonPlaceholders(var3), var3, var2);
    }

    public Map<String, String> getCommonPlaceholders(String var1) {
        if (System.currentTimeMillis() - this.commonsUpdated > 1000L) {
            this.commonPlaceholders = this.computeCommonPlaceholders(var1);
            this.commonsUpdated = System.currentTimeMillis();
        }
        return this.commonPlaceholders;
    }

    private String getPingString(Player var1, StrikePractice var2) {
        int var3 = var2.getNMSProvider().getAccess().getPing(var1);
        return var3 < 1000 && var3 >= 0 ? String.valueOf(var3) : "n/a";
    }

    public Map<String, String> computeCommonPlaceholders(String var1) {
        StrikePractice var2 = StrikePractice.getInstance();
        Map var3 = AutomaticEventTask.getScheduledEvents();
        String var4 = null;
        int var5 = Integer.MAX_VALUE;
        AutomaticEventType var6 = null;
        Calendar var7 = TimeUtil.getCurrentCalendarTime();
        int var8 = var7.get(11) * 60 + var7.get(12);
        for (Entry var10 : (Iterable<Entry>) (var3.entrySet())) {
            int var11 =
                    Integer.parseInt(((String) var10.getKey()).split(":")[0]) * 60
                            + Integer.parseInt(((String) var10.getKey()).split(":")[1]);
            if (var11 < var8) {
                var11 += 1440;
            }
            if (var4 == null || var5 > var11) {
                var4 = (String) var10.getKey();
                var6 = (AutomaticEventType) var10.getValue();
                var5 = var11;
            }
        }
        HashMap var24 = new HashMap(300);
        if (var4 != null) {
            String[] var25 = var4.split(":");
            int var27 = Integer.parseInt(var25[0]);
            String var12 = var27 + ":" + var25[1];
            String var13 = var6 == null ? "none" : var6.toString();
            var24.put("<" + var1 + "next_event_time>", var12);
            var24.put("<" + var1 + "next_event_name>", var13);
        }
        int var26 = 0;
        int var28 = 0;
        int var29 = 0;
        int var30 = 0;
        int var14 = 0;
        int var15 = 0;
        int var16 = 0;
        HashMap var17 = new HashMap();
        HashMap var18 = new HashMap();
        var2.kits.forEach(
                var2x -> {
                    var17.put(var2x.getName(), 0);
                    var18.put(var2x.getName(), 0);
                });
        for (Player var20 : Bukkit.getOnlinePlayers()) {
            if (PermissionsManager.hasPermission(var20, Permission.STAFF)) {
                var26++;
            }
            Fight var21 = AbstractFight.getCurrentFight(var20);
            if (var21 != null) {
                var29++;
                if (var21 instanceof FFAFight) {
                    var16++;
                }
                if (var21.getKit() != null) {
                    String var22 = var21.getKit().getName();
                    int var23 = ((Number) var18.getOrDefault(var22, 0)).intValue();
                    var18.put(var22, var23 + 1);
                    if (var21.getKit().isElo()) {
                        var14++;
                    }
                }
            }
            if (var20.hasMetadata("StrikePracticeWaitingQueue")
                    || var20.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                var28++;
                BattleKit var40 = StrikePractice.getAPI().getQueuedKit(var20);
                if (var40 != null && var2.kits.contains(var40)) {
                    int var45 = ((Number) var17.getOrDefault(var40.getName(), 0)).intValue();
                    var17.put(var40.getName(), var45 + 1);
                }
            }
            if (var20.hasMetadata("StrikePracticeRankedQueue")
                    || var20.hasMetadata("StrikePractice2v2RankedQueue")) {
                var30++;
            }
            var15++;
        }
        var17.forEach(
                (var2x, var3x) ->
                        var24.put(
                                "<" + var1 + "in_queue_count_" + var2x + ">",
                                String.valueOf(var3x)));
        var18.forEach(
                (var2x, var3x) ->
                        var24.put(
                                "<" + var1 + "in_fight_count_" + var2x + ">",
                                String.valueOf(var3x)));
        var24.put("<" + var1 + "ffa_fight_total>", Integer.toString(var16));
        var24.put("<" + var1 + "last_report>", ReportHook.lastReport);
        var24.put("<" + var1 + "players>", String.valueOf(var15));
        var24.put("<" + var1 + "in_fight>", String.valueOf(var29));
        var24.put("<" + var1 + "in_ranked_fight>", String.valueOf(var14));
        var24.put("<" + var1 + "in_unranked_fight>", String.valueOf(var29 - var14));
        var24.put("<" + var1 + "in_queue>", String.valueOf(var28));
        var24.put("<" + var1 + "in_ranked_queue>", String.valueOf(var30));
        var24.put("<" + var1 + "in_unranked_queue>", String.valueOf(var28 - var30));
        var24.put("<" + var1 + "online_staff>", String.valueOf(var26));
        var24.put("<" + var1 + "tps>", String.valueOf(TPSUtil.get1MinTPSRounded()));
        var24.put("<" + var1 + "max_players>", String.valueOf(Bukkit.getMaxPlayers()));
        var24.put("<" + var1 + "time>", TimeUtil.getCurrentTime());
        var24.put(
                "<" + var1 + "arenas>", String.valueOf(var2.getArenasManager().getArenas().size()));
        for (Entry var33 : DefaultPlayerStats.getTopStats().entrySet()) {
            int var36 = 1;
            for (Entry var46 : (Iterable<Entry>) (((LinkedHashMap) var33.getValue()).entrySet())) {
                var24.put(
                        "<" + var1 + "top_" + (String) var33.getKey() + var36 + ">",
                        (String) var46.getKey());
                var24.put(
                        "<" + var1 + "top_" + (String) var33.getKey() + var36 + "_value>",
                        Integer.toString(((Double) var46.getValue()).intValue()));
                var36++;
            }
            while (var36 <= 10) {
                var24.put("<" + var1 + "top_" + (String) var33.getKey() + var36 + ">", "(none)");
                var24.put("<" + var1 + "top_" + (String) var33.getKey() + var36 + "_value>", "--");
                var36++;
            }
        }
        Map var32 = TopStatsCache.getTopStats().get("global_elo");
        if (var32 != null && var2.getRankManager() != null) {
            int var34 = 1;
            for (Double var42 : (Iterable<Double>) (var32.values())) {
                Rank var47 = var2.getRankManager().getRank(var42.intValue());
                if (var47 != null) {
                    var24.put("<" + var1 + "top_elo_rank" + var34 + ">", var47.getName());
                }
                var34++;
            }
            while (var34 <= 10) {
                var24.put("<" + var1 + "top_elo_rank" + var34 + ">", "(none)");
                var34++;
            }
        }
        int var35 = 0;
        for (Arena var43 : var2.getArenasManager().getArenas()) {
            if (!var43.isUsing() && !var43.needsRollback() && !var43.isFFA()) {
                var35++;
            }
        }
        if (var2.getFFAManager() != null) {
            for (Entry var44 : var2.getFFAManager().getArenaFights().entrySet()) {
                var24.put(
                        "<ffa_players_" + ((Arena) var44.getKey()).getOriginalName() + ">",
                        String.valueOf(((FFAFight) var44.getValue()).getPlayers().size()));
            }
        }
        var24.put("<" + var1 + "free_arenas>", String.valueOf(var35));
        return var24;
    }

    private String formatRoundsBar(int var1, int var2, String var3) {
        int var4 = (int) Math.ceil(var2 / 2.0);
        String var5 = "⬤";
        String var6 = "⬤";
        StringBuilder var7 = new StringBuilder(var3);
        for (int var8 = 0; var8 < var1; var8++) {
            var7.append("⬤");
        }
        var7.append(ChatColor.GRAY);
        for (int var9 = var1; var9 < var4; var9++) {
            var7.append("⬤");
        }
        return var7.toString();
    }
}
