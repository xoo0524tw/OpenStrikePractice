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

    public KOTH(BattleKit kit, Location spawn1, Location spawn2, Location corner1,
            Location corner2, int defaultTimer, StrikePractice plugin) {
        this.plugin = plugin;
        this.spawn1 = spawn1;
        this.spawn2 = spawn2;
        this.kit = kit;
        this.defaultTimer = defaultTimer;
        if (defaultTimer < 1) {
            defaultTimer = 1;
        }
        this.corner1 = corner1;
        this.corner2 = corner2;
        this.counter = defaultTimer;
        for (Arena arena : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (arena.getName().equalsIgnoreCase("koth")) {
                this.arena = arena;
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
        PvPEventStartEvent event = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        this.hasStarted = true;
        this.fight = new AbstractFight() {
                    @Override
            public void start() {}

                    @Override
            public boolean hasEnded() {
                return !KOTH.this.hasStarted();
            }

                    @Override
            public void handleDeath(Player player) {}

                    @Override
            public void forceEnd(String reason) {}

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
            public List<String> getOpponents(Player player) {
                KOTH.Team team = KOTH.this.getTeam(player);
                if (team == null) {
                    return Collections.emptyList();
                }
                Collection<UUID> playerIds =
                        team == KOTH.this.team1 ? KOTH.this.team2.getMembers() : KOTH.this.team1.getMembers();
                return playerIds.stream().map(playerId -> Bukkit.getPlayer(playerId).getName())
                        .collect(Collectors.toList());
            }

                    @Override
            public List<String> getTeammates(Player player) {
                KOTH.Team team = KOTH.this.getTeam(player);
                return team == null ? Collections.emptyList() : team.getMembers().stream()
                        .map(playerId -> Bukkit.getPlayer(playerId).getName()).collect(Collectors.toList());
            }

                    @Override
            public boolean playersAreOpponents(Player firstPlayer, Player secondPlayer) {
                KOTH.Team team = KOTH.this.getTeam(firstPlayer);
                KOTH.Team opposingTeam = KOTH.this.getTeam(secondPlayer);
                return team != null && opposingTeam != null && team != opposingTeam;
            }

                    @Override
            public boolean playersAreTeammates(Player firstPlayer, Player secondPlayer) {
                KOTH.Team team = KOTH.this.getTeam(firstPlayer);
                return team != null && team.members.contains(secondPlayer.getUniqueId());
            }
        };
        this.arena.setUsing(true, this.fight);
        this.startTime = System.currentTimeMillis();
        for (UUID playerId : KOTHCommand.joined) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && Party.getParty(player) == null && AbstractFight.getCurrentFight(player) == null) {
                this.spawnPlayer(player);
            }
        }
        KOTHCommand.joined.clear();
        try {
            this.task = (new BukkitRunnable() {
                public void run() {
                    if (KOTH.this.capper == null) {
                        KOTH.this.findNewCapper();
                    }
                    Player player = KOTH.this.capper == null ? null : Bukkit.getPlayer(KOTH.this.capper);
                    if (!(KOTH.this.capper != null && player != null)) {
                        return;
                    }

                    if (KOTH.this.isInCapZone(player)) {
                        KOTH.this.counter--;
                        if (KOTH.this.counter != 0) {
                            return;
                        }

                        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                            StrikePractice.getInstance().sendMessage(onlinePlayer, "koth-winner",
                                    MapUtil.mapOf("<team>", KOTH.this.getTeamName(KOTH.this.cappingTeam)));
                        }
                        PvPEventEndEvent event = new PvPEventEndEvent(KOTH.this, player);
                        Bukkit.getPluginManager().callEvent(event);
                        KOTH.this.stop();
                    } else {
                        KOTH.this.counter = KOTH.this.defaultTimer;
                        KOTH.this.capper = null;
                        KOTH.this.cappingTeam = null;
                        KOTH.this.findNewCapper();
                    }
                }
            }).runTaskTimer(StrikePractice.getInstance(), 20L, 20L);
        } catch (Exception failure) {
            failure.printStackTrace();
            Bukkit.broadcastMessage(ChatColor.RED + "An error occurred in the KOTH event...");
            this.stop();
        }
    }

    private boolean isInCapZone(Player player) {
        return player != null && !player.isDead()
                && LocationUtil.isInsideRegion(player.getLocation(), this.corner1, this.corner2);
    }

    private void findNewCapper() {
        ArrayList<Player> candidates = new ArrayList<>();
        for (UUID playerId : this.team1.getMembers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && this.isInCapZone(player)) {
                candidates.add(player);
            }
        }
        for (UUID playerId : this.team2.getMembers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && this.isInCapZone(player)) {
                candidates.add(player);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }

        int selectedIndex = 0;
        if (candidates.size() > 1) {
            selectedIndex = StrikePractice.random.nextInt(candidates.size());
        }
        for (Player player : (Iterable<Player>) (candidates)) {
            if (selectedIndex == 0) {
                this.capper = player.getUniqueId();
                if (this.team1.getMembers().contains(player.getUniqueId())) {
                    this.cappingTeam = this.team1;
                } else if (this.team2.getMembers().contains(player.getUniqueId())) {
                    this.cappingTeam = this.team2;
                }
                return;
            }
            selectedIndex--;
        }
    }

    @Override
    public void stop() {
        this.hasStarted = false;
        if (this.arena != null) {
            this.arena.setUsing(false, null);
        }
        KOTHCommand.open = false;
        for (UUID playerId : this.team1.getMembers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                this.plugin.clear(player, false, true);
                try {
                    Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
                        this.plugin.clear(player, true, true);
                        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                            this.plugin.getSpectatorHandler().removeSpectator(player, true);
                        }
                    },
                    20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
                } catch (Exception ignored) {
                    this.plugin.clear(player, true, true);
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, true);
                    }
                }
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        for (UUID playerId : this.team2.getMembers()) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                this.plugin.clear(player, false, true);
                Bukkit.getScheduler().scheduleSyncDelayedTask(this.plugin, () -> {
                    this.plugin.clear(player, true, true);
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, true);
                    }
                },
                20L * this.plugin.getConfiguration().getInt("wait-before-teleport").intValue());
                if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(onlinePlayer, "event-stopped");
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

    public void spawnPlayer(Player player) {
        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
            this.plugin.getSpectatorHandler().removeSpectator(player, false);
        }
        this.plugin.clear(player, false, true);
        boolean isColoredTagsEnabled = this.plugin.getTagManager().isColoredTagsEnabled();
        if (this.team1.getMembers().contains(player.getUniqueId())) {
            Teleporter.teleport(player, this.spawn1);
            Countdown.startCountdownByNames(Collections.singletonList(player.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(player);
            if (isColoredTagsEnabled) {
                this.plugin.getTagManager().setTag(player, "team1");
            }
        } else if (this.team2.getMembers().contains(player.getUniqueId())) {
            Teleporter.teleport(player, this.spawn1);
            Countdown.startCountdownByNames(Collections.singletonList(player.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(player);
            if (isColoredTagsEnabled) {
                this.plugin.getTagManager().setTag(player, "team2");
            }
        } else {
            if (this.team1.getMembers().size() > this.team2.getMembers().size()) {
                this.team2.getMembers().add(player.getUniqueId());
                Teleporter.teleport(player, this.spawn2);
                if (isColoredTagsEnabled) {
                    this.plugin.getTagManager().setTag(player, "team2");
                }
            } else {
                this.team1.getMembers().add(player.getUniqueId());
                Teleporter.teleport(player, this.spawn1);
                if (isColoredTagsEnabled) {
                    this.plugin.getTagManager().setTag(player, "team1");
                }
            }
            Countdown.startCountdownByNames(Collections.singletonList(player.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(player);
        }
    }

    public KOTH.Team getTeam1() {
        return this.team1;
    }

    public KOTH.Team getTeam2() {
        return this.team2;
    }

    private KOTH.Team getTeam(Player player) {
        if (this.getTeam1().getMembers().contains(player.getUniqueId())) {
            return this.getTeam1();
        }
        return this.getTeam2().getMembers().contains(player.getUniqueId()) ? this.getTeam2() : null;
    }

    public String getTeamName(KOTH.Team team) {
        return CommonUtil.translateColors(team == this.team1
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
            Iterator<UUID> memberIterator = this.members.iterator();
            if (memberIterator.hasNext()) {
                UUID playerId = memberIterator.next();
                if (Bukkit.getPlayer(playerId) == null) {
                    memberIterator.remove();
                }
            }
            return this.members;
        }
    }
}
