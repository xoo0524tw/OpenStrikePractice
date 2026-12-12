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

    public final Map<String, Function<PlaceholderContext, Object>> playerPlaceholders = new HashMap<>();

    private final Set<String> failedPlaceholders = new HashSet<>();

    private long commonsUpdated;

    private final boolean mysqlEnabled = StrikePractice.getInstance().isMySQL;

    public Placeholders() {
        String unlimited =
                CommonUtil.translateColors(StrikePractice.getInstance().getConfiguration().getString("unlimited"));
        StrikePractice plugin = StrikePractice.getInstance();

        registerStats(plugin, unlimited);
        registerPlayerStatus(plugin);

        Function<PlaceholderContext, Object> eventKit = context -> {
            if (context.getEvent() != null && context.getEvent().getKit() != null) {
                return context.getEvent().getKit();
            }
            if (context.getFight() != null && context.getFight().getKit() != null) {
                return context.getFight().getKit();
            }
            Player player = context.getPlayer();
            QueueRunnable queueRunnable = null;
            if (context.getParty() != null) {
                if (player.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                    queueRunnable = PartyQueueRunnable.getRanked(player);
                    if (queueRunnable == null) {
                        for (Entry<BattleKit, Party> entry : PartyQueueManager.unrankedQueue.entrySet()) {
                            if (entry.getValue() != null && entry.getValue() == context.getParty()) {
                                return entry.getKey();
                            }
                        }
                    }
                }
            } else if (context.getPlayer().hasMetadata("StrikePracticeWaitingQueue")) {
                queueRunnable = DuelQueueRunnable.getRanked(player);
                if (queueRunnable == null) {
                    for (Entry<BattleKit, String> entry : QueueManager.eloQueue.entrySet()) {
                        if (entry.getValue() != null && entry.getValue().equals(player.getName())) {
                            return entry.getKey();
                        }
                    }
                }
            }
            return queueRunnable != null ? queueRunnable.getKit() : null;
        };
        registerQueue(plugin, eventKit);
        registerParticipants(plugin);
        registerEvents();
        registerArenaAndKit(eventKit);

        Function<PlaceholderContext, Object> resolveOpponent = context -> {
            Fight fight = context.getFight();
            if (fight instanceof Duel) {
                Duel duel = (Duel) fight;
                String opponentName = duel.getP1();
                if (opponentName.equals(context.getPlayer().getName())) {
                    opponentName = duel.getP2();
                }
                return opponentName;
            }
            if (fight instanceof BotDuel) {
                return ((BotDuel) fight).getBotName();
            }
            if (!(fight instanceof PartyVsParty)) {
                return null;
            }

            Party party = Party.getParty(context.getPlayer());
            if (party == null) {
                return null;
            }
            PartyVsParty partyVsParty = (PartyVsParty) fight;
            return partyVsParty.p1 == party ? partyVsParty.p2.getOwner() : partyVsParty.p1.getOwner();
        };
        Function<PlaceholderContext, Object> resolveOpponentPlayer = context -> {
            if (context.getFight() instanceof Duel) {
                Duel duel = (Duel) context.getFight();
                String opponentName = duel.getP1();
                if (opponentName.equals(context.getPlayer().getName())) {
                    opponentName = duel.getP2();
                }
                return PlayerUtil.getPlayer(opponentName);
            }
            if (!(context.getFight() instanceof BotDuel)) {
                return null;
            }

            PracticeBot practiceBot = ((BotDuel) context.getFight()).getP2();
            return practiceBot == null ? null : practiceBot.getBukkitEntity();
        };
        registerOpponents(plugin, resolveOpponent);
        registerCombat(resolveOpponentPlayer);
        registerRounds(resolveOpponent);
        registerTeams(plugin);
        registerSurvivalAndCooldowns(plugin);
    }

    private void registerStats(StrikePractice plugin, String unlimited) {
        this.playerPlaceholders.put("ping", context -> this.getPingString(context.getPlayer(), plugin));
        this.playerPlaceholders.put("kills", context -> context.getStats().getKills());
        this.playerPlaceholders.put("deaths", context -> context.getStats().getDeaths());
        this.playerPlaceholders.put("brackets_wins", context -> context.getStats().getBracketsWins());
        this.playerPlaceholders.put("lms_wins", context -> context.getStats().getLMSWins());
        this.playerPlaceholders.put("event_wins", context -> context.getStats().getEventWins());
        this.playerPlaceholders.put("party_vs_party_wins", context -> context.getStats().getPartyVsPartyWins());
        this.playerPlaceholders.put("player", context -> context.getPlayer().getName());
        this.playerPlaceholders.put("custom_name", context -> context.getPlayer().getCustomName());
        this.playerPlaceholders.put("display_name", context -> context.getPlayer().getDisplayName());
        this.playerPlaceholders.put("premiummatches", context -> context.getStats().getPremiumMatches());
        this.playerPlaceholders.put("cps", context -> ClicksPerSecond.getCPS(context.getPlayer()));
        this.playerPlaceholders.put("rankeds_left", context ->
                context.getStats().getRankedsLeft() > 1000 ? unlimited : context.getStats().getRankedsLeft());
        this.playerPlaceholders.put("unrankeds_left", context ->
                context.getStats().getUnrankedsLeft() > 1000 ? unlimited : context.getStats().getUnrankedsLeft());
        this.playerPlaceholders.put("supports_all_stats", context -> this.mysqlEnabled);
        this.playerPlaceholders.put("wins", context ->
                this.mysqlEnabled ? context.getStats().getWins().getAndRequestUpdate() : null);
        this.playerPlaceholders.put("win_streak", context ->
                this.mysqlEnabled ? context.getStats().getWinStreak().getAndRequestUpdate() : null);
        this.playerPlaceholders.put("losses", context ->
                this.mysqlEnabled ? context.getStats().getLosses().getAndRequestUpdate() : null);
        this.playerPlaceholders.put("wlr", context -> {
            if (!this.mysqlEnabled) {
                return null;
            }
            Integer wins = context.getStats().getWins().getAndRequestUpdate();
            Integer losses = context.getStats().getLosses().getAndRequestUpdate();
            if (wins == null || losses == null) {
                return null;
            }
            return losses == 0 ? wins : (double) wins.intValue() / losses.intValue();
        });
        this.playerPlaceholders.put("kdr", context ->
                TPSUtil.round(context.getStats().getKills() / Math.max(1.0, context.getStats().getDeaths()), 2));
        this.playerPlaceholders.put("limits_update", context -> {
            long remainingMillis = 86400000L - (System.currentTimeMillis() - context.getStats().getLimitsUpdated()
                    + StrikePractice.dateFix);
            return new SimpleDateFormat("HH:mm").format(new Date(remainingMillis));
        });
        this.playerPlaceholders.put("elo_rank", context -> {
            if (plugin.getRankManager() != null) {
                Rank rank = plugin.getRankManager().getRank(context.getPlayer());
                if (rank != null) {
                    return rank.getName();
                }
            }
            return "[display=false]";
        });
        this.playerPlaceholders.put("global_elo", context -> context.getStats().getGlobalElo());
        for (BattleKit kit : plugin.kits) {
            if (kit.isElo()) {
                this.playerPlaceholders.put("elo_" + kit.getName(), context -> context.getStats().getElo(kit));
            }
            this.playerPlaceholders.put("wins_" + kit.getName(), context ->
                    !this.mysqlEnabled ? null : context.getStats().getWins(kit).getAndRequestUpdate());
            this.playerPlaceholders.put("losses_" + kit.getName(), context ->
                    !this.mysqlEnabled ? null : context.getStats().getLosses(kit).getAndRequestUpdate());
            this.playerPlaceholders.put("win_streak_" + kit.getName(), context ->
                    !this.mysqlEnabled ? null : context.getStats().getWinStreak(kit).getAndRequestUpdate());
        }
    }

    private void registerPlayerStatus(StrikePractice plugin) {
        this.playerPlaceholders.put("is_party", context -> context.getParty() != null);
        this.playerPlaceholders.put("is_spectator",
                context -> plugin.getSpectatorHandler().isSpectator(context.getPlayer()));
        this.playerPlaceholders.put("scoreboard_mode", context -> PlaceholderMode.resolve(context.getPlayer()));
        this.playerPlaceholders.put("search_range1", context -> {
            Player player = context.getPlayer();
            QueueRunnable queueRunnable = null;
            if (context.getParty() != null) {
                if (player.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                    queueRunnable = PartyQueueRunnable.getRanked(player);
                }
            } else if (context.getPlayer().hasMetadata("StrikePracticeWaitingQueue")) {
                queueRunnable = DuelQueueRunnable.getRanked(player);
            }
            if (queueRunnable != null) {
                return queueRunnable.isAnyone() ? "-" : queueRunnable.getFromRange();
            }
            return "-";
        });
        this.playerPlaceholders.put("search_range2", context -> {
            Player player = context.getPlayer();
            QueueRunnable queueRunnable = null;
            if (context.getParty() != null) {
                if (player.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                    queueRunnable = PartyQueueRunnable.getRanked(player);
                }
            } else if (context.getPlayer().hasMetadata("StrikePracticeWaitingQueue")) {
                queueRunnable = DuelQueueRunnable.getRanked(player);
            }
            if (queueRunnable != null) {
                return queueRunnable.isAnyone() ? "-" : queueRunnable.getToRange();
            }
            return "-";
        });
    }

    private void registerQueue(StrikePractice plugin, Function<PlaceholderContext, Object> eventKit) {
        this.playerPlaceholders.put("kit", context -> {
            BattleKit kit = (BattleKit) eventKit.apply(context);
            return kit != null ? kit.getFancyName() : "none";
        });
        this.playerPlaceholders.put("is_in_queue", context -> {
            Player player = context.getPlayer();
            return player.hasMetadata("StrikePracticeWaitingQueue")
                    || player.hasMetadata("StrikePracticeWaiting2v2Queue");
        });
        this.playerPlaceholders.put("queuetype", context -> {
            if (context.getParty() != null) {
                PartyQueueRunnable partyQueueRunnable = PartyQueueRunnable.getRanked(context.getPlayer());
                if (partyQueueRunnable != null) {
                    return "Ranked";
                }
            }
            if (context.getPlayer().hasMetadata("StrikePracticeWaitingQueue")
                    && DuelQueueRunnable.getRanked(context.getPlayer()) != null) {
                return "Ranked";
            }
            return context.getFight() != null && context.getFight().getKit().isElo() ? "Ranked" : "Unranked";
        });
        this.playerPlaceholders.put("ranked", context -> {
            if (context.getParty() != null) {
                PartyQueueRunnable partyQueueRunnable = PartyQueueRunnable.getRanked(context.getPlayer());
                if (partyQueueRunnable != null) {
                    return true;
                }
            }
            if (context.getPlayer().hasMetadata("StrikePracticeWaitingQueue")
                    && DuelQueueRunnable.getRanked(context.getPlayer()) != null) {
                return true;
            }
            return context.getFight() != null && context.getFight().getKit() != null
                    ? context.getFight().getKit().isElo() : false;
        });
        this.playerPlaceholders.put("wait_time", context -> {
            if (context.getParty() != null) {
                MetadataValue metadataValue =
                        plugin.getMetadata(context.getPlayer(), "StrikePracticeWaiting2v2Queue");
                if (metadataValue != null && metadataValue.value() != null) {
                    return formatDuration(System.currentTimeMillis() - metadataValue.asLong()
                            + StrikePractice.dateFix);
                }
            }
            MetadataValue metadataValue = plugin.getMetadata(context.getPlayer(), "StrikePracticeWaitingQueue");
            return metadataValue != null && metadataValue.value() != null ? formatDuration(
                    System.currentTimeMillis() - metadataValue.asLong() + StrikePractice.dateFix) : "--:--";
        });
        this.playerPlaceholders.put("party_members",
                context -> context.isInParty() ? context.getParty().getMembersNames().size() : 0);
        this.playerPlaceholders.put("party_owner",
                context -> context.isInParty() ? context.getParty().getOwner() : "none");
        this.playerPlaceholders.put("enderpearl_cooldown", context -> {
            PearlListener pearlListener = plugin.getPearlListener();
            return pearlListener != null ? pearlListener.getCooldownFormatted(context.getPlayer()) : "--";
        });
        this.playerPlaceholders.put("is_enderpearl_cooldown", context -> {
            PearlListener pearlListener = plugin.getPearlListener();
            return pearlListener != null && pearlListener.hasCooldown(context.getPlayer());
        });
    }

    private void registerParticipants(StrikePractice plugin) {
        Function<PlaceholderContext, Object> firstParticipantName = context -> {
            if (context.getEvent() instanceof Sumo) {
                return ((Sumo) context.getEvent()).getP1();
            }
            return context.getEvent() instanceof Brackets ? ((Brackets) context.getEvent()).getP1() : "none";
        };
        Function<PlaceholderContext, Object> firstParticipant =
                context -> PlayerUtil.getPlayer((String) firstParticipantName.apply(context));
        this.playerPlaceholders.put("current_fight_player1", firstParticipantName::apply);
        this.playerPlaceholders.put("player1_cps", context -> {
            Player player = (Player) firstParticipant.apply(context);
            return player != null ? ClicksPerSecond.getCPS(player) : "none";
        });
        this.playerPlaceholders.put("player1_ping", context -> {
            Player player = (Player) firstParticipant.apply(context);
            return player != null ? this.getPingString(player, plugin) : "none";
        });
        Function<PlaceholderContext, Object> secondParticipantName = context -> {
            if (context.getEvent() instanceof Sumo) {
                return ((Sumo) context.getEvent()).getP2();
            }
            return context.getEvent() instanceof Brackets ? ((Brackets) context.getEvent()).getP2() : "none";
        };
        Function<PlaceholderContext, Object> secondParticipant =
                context -> PlayerUtil.getPlayer((String) secondParticipantName.apply(context));
        this.playerPlaceholders.put("current_fight_player2", secondParticipantName::apply);
        this.playerPlaceholders.put("player2_cps", context -> {
            Player player = (Player) secondParticipant.apply(context);
            return player != null ? ClicksPerSecond.getCPS(player) : null;
        });
        this.playerPlaceholders.put("player2_ping", context -> {
            Player player = (Player) secondParticipant.apply(context);
            return player != null ? this.getPingString(player, plugin) : null;
        });
        this.playerPlaceholders.put("total_duration", context ->
                context.getEvent() != null && context.getEvent().hasStarted() ? formatDuration(
                System.currentTimeMillis() - context.getEvent().getStartTime() + StrikePractice.dateFix) : null);
        this.playerPlaceholders.put("duration", context -> {
            if (context.getEvent() != null && context.getEvent().hasStarted()) {
                return formatDuration(context.getEvent().getPhaseDuration());
            }
            if (context.getFight() == null) {
                return null;
            }
            Fight fight = context.getFight();
            boolean endingSoon = fight.getDurationLimit() != null && fight.getDurationLimit().isEndingSoon();
            return (endingSoon ? ChatColor.RED : "") + formatDuration(fight.getDuration() + StrikePractice.dateFix);
        });
    }

    private void registerEvents() {
        this.playerPlaceholders.put("brackets_started",
                context -> context.getEvent() != null && context.getEvent().hasStarted());
        this.playerPlaceholders.put("sumo_started",
                context -> context.getEvent() != null && context.getEvent().hasStarted());
        this.playerPlaceholders.put("players_left",
                context -> context.getEvent() != null ? context.getEvent().getPlayersLeft() : 0);
        this.playerPlaceholders.put("total_players",
                context -> context.getEvent() != null ? context.getEvent().getTotalPlayers() : 0);
        this.playerPlaceholders.put("alive", context -> {
            if (context.getEvent() != null) {
                return context.getEvent().getPlayersLeft();
            }
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getAlivePlayers().size();
            }
            if (fight instanceof PartySplit) {
                return ((PartySplit) fight).getAlive1().size() + ((PartySplit) fight).getAlive2().size();
            }
            if (fight instanceof PartyVsParty) {
                return ((PartyVsParty) fight).getPartyAlive1().size()
                        + ((PartyVsParty) fight).getPartyAlive2().size();
            }
            if (fight instanceof PartyFFA) {
                return ((PartyFFA) fight).getAlive().size();
            }
            if (fight instanceof FFAFight) {
                return ((FFAFight) fight).getPlayers().size();
            }
            return !(fight instanceof Duel) && !(fight instanceof BotDuel)
                    ? 0 : (int) fight.getPlayersInFight().stream().filter(player -> !player.isDead()).count();
        });
        this.playerPlaceholders.put("lms_players",
                context -> context.getEvent() != null ? context.getEvent().getTotalPlayers() : 0);
        this.playerPlaceholders.put("koth_started",
                context -> context.getEvent() != null && context.getEvent().hasStarted());
        this.playerPlaceholders.put("timer", context -> {
            if (!(context.getEvent() instanceof KOTH) && !context.getEvent().hasStarted()) {
                return "--:--";
            }
            KOTH koth = (KOTH) context.getEvent();
            return formatDuration(koth.counter * 1000L + StrikePractice.dateFix);
        });
        this.playerPlaceholders.put("capper", context -> {
            if (!(context.getEvent() instanceof KOTH)) {
                return "no one";
            }
            KOTH koth = (KOTH) context.getEvent();
            return koth.capper != null && Bukkit.getPlayer(koth.capper) != null
                    ? Bukkit.getPlayer(koth.capper).getName() : "no one";
        });
        this.playerPlaceholders.put("capper_team", context -> {
            if (!(context.getEvent() instanceof KOTH)) {
                return "no one";
            }

            KOTH koth = (KOTH) context.getEvent();
            return koth.cappingTeam == null ? "none" : koth.getTeamName(koth.cappingTeam);
        });
        this.playerPlaceholders.put("juggernaut_started",
                context -> context.getEvent() != null && context.getEvent().hasStarted());
        this.playerPlaceholders.put("juggernaut", context -> {
            if (context.getEvent() instanceof Juggernaut) {
                Juggernaut juggernaut = (Juggernaut) context.getEvent();
                if (juggernaut.getJuggernautName() != null) {
                    return juggernaut.getJuggernautName();
                }
            }
            return "no one";
        });
        this.playerPlaceholders.put(
                "ended", context -> context.getFight() != null && context.getFight().hasEnded());
        this.playerPlaceholders.put("started", context ->
                context.getFight() != null && context.getFight().getStarted() > System.currentTimeMillis());
    }

    private void registerArenaAndKit(Function<PlaceholderContext, Object> eventKit) {
        this.playerPlaceholders.put("raw_arena", context -> context.getFight().getArena().getName());
        this.playerPlaceholders.put("arena", context -> {
            Fight fight = context.getFight();
            if (fight != null) {
                return fight.getArena().getDisplayName();
            }

            PvPEvent event = PvPEvent.getEvent(context.getPlayer());
            if (!(event instanceof KOTH)) {
                return event instanceof LMS ? "LMS" : null;
            }

            KOTH koth = (KOTH) event;
            Arena arena = koth.fight.getArena();
            return arena != null ? arena.getDisplayName() : "KOTH";
        });
        this.playerPlaceholders.put("raw_kit", context -> {
            BattleKit kit = (BattleKit) eventKit.apply(context);
            return kit == null ? null : kit.getName();
        });
        this.playerPlaceholders.put("build", context -> context.getFight().getKit().isBuild());
        this.playerPlaceholders.put("no_colors_kit", context -> {
            Object kit = this.playerPlaceholders.get("kit").apply(context);
            return kit != null ? ChatColor.stripColor(String.valueOf(kit)) : null;
        });
    }

    private void registerOpponents(StrikePractice plugin, Function<PlaceholderContext, Object> resolveOpponent) {
        this.playerPlaceholders.put("opponent", context -> {
            String formatted = (String) resolveOpponent.apply(context);
            return formatted != null ? formatted : "--";
        });
        this.playerPlaceholders.put("team", context -> null);
        for (int index = 1; index <= 20; index++) {
            int previousIndex = index - 1;
            this.playerPlaceholders.put("opponent" + index, context -> {
                if (context.getFight() == null) {
                    return "";
                }

                List<String> opponents = context.getFight().getOpponents(context.getPlayer());
                return opponents.size() > previousIndex ? opponents.get(previousIndex) : "[display=false]";
            });
            this.playerPlaceholders.put("teammate" + index, context -> {
                if (context.getFight() == null) {
                    return "";
                }

                List<String> teammates = context.getFight().getTeammates(context.getPlayer());
                return teammates.size() > previousIndex ? teammates.get(previousIndex) : "[display=false]";
            });
            this.playerPlaceholders.put("opponent_colored" + index, context -> {
                if (context.getFight() == null) {
                    return "";
                }

                List<String> opponents = context.getFight().getOpponents(context.getPlayer());
                if (!(opponents.size() > previousIndex)) {
                    return null;
                }

                String replacement = opponents.get(previousIndex);
                Player playerExact = Bukkit.getPlayerExact(replacement);
                return playerExact != null ? (AbstractFight.getCurrentFight(playerExact) == context.getFight()
                        ? ChatColor.RED : ChatColor.GRAY) + playerExact.getName() : replacement;
            });
            this.playerPlaceholders.put("teammate_colored" + index, context -> {
                if (context.getFight() == null) {
                    return "";
                }

                List<String> teammates = context.getFight().getTeammates(context.getPlayer());
                if (!(teammates.size() > previousIndex)) {
                    return null;
                }

                String replacement = teammates.get(previousIndex);
                Player playerExact = Bukkit.getPlayerExact(replacement);
                return playerExact != null ? (AbstractFight.getCurrentFight(playerExact) == context.getFight()
                        ? ChatColor.GREEN : ChatColor.GRAY) + playerExact.getName() : replacement;
            });
        }
        this.playerPlaceholders.put("opponent_cps", context -> {
            String playerName = (String) resolveOpponent.apply(context);
            Player player = PlayerUtil.getPlayer(playerName);
            return playerName != null && player != null ? ClicksPerSecond.getCPS(player) : "[display=false]";
        });
        this.playerPlaceholders.put("opponent_ping", context -> {
            String playerName = (String) resolveOpponent.apply(context);
            Player player = PlayerUtil.getPlayer(playerName);
            return playerName != null && player != null ? this.getPingString(player, plugin) : "[display=false]";
        });
        this.playerPlaceholders.put("opponent_elo", context -> {
            String playerName = (String) resolveOpponent.apply(context);
            if (playerName != null) {
                Player player = PlayerUtil.getPlayer(playerName);
                if (player != null) {
                    DefaultPlayerStats stats = DefaultPlayerStats.getStats(player.getUniqueId(), false, false);
                    return String.valueOf(stats.getGlobalElo());
                }
            }
            return null;
        });
        this.playerPlaceholders.put("opponent_rank", context -> {
            if (plugin.getRankManager() != null) {
                String playerName = (String) resolveOpponent.apply(context);
                Player player = PlayerUtil.getPlayer(playerName);
                Rank rank = plugin.getRankManager().getRank(player);
                if (rank != null) {
                    return rank.getName();
                }
            }
            return "[display=false]";
        });
    }

    private void registerCombat(Function<PlaceholderContext, Object> resolveOpponentPlayer) {
        this.playerPlaceholders.put("hits", context -> {
            Fight fight = context.getFight();
            return fight == null ? null : fight.getStatistics(context.getPlayer()).getHits();
        });
        this.playerPlaceholders.put("hits_opponent", context -> {
            Player player = (Player) resolveOpponentPlayer.apply(context);
            Fight fight = context.getFight();
            if (fight == null) {
                return null;
            }
            return player != null ? fight.getStatistics(player).getHits() : null;
        });
        this.playerPlaceholders.put("hits_difference", context -> {
            int hits = (Integer) this.playerPlaceholders.get("hits").apply(context);
            Object hitsOpponent = this.playerPlaceholders.get("hits_opponent").apply(context);
            int wins = hitsOpponent == null ? 0 : (Integer) hitsOpponent;
            int remaining = hits - wins;
            return remaining >= 0 ? ChatColor.GREEN + "+" + remaining : ChatColor.RED.toString() + remaining;
        });
        this.playerPlaceholders.put("is_boxing",
                context -> context.getFight() != null && context.getFight().getKit().isBoxing());
        this.playerPlaceholders.put("is_bedwars",
                context -> context.getFight() != null && context.getFight().getKit().isBedwars());
        this.playerPlaceholders.put("is_bridges",
                context -> context.getFight() != null && context.getFight().getKit().isBridges());
        this.playerPlaceholders.put("is_own_bed_broken", context -> {
            Fight fight = context.getFight();
            if (!(fight instanceof Duel)) {
                return null;
            }
            Duel duel = (Duel) fight;
            int teamNumber = BedWars.getTeamNumber(context.getPlayer(), fight);
            if (teamNumber == 1) {
                return duel.isBed1Broken();
            }
            return teamNumber == 2 ? duel.isBed2Broken() : null;
        });
        this.playerPlaceholders.put("own_bed_broken", context -> {
            Object isOwnBedBroken = this.playerPlaceholders.get("is_own_bed_broken").apply(context);
            if (isOwnBedBroken == null) {
                return null;
            }
            return (Boolean) isOwnBedBroken ? ChatColor.RED + "❌" : ChatColor.GREEN + "✔️";
        });
        this.playerPlaceholders.put("is_enemy_bed_broken", context -> {
            Fight fight = context.getFight();
            if (!(fight instanceof Duel)) {
                return null;
            }
            Duel duel = (Duel) fight;
            int teamNumber = BedWars.getTeamNumber(context.getPlayer(), fight);
            if (teamNumber == 1) {
                return duel.isBed2Broken();
            }
            return teamNumber == 2 ? duel.isBed1Broken() : null;
        });
        this.playerPlaceholders.put("enemy_bed_broken", context -> {
            Object isEnemyBedBroken = this.playerPlaceholders.get("is_enemy_bed_broken").apply(context);
            if (isEnemyBedBroken == null) {
                return null;
            }
            return (Boolean) isEnemyBedBroken ? ChatColor.RED + "❌" : ChatColor.GREEN + "✔️";
        });
    }

    private void registerRounds(Function<PlaceholderContext, Object> resolveOpponent) {
        this.playerPlaceholders.put("is_bestof", context ->
                context.getFight() instanceof BestOfFight && ((BestOfFight) context.getFight()).getBestOf() != null
                ? ((BestOfFight) context.getFight()).getBestOf().getRounds() > 1 : false);
        this.playerPlaceholders.put("total_rounds", context ->
                context.getFight() instanceof BestOfFight && ((BestOfFight) context.getFight()).getBestOf() != null
                ? ((BestOfFight) context.getFight()).getBestOf().getRounds() : null);
        this.playerPlaceholders.put("round", context -> context.getFight() instanceof BestOfFight
                && ((BestOfFight) context.getFight()).getBestOf() != null
                ? ((BestOfFight) context.getFight()).getBestOf().getCurrentRound() : null);
        this.playerPlaceholders.put("own_wins", context -> context.getFight() instanceof BestOfFight
                && ((BestOfFight) context.getFight()).getBestOf() != null ? ((BestOfFight) context.getFight())
                .getBestOf().getWins(context.getPlayer()) : null);
        this.playerPlaceholders.put("opponent_wins_circles", context -> {
            Function<PlaceholderContext, Object> opponentWins = this.playerPlaceholders.get("opponent_wins");
            Object opponentWinsValue = opponentWins == null ? null : opponentWins.apply(context);
            int winCount = opponentWinsValue == null ? 0 : (Integer) opponentWinsValue;
            Function<PlaceholderContext, Object> totalRounds = this.playerPlaceholders.get("total_rounds");
            Object totalRoundsValue = totalRounds == null ? null : totalRounds.apply(context);
            int roundCount = totalRoundsValue == null ? 0 : (Integer) totalRoundsValue;
            return this.formatRoundsBar(winCount, roundCount,
                    BedWars.getOpponentColor(context.getPlayer()).toString());
        });
        this.playerPlaceholders.put("own_wins_circles", context -> {
            Function<PlaceholderContext, Object> ownWins = this.playerPlaceholders.get("own_wins");
            Object ownWinsValue = ownWins == null ? null : ownWins.apply(context);
            int winCount = ownWinsValue == null ? 0 : (Integer) ownWinsValue;
            Function<PlaceholderContext, Object> totalRounds = this.playerPlaceholders.get("total_rounds");
            Object totalRoundsValue = totalRounds == null ? null : totalRounds.apply(context);
            int roundCount = totalRoundsValue == null ? 0 : (Integer) totalRoundsValue;
            return this.formatRoundsBar(winCount, roundCount,
                    BedWars.getTeamColor(context.getPlayer()).toString());
        });
        this.playerPlaceholders.put("opponent_wins", context -> {
            if (context.getFight() instanceof BestOfFight) {
                BestOfFight bestOfFight = (BestOfFight) context.getFight();
                if (bestOfFight.getBestOf() == null) {
                    return null;
                }
                if (bestOfFight instanceof BotDuel) {
                    return bestOfFight.getBestOf()
                            .getBotWins(PlayerUtil.getPlayer(((BotDuel) bestOfFight).getP1()));
                }
                if (bestOfFight instanceof PartyVsBots) {
                    return bestOfFight.getBestOf().getBotWins(null);
                }
                if (bestOfFight instanceof PartySplit) {
                    PartySplit partySplit = (PartySplit) bestOfFight;
                    boolean firstTeam = partySplit.getTeam1().contains(context.getPlayer().getName());
                    return bestOfFight.getBestOf().getWins(firstTeam ? partySplit.getTeam2BestOfId()
                            : partySplit.getTeam1BestOfId());
                }
                Player player = PlayerUtil.getPlayer((String) resolveOpponent.apply(context));
                if (bestOfFight.getBestOf() != null && player != null) {
                    return bestOfFight.getBestOf().getWins(player);
                }
            }
            return null;
        });
        this.playerPlaceholders.put("team1_wins", context -> {
            Fight fight = context.getFight();
            if (!(fight instanceof BestOfFight)) {
                return null;
            }
            BestOfFight bestOfFight = (BestOfFight) fight;
            if (bestOfFight.getBestOf() == null) {
                return null;
            }
            if (bestOfFight instanceof Duel) {
                return bestOfFight.getBestOf().getWins(PlayerUtil.getPlayer(((Duel) bestOfFight).getP1()));
            }
            if (bestOfFight instanceof BotDuel) {
                return bestOfFight.getBestOf().getWins(PlayerUtil.getPlayer(((BotDuel) bestOfFight).getP1()));
            }
            if (bestOfFight instanceof PartyVsBots) {
                PartyVsBots partyVsBots = (PartyVsBots) bestOfFight;
                return bestOfFight.getBestOf().getWins(partyVsBots.getPartyBestOfId());
            }
            if (!(bestOfFight instanceof PartySplit)) {
                return null;
            }

            PartySplit partySplit = (PartySplit) bestOfFight;
            return bestOfFight.getBestOf().getWins(partySplit.getTeam1BestOfId());
        });
        this.playerPlaceholders.put("team2_wins", context -> {
            Fight fight = context.getFight();
            if (!(fight instanceof BestOfFight)) {
                return null;
            }
            BestOfFight bestOfFight = (BestOfFight) fight;
            if (bestOfFight.getBestOf() == null) {
                return null;
            }
            if (bestOfFight instanceof Duel) {
                return bestOfFight.getBestOf().getWins(PlayerUtil.getPlayer(((Duel) bestOfFight).getP2()));
            }
            if (bestOfFight instanceof BotDuel) {
                return bestOfFight.getBestOf().getBotWins(PlayerUtil.getPlayer(((BotDuel) bestOfFight).getP1()));
            }
            if (bestOfFight instanceof PartyVsBots) {
                PartyVsBots partyVsBots = (PartyVsBots) bestOfFight;
                return bestOfFight.getBestOf().getWins(partyVsBots.getBotsBestOfId());
            }
            if (!(bestOfFight instanceof PartySplit)) {
                return null;
            }

            PartySplit partySplit = (PartySplit) bestOfFight;
            return bestOfFight.getBestOf().getWins(partySplit.getTeam2BestOfId());
        });
    }

    private void registerTeams(StrikePractice plugin) {
        this.playerPlaceholders.put("difficulty", context -> {
            if (!(context.getFight() instanceof BotFight)) {
                return null;
            }
            BotFight botFight = (BotFight) context.getFight();
            String difficulty = botFight.difficulty();
            boolean legacy = false;
            Iterator<PracticeBot> iterator = botFight.getBots().iterator();
            if (iterator.hasNext()) {
                PracticeBot practiceBot = iterator.next();
                legacy = practiceBot.isLegacy();
            }
            if (legacy) {
                return CitizensNPC.Difficulty.of(difficulty).getDisplayName();
            }
            BotSettings botSettings = plugin.getBotManager().getSettings().get(difficulty);
            return botSettings != null && botSettings.getIcon() != null && botSettings.getIcon().hasItemMeta()
                    && botSettings.getIcon().getItemMeta().hasDisplayName()
                    ? botSettings.getIcon().getItemMeta().getDisplayName() : difficulty;
        });
        this.playerPlaceholders.put("is_botfight", context -> context.getFight() instanceof BotFight);
        this.playerPlaceholders.put("enemy_team_owner", context -> {
            Party party = context.getParty();
            return party != null && party.getOpponent() != null ? party.getOpponent().getOwner() : null;
        });
        this.playerPlaceholders.put("enemy_team_members", context -> {
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getBots().size();
            }
            if (fight instanceof PartySplit) {
                PartySplit partySplit = (PartySplit) fight;
                boolean firstTeam = partySplit.getTeam1().contains(context.getPlayer().getName());
                return firstTeam ? partySplit.getTeam2().size() : partySplit.getTeam1().size();
            }
            if (!(fight instanceof PartyVsParty)) {
                return null;
            }

            PartyVsParty partyVsParty = (PartyVsParty) fight;
            boolean inFirstParty = partyVsParty.getParty1() == context.getParty();
            return inFirstParty ? partyVsParty.getParty2().getMembersNames().size()
                    : partyVsParty.getParty1().getMembersNames().size();
        });
        this.playerPlaceholders.put("own_team_members", context -> {
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getPlayers().size();
            }
            if (fight instanceof PartySplit) {
                PartySplit partySplit = (PartySplit) fight;
                boolean firstTeam = partySplit.getTeam1().contains(context.getPlayer().getName());
                return firstTeam ? partySplit.getTeam1().size() : partySplit.getTeam2().size();
            }
            if (!(fight instanceof PartyVsParty)) {
                return null;
            }

            PartyVsParty partyVsParty = (PartyVsParty) fight;
            boolean inSecondParty = partyVsParty.getParty2() == context.getParty();
            return inSecondParty ? partyVsParty.getParty2().getMembersNames().size()
                    : partyVsParty.getParty1().getMembersNames().size();
        });
        this.playerPlaceholders.put("own_team_left", context -> {
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getAlivePlayers().size();
            }
            if (fight instanceof PartySplit) {
                PartySplit partySplit = (PartySplit) fight;
                boolean firstTeam = partySplit.getTeam1().contains(context.getPlayer().getName());
                return firstTeam ? partySplit.getAlive1().size() : partySplit.getAlive2().size();
            }
            if (!(fight instanceof PartyVsParty)) {
                return null;
            }

            PartyVsParty partyVsParty = (PartyVsParty) fight;
            boolean inSecondParty = partyVsParty.getParty2() == context.getParty();
            return inSecondParty ? partyVsParty.getPartyAlive2().size() : partyVsParty.getPartyAlive1().size();
        });
        this.playerPlaceholders.put("enemy_team_left", context -> {
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getBotsAlive().size();
            }
            if (fight instanceof PartySplit) {
                PartySplit partySplit = (PartySplit) fight;
                boolean firstTeam = partySplit.getTeam1().contains(context.getPlayer().getName());
                return firstTeam ? partySplit.getAlive2().size() : partySplit.getAlive1().size();
            }
            if (fight instanceof PartyVsParty) {
                PartyVsParty partyVsParty = (PartyVsParty) fight;
                boolean inFirstParty = partyVsParty.getParty1() == context.getParty();
                return inFirstParty ? partyVsParty.getPartyAlive2().size() : partyVsParty.getPartyAlive1().size();
            }
            return fight instanceof PartyFFA ? ((PartyFFA) fight).getAlive().size() - 1 : null;
        });
    }

    private void registerSurvivalAndCooldowns(StrikePractice plugin) {
        this.playerPlaceholders.put("team1_alive", context -> {
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getAlivePlayers().size();
            }
            if (fight instanceof PartySplit) {
                return ((PartySplit) fight).getAlive1().size();
            }
            return fight instanceof PartyVsParty ? ((PartyVsParty) fight).getPartyAlive1().size() : null;
        });
        this.playerPlaceholders.put("team2_alive", context -> {
            Fight fight = context.getFight();
            if (fight instanceof PartyVsBots) {
                return ((PartyVsBots) fight).getBotsAlive().size();
            }
            if (fight instanceof PartySplit) {
                return ((PartySplit) fight).getAlive2().size();
            }
            return fight instanceof PartyVsParty ? ((PartyVsParty) fight).getPartyAlive2().size() : null;
        });
        this.playerPlaceholders.put("ffa_players", context -> {
            if (!(context.getFight() instanceof FFAFight)) {
                return null;
            }

            FFAFight ffaFight = (FFAFight) context.getFight();
            return ffaFight.getPlayers().size();
        });
        this.playerPlaceholders.put("is_ffa", context -> context.getFight() instanceof FFAFight);
        this.playerPlaceholders.put("ffa_rollback", context -> {
            if (!(context.getFight() instanceof FFAFight && context.getFight().getArena().isBuild())) {
                return null;
            }

            long nextReset = plugin.getFFAManager().nextReset() + StrikePractice.dateFix;
            if (nextReset < 0L) {
                nextReset = 0L;
            }
            return formatDuration(nextReset);
        });
        this.playerPlaceholders.put("is_cooldown", context -> {
            for (String playerName : DefaultPlayerStats.COOLDOWN_EVENTS) {
                boolean isOnCooldown = context.getStats().isOnCooldown(playerName);
                if (isOnCooldown) {
                    return true;
                }
            }
            return false;
        });
        for (String playerName : DefaultPlayerStats.COOLDOWN_EVENTS) {
            this.playerPlaceholders.put("is_cooldown_" + playerName,
                    context -> context.getStats().isOnCooldown(playerName));
            this.playerPlaceholders.put("cooldown_" + playerName,
                    context -> context.getStats().getCooldownString(playerName));
        }
    }

    public static String formatDuration(long duration) {
        long minutes = TimeUnit.MILLISECONDS.toMinutes(duration);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(duration)
                - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(duration));
        StringBuilder builder = new StringBuilder(5);
        if (minutes < 10L) {
            builder.append("0");
        }
        builder.append(minutes).append(":");
        if (seconds < 10L) {
            builder.append("0");
        }
        builder.append(seconds);
        return builder.toString();
    }

    private String replaceMappedPlaceholders(
            Player player, Map<String, String> placeholders, String prefix, String text) {
        if (prefix == null) {
            prefix = "";
        }
        StringBuilder builder = new StringBuilder(text);
        int cursor = 0;
        while (cursor < builder.length()) {
            int openingIndex = builder.indexOf("<", cursor);
            if (openingIndex == -1) {
                break;
            }
            int closingIndex = builder.indexOf(">", openingIndex);
            if (closingIndex == -1) {
                break;
            }
            String name = builder.substring(openingIndex + 1, closingIndex);
            String token = "<" + prefix + name + ">";
            String replacement = placeholders.get(token);
            if (replacement != null) {
                builder.replace(openingIndex, closingIndex + 1, replacement);
                cursor = openingIndex + replacement.length();
            } else {
                cursor = closingIndex + 1;
            }
        }
        return PlaceholderAPIManager.getManager().handlePlaceHolders(player, builder.toString());
    }

    public String replacePlaceholders(Player player, String text, String prefix, boolean processCommon) {
        if (processCommon) {
            text = this.doCommonPlaceholders(player, text, prefix);
        }
        StringBuilder builder = new StringBuilder(text);
        PlaceholderContext context = null;
        boolean hasPrefix = !prefix.isEmpty();
        int cursor = 0;
        while (cursor < builder.length()) {
            int openingIndex = builder.indexOf("<", cursor);
            if (openingIndex == -1) {
                break;
            }
            int closingIndex = builder.indexOf(">", openingIndex);
            if (closingIndex == -1) {
                break;
            }
            String name = builder.substring(openingIndex + 1, closingIndex);
            if (hasPrefix && name.startsWith(prefix)) {
                name = name.substring(prefix.length());
            }
            Function<PlaceholderContext, Object> resolver = this.playerPlaceholders.get(name);
            if (resolver == null) {
                cursor = closingIndex + 1;
            } else {
                try {
                    if (context == null) {
                        context = PlaceholderContext.of(player);
                    }
                    Object resolved = resolver.apply(context);
                    String replacement = resolved == null ? "[display=false]" : resolved.toString();
                    builder.replace(openingIndex, closingIndex + 1, replacement);
                    cursor = openingIndex + replacement.length();
                } catch (Exception failure) {
                    if (!this.failedPlaceholders.contains(name)) {
                        Bukkit.getLogger().warning("Failed to do placeholder " + name + " for text " + builder);
                        this.failedPlaceholders.add(name);
                        failure.printStackTrace();
                    }
                    builder.replace(openingIndex, closingIndex + 1, "<invalid>");
                    cursor = openingIndex + 9;
                }
            }
        }
        return builder.toString();
    }

    public String doCommonPlaceholders(Player player, String text, String prefix) {
        return this.replaceMappedPlaceholders(player, this.getCommonPlaceholders(prefix), prefix, text);
    }

    public Map<String, String> getCommonPlaceholders(String prefix) {
        if (System.currentTimeMillis() - this.commonsUpdated > 1000L) {
            this.commonPlaceholders = this.computeCommonPlaceholders(prefix);
            this.commonsUpdated = System.currentTimeMillis();
        }
        return this.commonPlaceholders;
    }

    private String getPingString(Player player, StrikePractice plugin) {
        int ping = plugin.getNMSProvider().getAccess().getPing(player);
        return ping < 1000 && ping >= 0 ? String.valueOf(ping) : "n/a";
    }

    public Map<String, String> computeCommonPlaceholders(String prefix) {
        StrikePractice plugin = StrikePractice.getInstance();
        Map<String, AutomaticEventType> scheduledEvents = AutomaticEventTask.getScheduledEvents();
        String nextEvent = null;
        int minutesUntilEvent = Integer.MAX_VALUE;
        AutomaticEventType automaticEventType = null;
        Calendar calendar = TimeUtil.getCurrentCalendarTime();
        int currentMinutes = calendar.get(11) * 60 + calendar.get(12);
        for (Entry<String, AutomaticEventType> entry : scheduledEvents.entrySet()) {
            int scheduledMinutes = Integer.parseInt((entry.getKey()).split(":")[0]) * 60
                    + Integer.parseInt((entry.getKey()).split(":")[1]);
            if (scheduledMinutes < currentMinutes) {
                scheduledMinutes += 1440;
            }
            if (nextEvent == null || minutesUntilEvent > scheduledMinutes) {
                nextEvent = entry.getKey();
                automaticEventType = entry.getValue();
                minutesUntilEvent = scheduledMinutes;
            }
        }
        HashMap<String, String> replacements = new HashMap<>(300);
        if (nextEvent != null) {
            String[] parts = nextEvent.split(":");
            int hour = Integer.parseInt(parts[0]);
            String time = hour + ":" + parts[1];
            String eventName = automaticEventType == null ? "none" : automaticEventType.toString();
            replacements.put("<" + prefix + "next_event_time>", time);
            replacements.put("<" + prefix + "next_event_name>", eventName);
        }
        int onlineStaff = 0;
        int queuedPlayers = 0;
        int fightingPlayers = 0;
        int rankedQueuePlayers = 0;
        int rankedFightPlayers = 0;
        int onlineCount = 0;
        int ffaPlayers = 0;
        HashMap<String, Integer> queueCounts = new HashMap<>();
        HashMap<String, Integer> fightCounts = new HashMap<>();
        plugin.kits.forEach(kit -> {
            queueCounts.put(kit.getName(), 0);
            fightCounts.put(kit.getName(), 0);
        });
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (PermissionsManager.hasPermission(onlinePlayer, Permission.STAFF)) {
                onlineStaff++;
            }
            Fight fight = AbstractFight.getCurrentFight(onlinePlayer);
            if (fight != null) {
                fightingPlayers++;
                if (fight instanceof FFAFight) {
                    ffaPlayers++;
                }
                if (fight.getKit() != null) {
                    String name = fight.getKit().getName();
                    int queuedCount = ((Number) fightCounts.getOrDefault(name, 0)).intValue();
                    fightCounts.put(name, queuedCount + 1);
                    if (fight.getKit().isElo()) {
                        rankedFightPlayers++;
                    }
                }
            }
            if (onlinePlayer.hasMetadata("StrikePracticeWaitingQueue")
                    || onlinePlayer.hasMetadata("StrikePracticeWaiting2v2Queue")) {
                queuedPlayers++;
                BattleKit queuedKit = StrikePractice.getAPI().getQueuedKit(onlinePlayer);
                if (queuedKit != null && plugin.kits.contains(queuedKit)) {
                    int fightingCount = ((Number) queueCounts.getOrDefault(queuedKit.getName(), 0)).intValue();
                    queueCounts.put(queuedKit.getName(), fightingCount + 1);
                }
            }
            if (onlinePlayer.hasMetadata("StrikePracticeRankedQueue")
                    || onlinePlayer.hasMetadata("StrikePractice2v2RankedQueue")) {
                rankedQueuePlayers++;
            }
            onlineCount++;
        }
        queueCounts.forEach((kitName, count) -> replacements.put("<" + prefix + "in_queue_count_" + kitName + ">",
                String.valueOf(count)));
        fightCounts.forEach((kitName, count) -> replacements.put("<" + prefix + "in_fight_count_" + kitName + ">",
                String.valueOf(count)));
        replacements.put("<" + prefix + "ffa_fight_total>", Integer.toString(ffaPlayers));
        replacements.put("<" + prefix + "last_report>", ReportHook.lastReport);
        replacements.put("<" + prefix + "players>", String.valueOf(onlineCount));
        replacements.put("<" + prefix + "in_fight>", String.valueOf(fightingPlayers));
        replacements.put("<" + prefix + "in_ranked_fight>", String.valueOf(rankedFightPlayers));
        replacements.put("<" + prefix + "in_unranked_fight>", String.valueOf(fightingPlayers - rankedFightPlayers));
        replacements.put("<" + prefix + "in_queue>", String.valueOf(queuedPlayers));
        replacements.put("<" + prefix + "in_ranked_queue>", String.valueOf(rankedQueuePlayers));
        replacements.put("<" + prefix + "in_unranked_queue>", String.valueOf(queuedPlayers - rankedQueuePlayers));
        replacements.put("<" + prefix + "online_staff>", String.valueOf(onlineStaff));
        replacements.put("<" + prefix + "tps>", String.valueOf(TPSUtil.get1MinTPSRounded()));
        replacements.put("<" + prefix + "max_players>", String.valueOf(Bukkit.getMaxPlayers()));
        replacements.put("<" + prefix + "time>", TimeUtil.getCurrentTime());
        replacements.put("<" + prefix + "arenas>", String.valueOf(plugin.getArenasManager().getArenas().size()));
        for (Entry<String, LinkedHashMap<String, Double>> entry : DefaultPlayerStats.getTopStats().entrySet()) {
            int rank = 1;
            for (Entry<String, Double> currentEntry : entry.getValue().entrySet()) {
                replacements.put("<" + prefix + "top_" + entry.getKey() + rank + ">",
                        currentEntry.getKey());
                replacements.put("<" + prefix + "top_" + entry.getKey() + rank + "_value>",
                        Integer.toString(currentEntry.getValue().intValue()));
                rank++;
            }
            while (rank <= 10) {
                replacements.put("<" + prefix + "top_" + entry.getKey() + rank + ">", "(none)");
                replacements.put("<" + prefix + "top_" + entry.getKey() + rank + "_value>", "--");
                rank++;
            }
        }
        Map<String, Double> topStats = TopStatsCache.getTopStats().get("global_elo");
        if (topStats != null && plugin.getRankManager() != null) {
            int rank = 1;
            for (Double ratio : topStats.values()) {
                Rank playerRank = plugin.getRankManager().getRank(ratio.intValue());
                if (playerRank != null) {
                    replacements.put("<" + prefix + "top_elo_rank" + rank + ">", playerRank.getName());
                }
                rank++;
            }
            while (rank <= 10) {
                replacements.put("<" + prefix + "top_elo_rank" + rank + ">", "(none)");
                rank++;
            }
        }
        int position = 0;
        for (Arena arena : plugin.getArenasManager().getArenas()) {
            if (!arena.isUsing() && !arena.needsRollback() && !arena.isFFA()) {
                position++;
            }
        }
        if (plugin.getFFAManager() != null) {
            for (Entry<Arena, FFAFight> entry : plugin.getFFAManager().getArenaFights().entrySet()) {
                replacements.put("<ffa_players_" + (entry.getKey()).getOriginalName() + ">",
                        String.valueOf(entry.getValue().getPlayers().size()));
            }
        }
        replacements.put("<" + prefix + "free_arenas>", String.valueOf(position));
        return replacements;
    }

    private String formatRoundsBar(int roundsWon, int bestOf, String prefix) {
        int winsRequired = (int) Math.ceil(bestOf / 2.0);
        StringBuilder builder = new StringBuilder(prefix);
        for (int index = 0; index < roundsWon; index++) {
            builder.append("⬤");
        }
        builder.append(ChatColor.GRAY);
        for (int i = roundsWon; i < winsRequired; i++) {
            builder.append("⬤");
        }
        return builder.toString();
    }
}
