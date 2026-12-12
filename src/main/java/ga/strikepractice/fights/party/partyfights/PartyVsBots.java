package ga.strikepractice.fights.party.partyfights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.events.PartyVsBotsEndEvent;
import ga.strikepractice.events.PartyVsBotsStartEvent;
import ga.strikepractice.events.RoundEndEvent;
import ga.strikepractice.events.RoundStartEvent;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.BotFight;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.duel.BestOfFight;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.Metadatable;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@APIClass
public class PartyVsBots extends AbstractFight implements BotFight, BestOfFight, PartyFight {
    private final StrikePractice plugin;
    private final UUID partyBestOfId;
    private final UUID botsBestOfId;
    private final Party party;

    private final Map<PracticeBot, Boolean> botsAlive = new HashMap<>();

    private final Set<String> playersAlive = new HashSet<>();

    private boolean cancelled;
    private boolean ended;
    private String difficulty;
    private BestOf bestOf;
    private boolean breaktime;

    private final Set<String> participants = new LinkedHashSet<>();

    public PartyVsBots(StrikePractice plugin, Party party, BattleKit kit) {
        this.plugin = plugin;
        this.party = party;
        this.kit = kit;
        this.partyBestOfId = UUID.randomUUID();
        this.botsBestOfId = UUID.randomUUID();
        if (kit != null) {
            this.bestOf = this.createTeamBestOf(kit.getBestOf());
        }
    }

    @Override
    public void start() {
        super.start();
        PartyVsBotsStartEvent event = new PartyVsBotsStartEvent(this, this.party);
        Bukkit.getPluginManager().callEvent(event);
        this.cancelled = event.isCancelled();
        if (this.cancelled) {
            return;
        }

        this.setStartedAfterCountdown();
        this.arena.setUsing(true, this);
        this.party.setFight(this);
        if (this.participants.isEmpty()) {
            this.participants.addAll(this.party.getMembersNames());
        }
        this.startRound();
        this.plugin.getFileManager().addFight(this.kit);
        (new BukkitRunnable() {
            public void run() {
                if (PartyVsBots.this.hasEnded()) {
                    this.cancel();
                } else {
                    if (PartyVsBots.this.breaktime) {
                        return;
                    }
                    for (Entry<PracticeBot, Boolean> entry : PartyVsBots.this.botsAlive.entrySet()) {
                        if (entry.getValue()) {
                            PracticeBot key = entry.getKey();
                            if (key == null || key.getBukkitEntity() == null
                                    || key.getNPC() == null || key.getBukkitEntity().isDead()) {
                                PartyVsBots.this.botsAlive.put(key, false);
                                PartyVsBots.this.botDeathEndsFight(key != null && key.getNPC() != null
                                        ? key.getNPC().getName() : "*offline*");
                            }
                        }
                    }
                }
            }
        }).runTaskTimer(this.plugin, 400L, 100L);
    }

    @Override
    public Party[] getParties() {
        return new Party[] {this.party};
    }

