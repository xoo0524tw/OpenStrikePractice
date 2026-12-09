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

    public LMS(Collection<String> var1, BattleKit var2, Location var3, StrikePractice var4) {
        this.players = new HashSet<>(var1);
        this.totalPlayers = var1.size();
        this.plugin = var4;
        this.kit = RandomKitHelper.selectRandomKit(var2, false, BattleKitType.LMS);
        this.spawnLocation = var3;
        this.arena = new DefaultArena("temp_lms");
        this.arena.setBuild(true);
        this.arena.setCenter(var3);
        this.arena.setLoc1(var3);
        this.arena.setLoc2(var3);
        this.arena.setDisplayName("LMS");
    }

    @Override
    public void start() {
        LMSCommand.open = false;
        PvPEventStartEvent var1 = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(var1);
        if (!var1.isCancelled()) {
            this.startTime = System.currentTimeMillis();
            this.setHasStarted(true);
            ArrayList var2 = new ArrayList();
            this.fight.setKit(this.kit);
            this.fight.setArena(this.arena);
            this.fight.setStartedAfterCountdown();
            this.arena.setCurrentFight(this.fight);
            List var3 =
                    LocationUtil.getCircleLocations(
                            this.spawnLocation,
                            this.plugin.getConfiguration().getInt("circle-radius").intValue(),
                            this.players.size());
            for (String var5 : this.players) {
                final Player var6 = Bukkit.getPlayer(var5);
                if (var6 != null) {
                    if (this.plugin.getSpectatorHandler().isSpectator(var6)) {
                        this.plugin.getSpectatorHandler().removeSpectator(var6, true);
                    }
                    this.plugin.clear(var6, false, false);
                    Location var7 = this.spawnLocation.clone();
                    Location var8 = (Location) var3.get(0);
                    Location var9 = var8.setDirection(var7.subtract(var8).toVector());
                    if (Teleporter.teleport(var6, var9)) {
                        var6.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                        AbstractFight.setCurrentFight(var6, this.fight);
                        var3.remove(0);
                        (new BukkitRunnable() {

                                    public void run() {
                                        if (var6 != null) {
                                            LMS.this.kit.giveKit(var6);
                                            FightStartEndCommands.executeStartCommands(var6);
                                            if (LMS.this.plugin.getPlayerHider() != null) {
                                                LMS.this
                                                        .plugin
                                                        .getPlayerHider()
                                                        .updateVisibility(var6);
                                            }
                                        }
                                    }
                                })
                                .runTaskLater(this.plugin, 20L);
                        var2.add(var6.getName());
                    }
                }
            }
            this.alivePlayers.addAll(var2);
            Countdown.startCountdownByNames(var2, 10, false);
        }
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    @Override
    public void stop() {
        try {
            PvPEventEndEvent var1 = new PvPEventEndEvent(this, null);
            Bukkit.getPluginManager().callEvent(var1);
            this.arena.rollbackArena(this.fight);
        } catch (Exception var4) {
            Bukkit.getLogger().warning("Failed to reset lms arenas");
            var4.printStackTrace();
        }
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            if (this.spectators.contains(var2.getUniqueId())
                    && this.plugin.getSpectatorHandler().isSpectator(var2)) {
                this.plugin.getSpectatorHandler().removeSpectator(var2, true);
            }
        }
        for (String var8 : this.getAlivePlayers()) {
            Player var3 = Bukkit.getPlayer(var8);
            if (var3 != null) {
                this.plugin.clear(var3, true, true);
                AbstractFight.setCurrentFight(var3, null);
                var3.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
                LMSCommand.joined.remove(var3.getName());
            }
        }
        for (Player var9 : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(var9, "event-stopped");
            var9.removeMetadata("ToppeBattlesLmsWaiting", this.plugin);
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

    public void setHasStarted(boolean var1) {
        this.hasStarted = var1;
    }

    public Collection<String> getAlivePlayers() {
        return this.alivePlayers;
    }

    public Collection<String> getPlayers() {
        return this.players;
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.xU;
    }

    public class LMSFight extends SimpleFight {}
}
