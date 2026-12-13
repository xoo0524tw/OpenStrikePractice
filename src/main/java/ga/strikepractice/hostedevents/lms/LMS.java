package ga.strikepractice.hostedevents.lms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.events.PvPEventStartEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.SimpleFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.misc.FightStartEndCommands;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public class LMS implements PvPEvent {
    private final StrikePractice plugin;
    private boolean hasStarted;
    private final BattleKit kit;
    private long startTime;
    private final Location spawnLocation;
    private final Collection<String> players;

    private final Collection<String> alivePlayers = new HashSet<>();

    public Collection<UUID> spectators = new HashSet<>();

    private final Fight fight = new LMS.LMSFight();

    private final int totalPlayers;
    private final Arena arena;

    public LMS(Collection<String> playerNames, BattleKit kit, Location spawnLocation, StrikePractice plugin) {
        this.players = new HashSet<>(playerNames);
        this.totalPlayers = playerNames.size();
        this.plugin = plugin;
        this.kit = RandomKitHelper.selectRandomKit(kit, false, BattleKitType.LMS);
        this.spawnLocation = spawnLocation;
        this.arena = new DefaultArena("temp_lms");
        this.arena.setBuild(true);
        this.arena.setCenter(spawnLocation);
        this.arena.setLoc1(spawnLocation);
        this.arena.setLoc2(spawnLocation);
        this.arena.setDisplayName("LMS");
    }

    @Override
    public void start() {
        LMSCommand.open = false;
        PvPEventStartEvent event = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        this.startTime = System.currentTimeMillis();
        this.setHasStarted(true);
        ArrayList<String> playerNames = new ArrayList<>();
        this.fight.setKit(this.kit);
        this.fight.setArena(this.arena);
        this.fight.setStartedAfterCountdown();
        this.arena.setCurrentFight(this.fight);
        List<Location> circleLocations = LocationUtil.getCircleLocations(this.spawnLocation,
                this.plugin.getConfiguration().getInt("circle-radius").intValue(), this.players.size());
        for (String playerName : this.players) {
            final Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                    this.plugin.getSpectatorHandler().removeSpectator(player, true);
                }
                this.plugin.clear(player, false, false);
                Location location = this.spawnLocation.clone();
                Location targetLocation = circleLocations.get(0);
                Location otherLocation = targetLocation.setDirection(location.subtract(targetLocation).toVector());
                if (Teleporter.teleport(player, otherLocation)) {
                    player.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                    AbstractFight.setCurrentFight(player, this.fight);
                    circleLocations.remove(0);
                    (new BukkitRunnable() {
                        public void run() {
                            if (player == null) {
                                return;
                            }

                            LMS.this.kit.giveKit(player);
                            FightStartEndCommands.executeStartCommands(player);
                            if (LMS.this.plugin.getPlayerHider() == null) {
                                return;
                            }

                            LMS.this.plugin.getPlayerHider().updateVisibility(player);
                        }
                    }).runTaskLater(this.plugin, 20L);
                    playerNames.add(player.getName());
                }
            }
        }
        this.alivePlayers.addAll(playerNames);
        Countdown.startCountdownByNames(playerNames, 10, false);
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    @Override
    public void stop() {
        try {
            PvPEventEndEvent event = new PvPEventEndEvent(this, null);
            Bukkit.getPluginManager().callEvent(event);
            this.arena.rollbackArena(this.fight);
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to reset lms arenas");
            failure.printStackTrace();
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (this.spectators.contains(onlinePlayer.getUniqueId())
                    && this.plugin.getSpectatorHandler().isSpectator(onlinePlayer)) {
                this.plugin.getSpectatorHandler().removeSpectator(onlinePlayer, true);
            }
        }
        for (String playerName : this.getAlivePlayers()) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                this.plugin.clear(player, true, true);
                AbstractFight.setCurrentFight(player, null);
                player.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                LMSCommand.joined.remove(player.getName());
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(onlinePlayer, "event-stopped");
            onlinePlayer.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
        }
        LMSCommand.lms = null;
        this.getAlivePlayers().clear();
    }

    @Override
    public boolean hasStarted() {
        return this.hasStarted;
    }

    @Override
    public long getStartTime() {
        return this.startTime;
    }

    @Override
    public int getPlayersLeft() {
        return this.alivePlayers.size();
    }

    @Override
    public int getTotalPlayers() {
        return this.totalPlayers;
    }

    public void setHasStarted(boolean hasStarted) {
        this.hasStarted = hasStarted;
    }

    public Collection<String> getAlivePlayers() {
        return this.alivePlayers;
    }

    public Collection<String> getPlayers() {
        return this.players;
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.LMS;
    }

    public class LMSFight extends SimpleFight {}
}