    @Override
    public boolean allowSpectating() {
        return this.plugin.getConfiguration().getBoolean("allow-spectating");
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    @Override
    public boolean canStart() {
        if (this.arena == null) {
            this.arena = this.plugin.getArenasManager()
                    .getRandomArenaForKit(PlayerUtil.getPlayer(this.party.getOwner()), this.kit);
        }
        return this.arena != null && !this.arena.needsRollback() && !this.arena.isUsing()
                && this.arena.getLoc1() != null && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null && this.arena.getLoc1()
                .getWorld().getName().equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void handleDeath(Player player) {
        if (!(!this.ended && (!this.breaktime || this.bestOf == null))) {
            return;
        }

        Party party = Party.getParty(player);
        if (!this.playersAlive.contains(player.getName())) {
            return;
        }

        new FightInventory(player, this.plugin);
        this.plugin.clear(player, false, true);
        this.plugin.getSpectatorHandler().addSpectator(player, this);
        this.playersAlive.remove(player.getName());
        int size = this.playersAlive.size();
        for (String playerName : party.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-member-died",
                        MapUtil.mapOf("<player>", player.getName(), "<alive>", size));
            }
        }
        if (this.plugin.getTagManager().isColoredTagsEnabled()) {
            this.plugin.getTagManager().removeFromTeams(player);
        }
        if (size != 0) {
            return;
        }

        if (!this.handleRoundOutcome(false, player)) {
            return;
        }
        Bukkit.getPluginManager().callEvent(new PartyVsBotsEndEvent(this, party, PartyVsBotsEndEvent.Winners.tZ));
        this.ended = true;
        super.ended = System.currentTimeMillis();
        for (Entry<PracticeBot, Boolean> entry : this.botsAlive.entrySet()) {
            if (entry.getValue()) {
                try {
                    if ((entry.getKey()).getBukkitEntity() != null
                            && (entry.getKey()).getNPC() != null) {
                        new FightInventory((entry.getKey()).getBukkitEntity(),
                                (entry.getKey()).getNPC().getName(),
                                (entry.getKey()).getBukkitEntity().getInventory(), this.plugin);
                        AbstractFight.setCurrentFight((entry.getKey()).getBukkitEntity(), this);
                        (entry.getKey()).destroy();
                    }
                } catch (Exception ignored) {
                }
            }
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
            AbstractFight.setCurrentFight(player, null);
            for (String playerName : party.getMembersNames()) {
                Player targetPlayer = PlayerUtil.getPlayer(playerName);
                if (targetPlayer != null) {
                    if (this.plugin.getSpectatorHandler().isSpectator(targetPlayer)) {
                        this.plugin.getSpectatorHandler().removeSpectator(targetPlayer, true);
                    } else {
                        this.plugin.clear(targetPlayer, true, true);
                    }
                    AbstractFight.setCurrentFight(targetPlayer, null);
                }
            }
            party.setFight(null);
            party.setOpponent(null);
            if (this.arena != null) {
                this.arena.setUsing(false, null);
            }
        },
        20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
        for (String playerName : party.getMembersNames()) {
            Player targetPlayer = PlayerUtil.getPlayer(playerName);
            if (targetPlayer != null) {
                this.plugin.sendMessage(targetPlayer, "your-team-did-not-win");
                this.plugin.sendTitle(targetPlayer, "your-team-did-not-win-title",
                        "your-team-did-not-win-subtitle");
                SoundManager.playSound(targetPlayer, "fight-loss");
            }
        }
        HashSet<String> botNames = new HashSet<>();
        for (PracticeBot practiceBot : this.botsAlive.keySet()) {
            if (practiceBot != null && practiceBot.getNPC() != null) {
                botNames.add(practiceBot.getNPC().getName());
            }
        }
        Scheduler.runAsync(() -> FightInventory.message(this, botNames, party.getMembersNames()));
    }

