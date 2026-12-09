package ga.strikepractice.hostedevents.sumo;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.events.PvPEventStartEvent;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.brackets.Brackets;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;

public class Sumo extends Brackets {
    public Sumo(StrikePractice var1) {
        super(var1);
    }

    @Override
    public void start() {
        PvPEventStartEvent var1 = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(var1);
        if (!var1.isCancelled()) {
            super.startEvent();
        }
    }

    @Override
    public void stop() {
        if (!this.stopped) {
            this.stopped = true;
            PvPEventEndEvent var1 = new PvPEventEndEvent(this, null);
            Bukkit.getPluginManager().callEvent(var1);
            this.totalPlayers = 0;
            this.hasStarted = false;
            if (this.currentDuel != null && !this.currentDuel.hasEnded()) {
                this.currentDuel.forceEnd(ChatColor.RED + "Sumo event ended.");
            } else if (this.arena != null && this.arena.isUsing()) {
                this.arena.setUsing(false, null);
            }
            (new BukkitRunnable() {
                        public void run() {
                            for (String var2 : Sumo.this.players.keySet()) {
                                final Player var3 = Bukkit.getPlayer(var2);
                                if (var3 != null) {
                                    Sumo.this.plugin.sendMessage(var3, "event-stopped");
                                    if (Sumo.this.plugin.getSpectatorHandler().isSpectator(var3)) {
                                        Sumo.this
                                                .plugin
                                                .getSpectatorHandler()
                                                .removeSpectator(var3, true);
                                    }
                                    Sumo.this.plugin.clear(var3, true, true);
                                    (new BukkitRunnable() {
                                                public void run() {
                                                    if (var3 != null) {
                                                        Sumo.this.plugin.clear(var3, true, true);
                                                    }
                                                }
                                            })
                                            .runTaskLater(Sumo.this.plugin, 40L);
                                }
                            }
                            Sumo.this.players.clear();
                        }
                    })
                    .runTaskLater(
                            this.plugin,
                            20L
                                    * this.plugin
                                            .getConfiguration()
                                            .getInt("wait-before-teleport")
                                            .intValue());
            this.p1 = null;
            this.p2 = null;
            this.clearSpectators();
            SumoCommand.sumo = null;
            SumoCommand.starting = false;
        }
    }

    @Override
    public void startNextFight() {
        (new BukkitRunnable() {
                    public void run() {
                        if (!Sumo.this.hasEnoughPlayers()) {
                            this.cancel();
                        } else if (Sumo.this.arena == null
                                || !Sumo.this.arena.needsRollback() && !Sumo.this.arena.isUsing()) {
                            int var1 = 0;
                            String var2 = null;
                            for (String var4 : Sumo.this.players.keySet()) {
                                if (!Sumo.this.players.get(var4)) {
                                    var1++;
                                    var2 = var4;
                                }
                            }
                            if (var1 < 2) {
                                HashSet var7 = new HashSet();
                                for (String var5 : Sumo.this.players.keySet()) {
                                    if (var5 != null && Bukkit.getPlayer(var5) != null) {
                                        var7.add(var5);
                                    }
                                }
                                Sumo.this.players.clear();
                                for (String var15 : (Iterable<String>) (var7)) {
                                    Sumo.this.players.put(var15, false);
                                }
                            }
                            if (var2 == null) {
                                for (String var12 : Sumo.this.players.keySet()) {
                                    if (!Sumo.this.players.get(var12)) {
                                        var2 = var12;
                                        if (StrikePractice.random.nextInt(Sumo.this.players.size())
                                                == 0) {
                                            break;
                                        }
                                    }
                                }
                            }
                            Sumo.this.players.put(var2, true);
                            String var9 = null;
                            for (String var16 : Sumo.this.players.keySet()) {
                                if (!Sumo.this.players.get(var16)) {
                                    var9 = var16;
                                    if (StrikePractice.random.nextInt(Sumo.this.players.size())
                                            == 0) {
                                        break;
                                    }
                                }
                            }
                            Sumo.this.players.put(var9, true);
                            if (var2 != null
                                    && var9 != null
                                    && Bukkit.getPlayer(var2) != null
                                    && Bukkit.getPlayer(var9) != null) {
                                Sumo.this.p1 = var2;
                                Sumo.this.p2 = var9;
                                for (String var17 : Sumo.this.getPlayers().keySet()) {
                                    Player var6 = Bukkit.getPlayer(var17);
                                    if (var6 != null) {
                                        Sumo.this.plugin.sendMessage(
                                                var6,
                                                "sumo-next-fight",
                                                MapUtil.mapOf(
                                                        "<player1>", var2, "<player2>", var9));
                                    }
                                }
                                if (Sumo.this.arena == null) {
                                    Sumo.this.findArena();
                                }
                                if (Sumo.this.arena == null) {
                                    Bukkit.broadcastMessage(
                                            ChatColor.RED
                                                    + "Sumo cannot be started... the arena is invalid or it can not be used.");
                                    Sumo.this.stop();
                                    this.cancel();
                                } else {
                                    Sumo.this.arena.removeItems();
                                    Sumo.this.currentDuel =
                                            new Duel(
                                                    Sumo.this.plugin,
                                                    PlayerUtil.getPlayer(var2),
                                                    PlayerUtil.getPlayer(var9),
                                                    Sumo.this.kit);
                                    Sumo.this.currentDuel.setDoNotTeleport(true);
                                    Sumo.this.currentDuel.setArena(Sumo.this.arena);
                                    Sumo.this.currentDuel.start();
                                    Sumo.this.lastRoundStartTime = System.currentTimeMillis();
                                    this.cancel();
                                    Sumo.this.updateSpectators();
                                }
                            } else {
                                Bukkit.broadcastMessage(
                                        ChatColor.RED + "Error: sumo player is invalid!");
                                Sumo.this.stop();
                                this.cancel();
                            }
                        }
                    }
                })
                .runTaskTimer(this.plugin, 20L, 20L);
    }

    @Override
    public void findArena() {
        for (Arena var2 : this.plugin.getArenasManager().getArenas()) {
            if (var2.getName().toLowerCase().contains("sumoevent")
                    && var2.getKits().contains(this.kit.getName().toLowerCase())) {
                this.arena = var2;
            }
        }
        if (this.arena == null) {
            for (Arena var4 : this.plugin.getArenasManager().getArenas()) {
                if (var4.getName().equalsIgnoreCase("sumoevent")) {
                    this.arena = var4;
                }
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false);
        }
    }

    @Override
    public void teleportToLobby(Player var1) {
        Location var2 = Brackets.getLobbyLocation("sumo");
        if (var2 != null) {
            this.plugin.clear(var1, false, false);
            if (this.allowSpectating && this.arena != null) {
                Teleporter.teleport(var1, this.arena.getCenter());
                this.plugin.getSpectatorHandler().addSpectator(var1);
            } else {
                Teleporter.teleport(var1, var2);
            }
        } else if (this.allowSpectating && this.arena != null) {
            Teleporter.teleport(var1, this.arena.getCenter());
            this.plugin.getSpectatorHandler().addSpectator(var1);
        }
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.xS;
    }
}
