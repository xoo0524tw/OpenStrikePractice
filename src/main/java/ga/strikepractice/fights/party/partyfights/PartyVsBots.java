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

    public PartyVsBots(StrikePractice var1, Party var2, BattleKit var3) {
        this.plugin = var1;
        this.party = var2;
        this.kit = var3;
        this.partyBestOfId = UUID.randomUUID();
        this.botsBestOfId = UUID.randomUUID();
        if (var3 != null) {
            this.bestOf = this.createTeamBestOf(var3.getBestOf());
        }
    }

    @Override
    public void start() {
        super.start();
        PartyVsBotsStartEvent var1 = new PartyVsBotsStartEvent(this, this.party);
        Bukkit.getPluginManager().callEvent(var1);
        this.cancelled = var1.isCancelled();
        if (!this.cancelled) {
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
                                for (Entry var2 : PartyVsBots.this.botsAlive.entrySet()) {
                                    if ((Boolean) var2.getValue()) {
                                        PracticeBot var3 = (PracticeBot) var2.getKey();
                                        if (var3 == null
                                                || var3.getBukkitEntity() == null
                                                || var3.getNPC() == null
                                                || var3.getBukkitEntity().isDead()) {
                                            PartyVsBots.this.botsAlive.put(var3, false);
                                            PartyVsBots.this.botDeathEndsFight(
                                                    var3 != null && var3.getNPC() != null
                                                            ? var3.getNPC().getName()
                                                            : "*offline*");
                                        }
                                    }
                                }
                            }
                        }
                    })
                    .runTaskTimer(this.plugin, 400L, 100L);
        }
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
            this.arena =
                    this.plugin
                            .getArenasManager()
                            .getRandomArenaForKit(
                                    PlayerUtil.getPlayer(this.party.getOwner()), this.kit);
        }
        return this.arena != null
                && !this.arena.needsRollback()
                && !this.arena.isUsing()
                && this.arena.getLoc1() != null
                && this.arena.getLoc2() != null
                && this.arena.getLoc1().getWorld() != null
                && this.arena
                        .getLoc1()
                        .getWorld()
                        .getName()
                        .equals(this.arena.getLoc2().getWorld().getName());
    }

    @Override
    public void handleDeath(Player var1) {
        if (!this.ended && (!this.breaktime || this.bestOf == null)) {
            Party var2 = Party.getParty(var1);
            if (this.playersAlive.contains(var1.getName())) {
                new FightInventory(var1, this.plugin);
                this.plugin.clear(var1, false, true);
                this.plugin.getSpectatorHandler().addSpectator(var1, this);
                this.playersAlive.remove(var1.getName());
                int var3 = this.playersAlive.size();
                for (String var5 : var2.getMembersNames()) {
                    Player var6 = PlayerUtil.getPlayer(var5);
                    if (var6 != null) {
                        this.plugin.sendMessage(
                                var6,
                                "your-member-died",
                                MapUtil.mapOf("<player>", var1.getName(), "<alive>", var3));
                    }
                }
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var1);
                }
                if (var3 == 0) {
                    if (!this.handleRoundOutcome(false, var1)) {
                        return;
                    }
                    Bukkit.getPluginManager()
                            .callEvent(
                                    new PartyVsBotsEndEvent(
                                            this, var2, PartyVsBotsEndEvent.Winners.tZ));
                    this.ended = true;
                    super.ended = System.currentTimeMillis();
                    for (Entry var11 : this.botsAlive.entrySet()) {
                        if ((Boolean) var11.getValue()) {
                            try {
                                if (((PracticeBot) var11.getKey()).getBukkitEntity() != null
                                        && ((PracticeBot) var11.getKey()).getNPC() != null) {
                                    new FightInventory(
                                            ((PracticeBot) var11.getKey()).getBukkitEntity(),
                                            ((PracticeBot) var11.getKey()).getNPC().getName(),
                                            ((PracticeBot) var11.getKey())
                                                    .getBukkitEntity()
                                                    .getInventory(),
                                            this.plugin);
                                    AbstractFight.setCurrentFight(
                                            ((PracticeBot) var11.getKey()).getBukkitEntity(), this);
                                    ((PracticeBot) var11.getKey()).destroy();
                                }
                            } catch (Exception var7) {
                            }
                        }
                    }
                    Bukkit.getScheduler()
                            .scheduleSyncDelayedTask(
                                    this.plugin,
                                    () -> {
                                        AbstractFight.setCurrentFight(var1, null);
                                        for (String var4 : var2.getMembersNames()) {
                                            Player var5x = PlayerUtil.getPlayer(var4);
                                            if (var5x != null) {
                                                if (this.plugin
                                                        .getSpectatorHandler()
                                                        .isSpectator(var5x)) {
                                                    this.plugin
                                                            .getSpectatorHandler()
                                                            .removeSpectator(var5x, true);
                                                } else {
                                                    this.plugin.clear(var5x, true, true);
                                                }
                                                AbstractFight.setCurrentFight(var5x, null);
                                            }
                                        }
                                        var2.setFight(null);
                                        var2.setOpponent(null);
                                        if (this.arena != null) {
                                            this.arena.setUsing(false, null);
                                        }
                                    },
                                    20L
                                            * this.plugin
                                                    .getConfiguration()
                                                    .getInt("wait-before-teleport")
                                                    .intValue());
                    for (String var12 : var2.getMembersNames()) {
                        Player var14 = PlayerUtil.getPlayer(var12);
                        if (var14 != null) {
                            this.plugin.sendMessage(var14, "your-team-did-not-win");
                            this.plugin.sendTitle(
                                    var14,
                                    "your-team-did-not-win-title",
                                    "your-team-did-not-win-subtitle");
                            SoundManager.playSound(var14, "fight-loss");
                        }
                    }
                    HashSet var10 = new HashSet();
                    for (PracticeBot var15 : this.botsAlive.keySet()) {
                        if (var15 != null && var15.getNPC() != null) {
                            var10.add(var15.getNPC().getName());
                        }
                    }
                    Scheduler.runAsync(
                            () -> FightInventory.message(this, var10, var2.getMembersNames()));
                }
            }
        }
    }

    @Override
    public void forceEnd(String var1) {
        Bukkit.getPluginManager()
                .callEvent(
                        new PartyVsBotsEndEvent(this, this.party, PartyVsBotsEndEvent.Winners.ua));
        for (String var3 : this.party.getMembersNames()) {
            Player var4 = PlayerUtil.getPlayer(var3);
            if (var4 != null) {
                if (var1 != null) {
                    var4.sendMessage(var1);
                }
                AbstractFight.setCurrentFight(var4, null);
                if (this.plugin.getSpectatorHandler().isSpectator(var4)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var4, true);
                }
                this.plugin.resetPlayer(var4, true, true, true);
                this.party.setFight(null);
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var4);
                }
            }
        }
        for (PracticeBot var6 : this.botsAlive.keySet()) {
            if (var6 instanceof CitizensNPC) {
                ((CitizensNPC) var6).destroy(true);
            } else {
                var6.destroy();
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
    public void setBestOf(BestOf var1) {
        this.bestOf = var1 == null ? null : this.createTeamBestOf(var1.getRounds());
    }

    @Override
    public boolean isBreakTime() {
        return this.breaktime;
    }

    private BestOf createTeamBestOf(int var1) {
        return new BestOf(var1) {

            @Override
            public int getWins(Player var1) {
                return super.getRoundsWon().getOrDefault(PartyVsBots.this.partyBestOfId, 0);
            }

            @Override
            public int getBotWins(Player var1) {
                return super.getRoundsWon().getOrDefault(PartyVsBots.this.botsBestOfId, 0);
            }
        };
    }

    private void startRound() {
        this.breaktime = false;
        Bukkit.getPluginManager().callEvent(new RoundStartEvent(this));
        this.playersAlive.clear();
        this.botsAlive.clear();
        boolean var1 = this.plugin.getTagManager().isColoredTagsEnabled();
        ArrayList var2 = new ArrayList();
        for (String var4 : this.participants) {
            Player var5 = PlayerUtil.getPlayer(var4);
            if (var5 != null) {
                var2.add(var5.getUniqueId());
            }
        }
        for (UUID var9 : (Iterable<UUID>) (var2)) {
            Player var10 = Bukkit.getPlayer(var9);
            if (var10 != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(var10)) {
                    this.plugin.getSpectatorHandler().removeSpectator(var10, false);
                }
                if (var10.isDead()) {
                    var10.spigot().respawn();
                }
                this.plugin.clear(var10, false, false);
                if (!Teleporter.teleport(var10, this.arena.getLoc1())) {
                    this.forceEndDelayed(
                            ChatColor.RED
                                    + "An error occurred in your fight and the fight was forced to end!");
                    return;
                }
                var10.setHealth(var10.getMaxHealth());
                var10.setFoodLevel(20);
                AbstractFight.setCurrentFight(var10, this);
                this.kit.giveKit(var10);
                if (var1) {
                    this.plugin.getTagManager().setTagForUUIDs(var10, "team1", var2);
                }
                this.plugin.sendMessage(var10, "fight-start-message.party-bots");
                this.kit.sendFightInfo(var10);
                this.playersAlive.add(var10.getName());
                PracticeBot var6;
                if (this.plugin.getBotManager().isModernBotsEnabled()) {
                    var6 =
                            this.plugin
                                    .getBotManager()
                                    .spawnModernBot(
                                            this.difficulty, this.arena.getLoc2(), var2, this);
                } else {
                    String var7 =
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("bot-name"));
                    var6 =
                            this.plugin
                                    .getBotManager()
                                    .spawnLegacyBot(
                                            var7.replace("<player>", var10.getName()),
                                            var10.getName(),
                                            this.arena.getLoc2(),
                                            this,
                                            var2,
                                            CitizensNPC.Difficulty.of(this.difficulty));
                }
                if (var6 == null) {
                    var10.sendMessage(
                            ChatColor.RED + "Failed to create bot. Party fight cancelled.");
                    this.forceEnd("Bot creation failed");
                    return;
                }
                this.botsAlive.put(var6, true);
            }
        }
        this.startCountdown();
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            this.resetFightStatisticsForNextRound();
            this.sendRoundMessage();
        }
    }

    private void sendRoundMessage() {
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            int var1 = this.bestOf.getRoundsWon().getOrDefault(this.partyBestOfId, 0);
            int var2 = this.bestOf.getRoundsWon().getOrDefault(this.botsBestOfId, 0);
            for (String var4 : this.participants) {
                Player var5 = PlayerUtil.getPlayer(var4);
                if (var5 != null) {
                    this.plugin.sendMessage(
                            var5,
                            "best-of-round",
                            MapUtil.mapOf(
                                    "<player1>",
                                    "Your Team",
                                    "<player2>",
                                    "Bots",
                                    "<total_rounds>",
                                    this.bestOf.getRounds(),
                                    "<round>",
                                    this.bestOf.getCurrentRound(),
                                    "<player1_wins>",
                                    var1,
                                    "<player2_wins>",
                                    var2));
                }
            }
        }
    }

    private void sendRoundEndTitles(boolean var1) {
        if (this.bestOf != null) {
            int var2 = Math.max(1, this.bestOf.getCurrentRound() - 1);
            int var3 = this.bestOf.getRounds();
            int var4 = this.bestOf.getRoundsWon().getOrDefault(this.partyBestOfId, 0);
            int var5 = this.bestOf.getRoundsWon().getOrDefault(this.botsBestOfId, 0);
            Map var6 =
                    MapUtil.mapOf(
                            "<round>",
                            var2,
                            "<total_rounds>",
                            var3,
                            "<own_wins>",
                            var4,
                            "<opponent_wins>",
                            var5,
                            "<opponent>",
                            "Bots");
            String var7 = var1 ? "round-won-title" : "round-lost-title";
            String var8 = var1 ? "round-won-subtitle" : "round-lost-subtitle";
            for (String var10 : this.participants) {
                Player var11 = PlayerUtil.getPlayer(var10);
                if (var11 != null) {
                    this.plugin.sendTitle(var11, var7, var8, var6);
                    SoundManager.playSound(var11, var1 ? "round-win" : "round-loss");
                }
            }
        }
    }

    private List<Player> getAlivePlayerEntities() {
        ArrayList var1 = new ArrayList();
        for (String var3 : this.playersAlive) {
            Player var4 = PlayerUtil.getPlayer(var3);
            if (var4 != null) {
                var1.add(var4);
            }
        }
        return var1;
    }

    private List<Player> getAliveBotPlayers() {
        ArrayList var1 = new ArrayList();
        for (Entry var3 : this.botsAlive.entrySet()) {
            if (Boolean.TRUE.equals(var3.getValue())
                    && var3.getKey() != null
                    && ((PracticeBot) var3.getKey()).getBukkitEntity() != null) {
                var1.add(((PracticeBot) var3.getKey()).getBukkitEntity());
            }
        }
        return var1;
    }

    private void destroyBots() {
        for (PracticeBot var2 : this.botsAlive.keySet()) {
            try {
                if (var2 instanceof CitizensNPC) {
                    ((CitizensNPC) var2).destroy(true);
                } else {
                    var2.destroy();
                }
            } catch (Exception var4) {
            }
        }
    }

    private boolean handleRoundOutcome(boolean var1, Player var2) {
        if (this.bestOf != null && this.bestOf.getRounds() > 1) {
            boolean var3 = this.bestOf.endsNow(var1 ? this.botsBestOfId : this.partyBestOfId);
            List var4 = var1 ? this.getAlivePlayerEntities() : this.getAliveBotPlayers();
            List var5 = var1 ? this.getAliveBotPlayers() : this.getAlivePlayerEntities();
            Bukkit.getPluginManager().callEvent(new RoundEndEvent(this, var3, var4, var5));
            boolean var6 = this.bestOf.handleWin(var1 ? this.partyBestOfId : this.botsBestOfId);
            if (var6) {
                return true;
            }
            this.sendRoundEndTitles(var1);
            this.breaktime = true;
            this.playersAlive.clear();
            this.botsAlive.replaceAll((var0, var1x) -> false);
            this.arena.rollbackArena(this);
            this.destroyBots();
            int var7 = BestOf.getTicksBeforeNextRound();
            if (!var1 && var7 > 3 && var2 != null) {
                this.plugin.getSpectatorHandler().addSpectator(var2, this);
            }
            Scheduler.runLater(
                    () -> {
                        if (!this.hasEnded()) {
                            this.startRound();
                        }
                    },
                    var7);
            return false;
        } else {
            return true;
        }
    }

    private void startCountdown() {
        Countdown.startCountdown(
                this, this.getParticipantPlayers(), this.kit == null || this.kit.isStickSpawn());
    }

    private Collection<Player> getParticipantPlayers() {
        return this.participants.stream()
                .map(PlayerUtil::getPlayer)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private void botDeathEndsFight(String var1) {
        int var2 = 0;
        try {
            for (Entry var4 : this.botsAlive.entrySet()) {
                if ((Boolean) var4.getValue()) {
                    var2++;
                }
            }
            for (String var11 : this.party.getMembersNames()) {
                Player var5 = PlayerUtil.getPlayer(var11);
                if (var5 != null) {
                    this.plugin.sendMessage(
                            var5,
                            "opponent-member-died",
                            MapUtil.mapOf("<player>", var1, "<alive>", var2));
                }
            }
        } catch (Exception var6) {
        }
        if (var2 == 0) {
            if (!this.handleRoundOutcome(true, null)) {
                return;
            }
            Bukkit.getPluginManager()
                    .callEvent(
                            new PartyVsBotsEndEvent(
                                    this, this.party, PartyVsBotsEndEvent.Winners.tY));
            this.ended = true;
            super.ended = System.currentTimeMillis();
            for (String var12 : this.playersAlive) {
                Player var15 = PlayerUtil.getPlayer(var12);
                if (var15 != null) {
                    new FightInventory(var15, this.plugin);
                    if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                        this.plugin.getTagManager().removeFromTeams(var15);
                    }
                }
            }
            Bukkit.getScheduler()
                    .scheduleSyncDelayedTask(
                            this.plugin,
                            () -> {
                                boolean var1x = this.allowSpectating();
                                for (String var3 : this.party.getMembersNames()) {
                                    Player var4x = PlayerUtil.getPlayer(var3);
                                    if (var4x != null) {
                                        if (var1x
                                                && this.plugin
                                                        .getSpectatorHandler()
                                                        .isSpectator(var4x)) {
                                            this.plugin
                                                    .getSpectatorHandler()
                                                    .removeSpectator(var4x, true);
                                        }
                                        AbstractFight.setCurrentFight(var4x, null);
                                    }
                                }
                                for (String var6x : this.playersAlive) {
                                    Player var7 = PlayerUtil.getPlayer(var6x);
                                    if (var7 != null) {
                                        this.plugin.clear(var7, true, true);
                                    }
                                }
                                this.party.setFight(null);
                                this.party.setOpponent(null);
                                if (this.arena != null) {
                                    this.arena.setUsing(false, null);
                                }
                            },
                            20L
                                    * this.plugin
                                            .getConfiguration()
                                            .getInt("wait-before-teleport")
                                            .intValue());
            for (String var13 : this.party.getMembersNames()) {
                Player var16 = PlayerUtil.getPlayer(var13);
                if (var16 != null) {
                    this.plugin.sendMessage(var16, "your-team-won");
                    this.plugin.sendTitle(var16, "your-team-won-title", "your-team-won-subtitle");
                    SoundManager.playSound(var16, "fight-win");
                }
            }
            HashSet var10 = new HashSet(this.botsAlive.size());
            for (PracticeBot var17 : this.botsAlive.keySet()) {
                if (var17.getNPC() != null) {
                    var10.add(var17.getNPC().getName());
                }
            }
            Scheduler.runAsync(
                    () -> FightInventory.message(this, this.party.getMembersNames(), var10));
        }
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
        HashSet var1 = new HashSet();
        for (Entry var3 : this.botsAlive.entrySet()) {
            if ((Boolean) var3.getValue()) {
                var1.add((PracticeBot) var3.getKey());
            }
        }
        return var1;
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return new ArrayList<>(this.participants);
    }

    @Override
    public List<String> getOpponents(Player var1) {
        return this.botsAlive.keySet().stream()
                .filter(var0 -> var0.getNPC() != null)
                .map(var0 -> var0.getNPC().getName())
                .collect(Collectors.toList());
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
    public void setDifficulty(String var1) {
        this.difficulty = var1.toLowerCase(Locale.ENGLISH);
    }

    @Override
    public void handleBotDeath(Metadatable var1) {
        if (!this.ended && !this.breaktime) {
            for (Entry var3 : this.botsAlive.entrySet()) {
                if ((Boolean) var3.getValue()) {
                    PracticeBot var4 = (PracticeBot) var3.getKey();
                    Player var5 = (Player) var1;
                    if (var4.getNPC()
                            .getMinecraftUniqueId()
                            .equals(((Entity) var1).getUniqueId())) {
                        this.botsAlive.put(var4, false);
                        String var6 =
                                var4.getNPC() != null ? var4.getNPC().getFullName() : "*unknown*";
                        try {
                            new FightInventory(
                                    var5,
                                    var4.getNPC().getName(),
                                    var5.getInventory(),
                                    this.plugin);
                            var4.destroy();
                        } catch (Exception var8) {
                        }
                        this.botDeathEndsFight(var6);
                    }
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