    @Override
    public void forceEnd(String reason) {
        Bukkit.getPluginManager()
                .callEvent(new PartyVsBotsEndEvent(this, this.party, PartyVsBotsEndEvent.Winners.ua));
        for (String playerName : this.party.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                if (reason != null) {
                    player.sendMessage(reason);
                }
                AbstractFight.setCurrentFight(player, null);
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                }
                this.plugin.resetPlayer(player, true, true, true);
                this.party.setFight(null);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        for (PracticeBot practiceBot : this.botsAlive.keySet()) {
            if (practiceBot instanceof CitizensNPC) {
                ((CitizensNPC) practiceBot).destroy(true);
            } else {
                practiceBot.destroy();
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
        this.ended = true;
        super.ended = System.currentTimeMillis();
    }

    @Override
    public BestOf getBestOf() {
        return this.bestOf;
    }

    @Override
    public void setBestOf(BestOf bestOf) {
        this.bestOf = bestOf == null ? null : this.createTeamBestOf(bestOf.getRounds());
    }

    @Override
    public boolean isBreakTime() {
        return this.breaktime;
    }

    private BestOf createTeamBestOf(int bestOf) {
        return new BestOf(bestOf) {
            @Override
            public int getWins(Player player) {
                return super.getRoundsWon().getOrDefault(PartyVsBots.this.partyBestOfId, 0);
            }

            @Override
            public int getBotWins(Player player) {
                return super.getRoundsWon().getOrDefault(PartyVsBots.this.botsBestOfId, 0);
            }
        };
    }

    private void startRound() {
        this.breaktime = false;
        Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
        this.playersAlive.clear();
        this.botsAlive.clear();
        boolean isColoredTagsEnabled = this.plugin.getTagManager().isColoredTagsEnabled();
        ArrayList<UUID> targets = new ArrayList<>();
        for (String playerName : this.participants) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                targets.add(player.getUniqueId());
            }
        }
        for (UUID playerId : (Iterable<UUID>) (targets)) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, false);
                }
                if (player.isDead()) {
                    player.spigot().respawn();
                }
                this.plugin.clear(player, false, false);
                if (!Teleporter.teleport(player, this.arena.getLoc1())) {
                    this.forceEndDelayed(ChatColor.RED
                            + "An error occurred in your fight and the fight was forced to end!");
                    return;
                }
                player.setHealth(player.getMaxHealth());
                player.setFoodLevel(20);
                AbstractFight.setCurrentFight(player, this);
                this.kit.giveKit(player);
                if (isColoredTagsEnabled) {
                    this.plugin.getTagManager().setTagForUUIDs(player, "team1", targets);
                }
                this.plugin.sendMessage(player, "fight-start-message.party-bots");
                this.kit.sendFightInfo(player);
                this.playersAlive.add(player.getName());
                PracticeBot practiceBot;
                if (this.plugin.getBotManager().isModernBotsEnabled()) {
                    practiceBot = this.plugin.getBotManager()
                            .spawnModernBot(this.difficulty, this.arena.getLoc2(), targets, this);
                } else {
                    String botName =
                            CommonUtil.translateColors(this.plugin.getConfiguration().getString("bot-name"));
                    practiceBot = this.plugin.getBotManager()
                            .spawnLegacyBot(botName.replace("<player>", player.getName()), player.getName(),
                            this.arena.getLoc2(), this, targets, CitizensNPC.Difficulty.of(this.difficulty));
                }
                if (practiceBot == null) {
                    player.sendMessage(ChatColor.RED + "Failed to create bot. Party fight cancelled.");
                    this.forceEnd("Bot creation failed");
                    return;
                }
                this.botsAlive.put(practiceBot, true);
            }
        }
        this.startCountdown();
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            this.resetFightStatisticsForNextRound();
            this.sendRoundMessage();
        }
    }

    private void sendRoundMessage() {
        if (!(this.bestOf != null && this.bestOf.getRounds() > 1)) {
            return;
        }

        int playerWins = this.bestOf.getRoundsWon().getOrDefault(this.partyBestOfId, 0);
        int botWins = this.bestOf.getRoundsWon().getOrDefault(this.botsBestOfId, 0);
        for (String playerName : this.participants) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                this.plugin.sendMessage(player, "best-of-round", MapUtil.mapOf("<player1>",
                        "Your Team", "<player2>", "Bots", "<total_rounds>",
                        this.bestOf.getRounds(), "<round>", this.bestOf.getCurrentRound(), "<player1_wins>",
                        playerWins, "<player2_wins>", botWins));
            }
        }
    }

    private void sendRoundEndTitles(boolean firstTeamWon) {
        if (this.bestOf == null) {
            return;
        }

        int round = Math.max(1, this.bestOf.getCurrentRound() - 1);
        int rounds = this.bestOf.getRounds();
        int playerWins = this.bestOf.getRoundsWon().getOrDefault(this.partyBestOfId, 0);
        int botWins = this.bestOf.getRoundsWon().getOrDefault(this.botsBestOfId, 0);
        Map<String, Object> replacements = MapUtil.mapOf("<round>", round, "<total_rounds>",
                rounds, "<own_wins>", playerWins, "<opponent_wins>", botWins, "<opponent>", "Bots");
        String titleKey = firstTeamWon ? "round-won-title" : "round-lost-title";
        String subtitleKey = firstTeamWon ? "round-won-subtitle" : "round-lost-subtitle";
        for (String playerName : this.participants) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                this.plugin.sendTitle(player, titleKey, subtitleKey, replacements);
                SoundManager.playSound(player, firstTeamWon ? "round-win" : "round-loss");
            }
        }
    }

    private List<Player> getAlivePlayerEntities() {
        ArrayList<Player> players = new ArrayList<>();
        for (String playerName : this.playersAlive) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }

    private List<Player> getAliveBotPlayers() {
        ArrayList<Player> bots = new ArrayList<>();
        for (Entry<PracticeBot, Boolean> entry : this.botsAlive.entrySet()) {
            if (Boolean.TRUE.equals(entry.getValue()) && entry.getKey() != null
                    && (entry.getKey()).getBukkitEntity() != null) {
                bots.add((entry.getKey()).getBukkitEntity());
            }
        }
        return bots;
    }

    private void destroyBots() {
        for (PracticeBot practiceBot : this.botsAlive.keySet()) {
            try {
                if (practiceBot instanceof CitizensNPC) {
                    ((CitizensNPC) practiceBot).destroy(true);
                } else {
                    practiceBot.destroy();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private boolean handleRoundOutcome(boolean botsWon, Player player) {
        if (!(this.bestOf != null && this.bestOf.getRounds() > 1)) {
            return true;
        }

        boolean matchPoint = this.bestOf.endsNow(botsWon ? this.botsBestOfId : this.partyBestOfId);
        List<Player> losers = botsWon ? this.getAlivePlayerEntities() : this.getAliveBotPlayers();
        List<Player> winners = botsWon ? this.getAliveBotPlayers() : this.getAlivePlayerEntities();
        Bukkit.getPluginManager().callEvent(new RoundEndEvent(this, matchPoint, losers, winners));
        boolean roundResult = this.bestOf.handleWin(botsWon ? this.partyBestOfId : this.botsBestOfId);
        if (roundResult) {
            return true;
        }
        this.sendRoundEndTitles(botsWon);
        this.breaktime = true;
        this.playersAlive.clear();
        this.botsAlive.replaceAll((practiceBot, ignored) -> false);
        this.arena.rollbackArena(this);
        this.destroyBots();
        int ticksBeforeNextRound = BestOf.getTicksBeforeNextRound();
        if (!botsWon && ticksBeforeNextRound > 3 && player != null) {
            this.plugin.getSpectatorHandler().addSpectator(player, this);
        }
        Scheduler.runLater(() -> {
            if (!this.hasEnded()) {
                this.startRound();
            }
        },
        ticksBeforeNextRound);
        return false;
    }

    private void startCountdown() {
        Countdown.startCountdown(this, this.getParticipantPlayers(), this.kit == null || this.kit.isStickSpawn());
    }

    private Collection<Player> getParticipantPlayers() {
        return this.participants.stream().map(PlayerUtil::getPlayer).filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private void botDeathEndsFight(String botName) {
        int count = 0;
        try {
            for (Entry<PracticeBot, Boolean> entry : this.botsAlive.entrySet()) {
                if (entry.getValue()) {
                    count++;
                }
            }
            for (String playerName : this.party.getMembersNames()) {
                Player player = PlayerUtil.getPlayer(playerName);
                if (player != null) {
                    this.plugin.sendMessage(player, "opponent-member-died",
                            MapUtil.mapOf("<player>", botName, "<alive>", count));
                }
            }
        } catch (Exception ignored) {
        }
        if (count != 0) {
            return;
        }

        if (!this.handleRoundOutcome(true, null)) {
            return;
        }
        Bukkit.getPluginManager()
                .callEvent(new PartyVsBotsEndEvent(this, this.party, PartyVsBotsEndEvent.Winners.tY));
        this.ended = true;
        super.ended = System.currentTimeMillis();
        for (String playerName : this.playersAlive) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                new FightInventory(player, this.plugin);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
            boolean allowSpectating = this.allowSpectating();
            for (String playerName : this.party.getMembersNames()) {
                Player player = PlayerUtil.getPlayer(playerName);
                if (player != null) {
                    if (allowSpectating && this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, true);
                    }
                    AbstractFight.setCurrentFight(player, null);
                }
            }
            for (String playerName : this.playersAlive) {
                Player player = PlayerUtil.getPlayer(playerName);
                if (player != null) {
                    this.plugin.clear(player, true, true);
                }
            }
            this.party.setFight(null);
            this.party.setOpponent(null);
            if (this.arena != null) {
                this.arena.setUsing(false, null);
            }
        },
        20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
        for (String playerName : this.party.getMembersNames()) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null) {
                this.plugin.sendMessage(player, "your-team-won");
                this.plugin.sendTitle(player, "your-team-won-title", "your-team-won-subtitle");
                SoundManager.playSound(player, "fight-win");
            }
        }
        HashSet<String> botNames = new HashSet<>(this.botsAlive.size());
        for (PracticeBot practiceBot : this.botsAlive.keySet()) {
            if (practiceBot.getNPC() != null) {
                botNames.add(practiceBot.getNPC().getName());
            }
        }
        Scheduler.runAsync(() -> FightInventory.message(this, this.party.getMembersNames(), botNames));
    }

    @Deprecated
    public HashMap<PracticeBot, Boolean> getBotsTeam() {
        return (HashMap<PracticeBot, Boolean>) this.botsAlive;
    }

    @Deprecated
    public HashSet<String> getPlayersTeam() {
        return new HashSet<>(this.participants);
    }

    public Set<String> getPlayers() {
        return this.participants;
    }

    @Deprecated
    public HashSet<String> getPlayersAlive() {
        return (HashSet<String>) this.playersAlive;
    }

    public Set<String> getAlivePlayers() {
        return this.playersAlive;
    }

    public HashSet<PracticeBot> getBotsAlive() {
        HashSet<PracticeBot> bots = new HashSet<>();
        for (Entry<PracticeBot, Boolean> entry : this.botsAlive.entrySet()) {
            if (entry.getValue()) {
                bots.add(entry.getKey());
            }
        }
        return bots;
    }

    @Override
    public List<String> getTeammates(Player player) {
        return new ArrayList<>(this.participants);
    }

    @Override
    public List<String> getOpponents(Player player) {
        return this.botsAlive.keySet().stream().filter(practiceBot -> practiceBot.getNPC() != null)
                .map(candidatePracticeBot -> candidatePracticeBot.getNPC().getName()).collect(Collectors.toList());
    }

    public Set<PracticeBot> getAliveBots() {
        return this.getBotsAlive();
    }

    @Override
    public CitizensNPC.Difficulty getDifficulty() {
        return CitizensNPC.Difficulty.of(this.difficulty);
    }

    @Override
    public String difficulty() {
        return this.difficulty;
    }

    @Override
    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty.toLowerCase(Locale.ENGLISH);
    }

    @Override
    public void handleBotDeath(Metadatable metadatable) {
        if (!(!this.ended && !this.breaktime)) {
            return;
        }

        for (Entry<PracticeBot, Boolean> entry : this.botsAlive.entrySet()) {
            if (entry.getValue()) {
                PracticeBot key = entry.getKey();
                Player player = (Player) metadatable;
                if (key.getNPC().getMinecraftUniqueId().equals(((Entity) metadatable).getUniqueId())) {
                    this.botsAlive.put(key, false);
                    String botName = key.getNPC() != null ? key.getNPC().getFullName() : "*unknown*";
                    try {
                        new FightInventory(player, key.getNPC().getName(), player.getInventory(), this.plugin);
                        key.destroy();
                    } catch (Exception ignored) {
                    }
                    this.botDeathEndsFight(botName);
                }
            }
        }
    }

    @Override
    public Collection<PracticeBot> getBots() {
        return this.botsAlive.keySet();
    }

    public UUID getPartyBestOfId() {
        return this.partyBestOfId;
    }

    public UUID getBotsBestOfId() {
        return this.botsBestOfId;
    }
}
