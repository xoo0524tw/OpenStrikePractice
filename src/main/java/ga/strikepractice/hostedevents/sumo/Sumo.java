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
    public Sumo(StrikePractice plugin) {
        super(plugin);
    }

    @Override
    public void start() {
        PvPEventStartEvent event = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled()) {
            super.startEvent();
        }
    }

    @Override
    public void stop() {
        if (this.stopped) {
            return;
        }

        this.stopped = true;
        PvPEventEndEvent event = new PvPEventEndEvent(this, null);
        Bukkit.getPluginManager().callEvent(event);
        this.totalPlayers = 0;
        this.hasStarted = false;
        if (this.currentDuel != null && !this.currentDuel.hasEnded()) {
            this.currentDuel.forceEnd(ChatColor.RED + "Sumo event ended.");
        } else if (this.arena != null && this.arena.isUsing()) {
            this.arena.setUsing(false, null);
        }
        (new BukkitRunnable() {
            public void run() {
                for (String playerName : Sumo.this.players.keySet()) {
                    final Player player = Bukkit.getPlayer(playerName);
                    if (player != null) {
                        Sumo.this.plugin.sendMessage(player, "event-stopped");
                        if (Sumo.this.plugin.getSpectatorHandler().isSpectator(player)) {
                            Sumo.this.plugin.getSpectatorHandler().removeSpectator(player, true);
                        }
                        Sumo.this.plugin.clear(player, true, true);
                        (new BukkitRunnable() {
                            public void run() {
                                if (player != null) {
                                    Sumo.this.plugin.clear(player, true, true);
                                }
                            }
                        }).runTaskLater(Sumo.this.plugin, 40L);
                    }
                }
                Sumo.this.players.clear();
            }
        }).runTaskLater(this.plugin, 20L * this.plugin
                .getConfiguration().getInt("wait-before-teleport").intValue());
        this.p1 = null;
        this.p2 = null;
        this.clearSpectators();
        SumoCommand.sumo = null;
        SumoCommand.starting = false;
    }

    @Override
    public void startNextFight() {
        (new BukkitRunnable() {
            public void run() {
                if (!Sumo.this.hasEnoughPlayers()) {
                    this.cancel();
                } else if (Sumo.this.arena == null
                        || !Sumo.this.arena.needsRollback() && !Sumo.this.arena.isUsing()) {
                    int index = 0;
                    String playerName = null;
                    for (String currentPlayerName : Sumo.this.players.keySet()) {
                        if (!Sumo.this.players.get(currentPlayerName)) {
                            index++;
                            playerName = currentPlayerName;
                        }
                    }
                    if (index < 2) {
                        HashSet<String> members = new HashSet<>();
                        for (String currentPlayerName : Sumo.this.players.keySet()) {
                            if (currentPlayerName != null && Bukkit.getPlayer(currentPlayerName) != null) {
                                members.add(currentPlayerName);
                            }
                        }
                        Sumo.this.players.clear();
                        for (String currentPlayerName : (Iterable<String>) (members)) {
                            Sumo.this.players.put(currentPlayerName, false);
                        }
                    }
                    if (playerName == null) {
                        for (String currentPlayerName : Sumo.this.players.keySet()) {
                            if (!Sumo.this.players.get(currentPlayerName)) {
                                playerName = currentPlayerName;
                                if (StrikePractice.random.nextInt(Sumo.this.players.size()) == 0) {
                                    break;
                                }
                            }
                        }
                    }
                    Sumo.this.players.put(playerName, true);
                    String selectedPlayer = null;
                    for (String currentPlayerName : Sumo.this.players.keySet()) {
                        if (!Sumo.this.players.get(currentPlayerName)) {
                            selectedPlayer = currentPlayerName;
                            if (StrikePractice.random.nextInt(Sumo.this.players.size()) == 0) {
                                break;
                            }
                        }
                    }
                    Sumo.this.players.put(selectedPlayer, true);
                    if (playerName != null && selectedPlayer != null && Bukkit.getPlayer(playerName) != null
                            && Bukkit.getPlayer(selectedPlayer) != null) {
                        Sumo.this.p1 = playerName;
                        Sumo.this.p2 = selectedPlayer;
                        for (String currentPlayerName : Sumo.this.getPlayers().keySet()) {
                            Player player = Bukkit.getPlayer(currentPlayerName);
                            if (player != null) {
                                Sumo.this.plugin.sendMessage(player, "sumo-next-fight",
                                        MapUtil.mapOf("<player1>", playerName, "<player2>", selectedPlayer));
                            }
                        }
                        if (Sumo.this.arena == null) {
                            Sumo.this.findArena();
                        }
                        if (Sumo.this.arena == null) {
                            Bukkit.broadcastMessage(ChatColor.RED
                                    + "Sumo cannot be started... the arena is invalid or it can not be used.");
                            Sumo.this.stop();
                            this.cancel();
                        } else {
                            Sumo.this.arena.removeItems();
                            Sumo.this.currentDuel = new Duel(Sumo.this.plugin, PlayerUtil.getPlayer(playerName),
                                    PlayerUtil.getPlayer(selectedPlayer), Sumo.this.kit);
                            Sumo.this.currentDuel.setDoNotTeleport(true);
                            Sumo.this.currentDuel.setArena(Sumo.this.arena);
                            Sumo.this.currentDuel.start();
                            Sumo.this.lastRoundStartTime = System.currentTimeMillis();
                            this.cancel();
                            Sumo.this.updateSpectators();
                        }
                    } else {
                        Bukkit.broadcastMessage(ChatColor.RED + "Error: sumo player is invalid!");
                        Sumo.this.stop();
                        this.cancel();
                    }
                }
            }
        }).runTaskTimer(this.plugin, 20L, 20L);
    }

    @Override
    public void findArena() {
        for (Arena arena : this.plugin.getArenasManager().getArenas()) {
            if (arena.getName().toLowerCase().contains("sumoevent")
                    && arena.getKits().contains(this.kit.getName().toLowerCase())) {
                this.arena = arena;
            }
        }
        if (this.arena == null) {
            for (Arena arena : this.plugin.getArenasManager().getArenas()) {
                if (arena.getName().equalsIgnoreCase("sumoevent")) {
                    this.arena = arena;
                }
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false);
        }
    }

    @Override
    public void teleportToLobby(Player player) {
        Location lobbyLocation = Brackets.getLobbyLocation("sumo");
        if (lobbyLocation != null) {
            this.plugin.clear(player, false, false);
            if (this.allowSpectating && this.arena != null) {
                Teleporter.teleport(player, this.arena.getCenter());
                this.plugin.getSpectatorHandler().addSpectator(player);
            } else {
                Teleporter.teleport(player, lobbyLocation);
            }
        } else if (this.allowSpectating && this.arena != null) {
            Teleporter.teleport(player, this.arena.getCenter());
            this.plugin.getSpectatorHandler().addSpectator(player);
        }
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.xS;
    }
}
