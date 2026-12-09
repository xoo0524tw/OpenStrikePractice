package ga.strikepractice.hostedevents.koth;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.events.PvPEventStartEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class KOTH implements PvPEvent {

    private final KOTH.Team team1 = new KOTH.Team();

    private final KOTH.Team team2 = new KOTH.Team();

    public KOTH.Team cappingTeam;

    public BattleKit kit;

    private boolean hasStarted;

    private final Location spawn1;

    private final Location spawn2;

    private final Location corner1;

    private final Location corner2;

    public final int defaultTimer;

    public int counter;

    public UUID capper;

    private BukkitTask task;

    public long startTime;

    public Fight fight;

    private Arena arena;

    private final StrikePractice plugin;

    public KOTH(
            BattleKit var1,
            Location var2,
            Location var3,
            Location var4,
            Location var5,
            int var6,
            StrikePractice var7) {
        this.plugin = var7;
        this.spawn1 = var2;
        this.spawn2 = var3;
        this.kit = var1;
        this.defaultTimer = var6;
        if (var6 < 1) {
            var6 = 1;
        }
        this.corner1 = var4;
        this.corner2 = var5;
        this.counter = var6;
        for (Arena var9 : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (var9.getName().equalsIgnoreCase("koth")) {
                this.arena = var9;
            }
        }
        if (this.arena == null) {
            this.arena = new DefaultArena("tmp_koth");
        }
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    @Override
    public long getStartTime() {
        return this.startTime;
    }

    @Override
    public int getPlayersLeft() {
        return this.team1.members.size() + this.team2.members.size();
    }

    @Override
    public int getTotalPlayers() {
        return this.team1.members.size() + this.team2.members.size();
    }

    @Override
    public void start() {
        PvPEventStartEvent var1 = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(var1);
        if (!var1.isCancelled()) {
            this.hasStarted = true;
            this.fight =
                    new AbstractFight() {

                        @Override
                        public void start() {}

                        @Override
                        public boolean hasEnded() {
                            return !KOTH.this.hasStarted();
                        }

                        @Override
                        public void handleDeath(Player var1) {}

                        @Override
                        public void forceEnd(String var1) {}

                        @Override
                        public Arena getArena() {
                            return KOTH.this.arena;
                        }

                        @Override
                        public boolean canStart() {
                            return false;
                        }

                        @Override
                        public boolean allowSpectating() {
                            return false;
                        }

                        @Override
                        public BattleKit getKit() {
                            return KOTH.this.kit;
                        }

                        @Override
                        public List<String> getOpponents(Player var1) {
                            KOTH.Team var2 = KOTH.this.getTeam(var1);
                            if (var2 == null) {
                                return Collections.emptyList();
                            }
                            Collection<UUID> var3 =
                                    var2 == KOTH.this.team1
                                            ? KOTH.this.team2.getMembers()
                                            : KOTH.this.team1.getMembers();
                            return var3.stream()
                                    .map(var0 -> Bukkit.getPlayer(var0).getName())
                                    .collect(Collectors.toList());
                        }

                        @Override
                        public List<String> getTeammates(Player var1) {
                            KOTH.Team var2 = KOTH.this.getTeam(var1);
                            return var2 == null
                                    ? Collections.emptyList()
                                    : var2.getMembers().stream()
                                            .map(var0 -> Bukkit.getPlayer(var0).getName())
                                            .collect(Collectors.toList());
                        }

                        @Override
                        public boolean playersAreOpponents(Player var1, Player var2) {
                            KOTH.Team var3 = KOTH.this.getTeam(var1);
                            KOTH.Team var4 = KOTH.this.getTeam(var2);
                            return var3 != null && var4 != null && var3 != var4;
                        }

                        @Override
                        public boolean playersAreTeammates(Player var1, Player var2) {
                            KOTH.Team var3 = KOTH.this.getTeam(var1);
                            return var3 != null && var3.members.contains(var2.getUniqueId());
                        }
                    };
            this.arena.setUsing(true, this.fight);
            this.startTime = System.currentTimeMillis();
            for (UUID var3 : KOTHCommand.joined) {
                Player var4 = Bukkit.getPlayer(var3);
                if (var4 != null
                        && Party.getParty(var4) == null
                        && AbstractFight.getCurrentFight(var4) == null) {
                    this.spawnPlayer(var4);
                }
            }
            KOTHCommand.joined.clear();
            try {
                this.task =
                        (new BukkitRunnable() {

                                    public void run() {
                                        if (KOTH.this.capper == null) {
                                            KOTH.this.findNewCapper();
                                        }
                                        Player var1x =
                                                KOTH.this.capper == null
                                                        ? null
                                                        : Bukkit.getPlayer(KOTH.this.capper);
                                        if (KOTH.this.capper != null && var1x != null) {
                                            if (KOTH.this.isInCapZone(var1x)) {
                                                KOTH.this.counter--;
                                                if (KOTH.this.counter == 0) {
                                                    for (Player var3 : Bukkit.getOnlinePlayers()) {
                                                        StrikePractice.getInstance()
                                                                .sendMessage(
                                                                        var3,
                                                                        "koth-winner",
                                                                        MapUtil.mapOf(
                                                                                "<team>",
                                                                                KOTH.this
                                                                                        .getTeamName(
                                                                                                KOTH.this
                                                                                                        .cappingTeam)));
                                                    }
                                                    PvPEventEndEvent var4 =
                                                            new PvPEventEndEvent(KOTH.this, var1x);
                                                    Bukkit.getPluginManager().callEvent(var4);
                                                    KOTH.this.stop();
                                                }
                                            } else {
                                                KOTH.this.counter = KOTH.this.defaultTimer;
                                                KOTH.this.capper = null;
                                                KOTH.this.cappingTeam = null;
                                                KOTH.this.findNewCapper();
                                            }
                                        }
                                    }
                                })
                                .runTaskTimer(StrikePractice.getInstance(), 20L, 20L);
            } catch (Exception var5) {
                var5.printStackTrace();
                Bukkit.broadcastMessage(ChatColor.RED + "An error occurred in the KOTH event...");
                this.stop();
            }
        }
    }

    private boolean isInCapZone(Player var1) {
        return var1 != null
                && !var1.isDead()
                && LocationUtil.isInsideRegion(var1.getLocation(), this.corner1, this.corner2);
    }

    private void findNewCapper() {
        ArrayList var1 = new ArrayList();
        for (UUID var3 : this.team1.getMembers()) {
            Player var4 = Bukkit.getPlayer(var3);
            if (var4 != null && this.isInCapZone(var4)) {
                var1.add(var4);
            }
        }
        for (UUID var7 : this.team2.getMembers()) {
            Player var9 = Bukkit.getPlayer(var7);
            if (var9 != null && this.isInCapZone(var9)) {
                var1.add(var9);
            }
        }
        if (!var1.isEmpty()) {
            int var6 = 0;
            if (var1.size() > 1) {
                var6 = StrikePractice.random.nextInt(var1.size());
            }
            for (Player var10 : (Iterable<Player>) (var1)) {
                if (var6 == 0) {
                    this.capper = var10.getUniqueId();
                    if (this.team1.getMembers().contains(var10.getUniqueId())) {
                        this.cappingTeam = this.team1;
                    } else if (this.team2.getMembers().contains(var10.getUniqueId())) {
                        this.cappingTeam = this.team2;
                    }
                    return;
                }
                var6--;
            }
        }
    }

    @Override
    public void stop() {
        this.hasStarted = false;
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
        KOTHCommand.open = false;
        for (UUID var2 : this.team1.getMembers()) {
            Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null) {
                this.plugin.clear(var3, false, true);
                try {
                    Bukkit.getScheduler()
                            .scheduleSyncDelayedTask(
                                    this.plugin,
                                    () -> {
                                        this.plugin.clear(var3, true, true);
                                        if (this.plugin.getSpectatorHandler().isSpectator(var3)) {
                                            this.plugin
                                                    .getSpectatorHandler()
                                                    .removeSpectator(var3, true);
                                        }
                                    },
                                    20L
                                            * this.plugin
                                                    .getConfiguration()
                                                    .getInt("wait-before-teleport")
                                                    .intValue());
                } catch (Exception var5) {
                    this.plugin.clear(var3, true, true);
                    if (this.plugin.getSpectatorHandler().isSpectator(var3)) {
                        this.plugin.getSpectatorHandler().removeSpectator(var3, true);
                    }
                }
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var3);
                }
            }
        }
        for (UUID var8 : this.team2.getMembers()) {
            Player var10 = Bukkit.getPlayer(var8);
            if (var10 != null) {
                this.plugin.clear(var10, false, true);
                Bukkit.getScheduler()
                        .scheduleSyncDelayedTask(
                                this.plugin,
                                () -> {
                                    this.plugin.clear(var10, true, true);
                                    if (this.plugin.getSpectatorHandler().isSpectator(var10)) {
                                        this.plugin
                                                .getSpectatorHandler()
                                                .removeSpectator(var10, true);
                                    }
                                },
                                20L
                                        * this.plugin
                                                .getConfiguration()
                                                .getInt("wait-before-teleport")
                                                .intValue());
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var10);
                }
            }
        }
        for (Player var9 : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(var9, "event-stopped");
        }
        if (this.task != null) {
            this.task.cancel();
        }
        KOTHCommand.koth = null;
    }

    @Override
    public boolean hasStarted() {
        return this.hasStarted;
    }

    public void spawnPlayer(Player var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1)) {
            this.plugin.getSpectatorHandler().removeSpectator(var1, false);
        }
        this.plugin.clear(var1, false, true);
        boolean var2 = this.plugin.getTagManager().isColoredTagsEnabled();
        if (this.team1.getMembers().contains(var1.getUniqueId())) {
            Teleporter.teleport(var1, this.spawn1);
            Countdown.startCountdownByNames(
                    Collections.singletonList(var1.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(var1);
            if (var2) {
                this.plugin.getTagManager().setTag(var1, "team1");
            }
        } else if (this.team2.getMembers().contains(var1.getUniqueId())) {
            Teleporter.teleport(var1, this.spawn1);
            Countdown.startCountdownByNames(
                    Collections.singletonList(var1.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(var1);
            if (var2) {
                this.plugin.getTagManager().setTag(var1, "team2");
            }
        } else {
            if (this.team1.getMembers().size() > this.team2.getMembers().size()) {
                this.team2.getMembers().add(var1.getUniqueId());
                Teleporter.teleport(var1, this.spawn2);
                if (var2) {
                    this.plugin.getTagManager().setTag(var1, "team2");
                }
            } else {
                this.team1.getMembers().add(var1.getUniqueId());
                Teleporter.teleport(var1, this.spawn1);
                if (var2) {
                    this.plugin.getTagManager().setTag(var1, "team1");
                }
            }
            Countdown.startCountdownByNames(
                    Collections.singletonList(var1.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(var1);
        }
    }

    public KOTH.Team getTeam1() {
        return this.team1;
    }

    public KOTH.Team getTeam2() {
        return this.team2;
    }

    private KOTH.Team getTeam(Player var1) {
        if (this.getTeam1().getMembers().contains(var1.getUniqueId())) {
            return this.getTeam1();
        } else {
            return this.getTeam2().getMembers().contains(var1.getUniqueId())
                    ? this.getTeam2()
                    : null;
        }
    }

    public String getTeamName(KOTH.Team var1) {
        return CommonUtil.translateColors(
                var1 == this.team1
                        ? StrikePractice.getInstance().getConfiguration().getString("koth.team1")
                        : StrikePractice.getInstance().getConfiguration().getString("koth.team2"));
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.xT;
    }

    public static class Team {

        private final Set<UUID> members = new HashSet<>();

        public Collection<UUID> getMembers() {
            Iterator var1 = this.members.iterator();
            if (var1.hasNext()) {
                UUID var2 = (UUID) var1.next();
                if (Bukkit.getPlayer(var2) == null) {
                    var1.remove();
                }
            }
            return this.members;
        }
    }
}
