package ga.strikepractice.hostedevents.brackets;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.events.PvPEventStartEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerUtil;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Brackets implements PvPEvent {
    protected Map<String, Boolean> players = new HashMap<>();

    public final Set<UUID> spectators = Collections.newSetFromMap(new ConcurrentHashMap<>());

    protected BattleKit kit;
    protected StrikePractice plugin;
    protected String p1;
    protected String p2;
    protected boolean hasStarted;
    protected boolean stopped;
    protected Duel currentDuel;
    protected Arena arena;
    protected long startTime;
    protected boolean allowSpectating;
    public int totalPlayers;
    protected long lastRoundStartTime;

    public Brackets(StrikePractice plugin) {
        this.plugin = plugin;
        this.allowSpectating = plugin.getConfiguration().getBoolean("allow-brackets-spectating");
    }

    @Override
    public void start() {
        PvPEventStartEvent event = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled()) {
            this.startEvent();
        }
    }

    public void startEvent() {
        this.startTime = System.currentTimeMillis();
        this.hasStarted = true;
        this.findArena();
        this.totalPlayers = this.players.size();
        if (this.arena != null) {
            this.arena.setBuild(this.kit.isBuild());
        }
        for (String playerName : this.players.keySet()) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                if (this.allowSpectating && this.arena != null) {
                    Teleporter.teleport(player, this.arena.getCenter());
                    this.plugin.getSpectatorHandler().addSpectator(player);
                } else {
                    this.teleportToLobby(player);
                }
            }
        }
        this.startNextFight();
    }

    public boolean hasEnoughPlayers() {
        int count = 0;
        for (String playerName : this.players.keySet()) {
            if (Bukkit.getPlayer(playerName) != null) {
                count++;
            }
        }
        return count >= 2;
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
            this.currentDuel.forceEnd(ChatColor.RED + "Brackets event ended.");
        } else if (this.arena != null && this.arena.isUsing()) {
            this.arena.setUsing(false, null);
        }
        (new BukkitRunnable() {
            public void run() {
                for (String playerName : Brackets.this.players.keySet()) {
                    final Player player = Bukkit.getPlayer(playerName);
                    if (player != null) {
                        Brackets.this.plugin.sendMessage(player, "event-stopped");
                        if (Brackets.this.plugin.getSpectatorHandler().isSpectator(player)) {
                            Brackets.this.plugin.getSpectatorHandler().removeSpectator(player, true);
                        }
                        Brackets.this.plugin.clear(player, true, true);
                        (new BukkitRunnable() {
                            public void run() {
                                if (player != null) {
                                    Brackets.this.plugin.clear(player, true, true);
                                }
                            }
                        }).runTaskLater(Brackets.this.plugin, 40L);
                    }
                }
                Brackets.this.players.clear();
            }
        }).runTaskLater(this.plugin, 20L * this.plugin
                .getConfiguration().getInt("wait-before-teleport").intValue());
        this.clearCurrentFight();
        this.clearSpectators();
        BracketsCommand.brackets = null;
        BracketsCommand.starting = false;
    }

    void clearCurrentFight() {
        this.p1 = null;
        this.p2 = null;
        this.currentDuel = null;
    }

    protected void clearSpectators() {
        for (UUID playerId : this.spectators) {
            final Player player = Bukkit.getPlayer(playerId);
            if (player != null) {
                this.plugin.sendMessage(player, "event-stopped");
                if (StrikePractice.disabling) {
                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                        this.plugin.getSpectatorHandler().removeSpectator(player, true);
                    }
                    this.plugin.clear(player, true, true);
                } else {
                    (new BukkitRunnable() {
                        public void run() {
                            if (!Brackets.this.plugin.getSpectatorHandler().isSpectator(player)) {
                                return;
                            }

                            Brackets.this.plugin.getSpectatorHandler().removeSpectator(player, true);
                        }
                    }).runTaskLater(this.plugin, 20L);
                }
            }
        }
    }

    public String getEstimatedTimeLeft() {
        if (!this.hasStarted) {
            return "--:--";
        }
        int remainingMatches = this.players.size() - 1;
        int size = this.totalPlayers - this.players.size();
        long elapsedMillis = System.currentTimeMillis() - this.startTime;
        long timeSpent = System.currentTimeMillis() - this.lastRoundStartTime;
        long matchDuration;
        if (size > 0) {
            matchDuration = elapsedMillis / size;
        } else if (timeSpent > 30L) {
            matchDuration = timeSpent;
        } else {
            matchDuration = 30L;
        }
        long remainingTime = matchDuration * remainingMatches - timeSpent;
        if (remainingTime < 5000L) {
            remainingTime = 5000L;
        }
        return new SimpleDateFormat("mm:ss").format(new Date(remainingTime + StrikePractice.dateFix));
    }

    public void startNextFight() {
        (new BukkitRunnable() {
            public void run() {
                if (!Brackets.this.hasEnoughPlayers()) {
                    this.cancel();
                } else if (Brackets.this.arena == null || !Brackets.this.arena.needsRollback()
                        && !Brackets.this.arena.isUsing()) {
                    int index = 0;
                    String playerName = null;
                    for (Entry<String, Boolean> entry : Brackets.this.players.entrySet()) {
                        if (!entry.getValue()) {
                            index++;
                            playerName = entry.getKey();
                        }
                    }
                    if (index < 2) {
                        HashSet<String> members = new HashSet<>();
                        for (String currentPlayerName : Brackets.this.players.keySet()) {
                            if (currentPlayerName != null && Bukkit.getPlayer(currentPlayerName) != null) {
                                members.add(currentPlayerName);
                            }
                        }
                        Brackets.this.players.clear();
                        for (String name : (Iterable<String>) (members)) {
                            Brackets.this.players.put(name, false);
                        }
                    }
                    if (playerName == null) {
                        for (Entry<String, Boolean> entry : Brackets.this.players.entrySet()) {
                            if (!entry.getValue()) {
                                playerName = entry.getKey();
                                if (StrikePractice.random.nextInt(Brackets.this.players.size()) == 0) {
                                    break;
                                }
                            }
                        }
                    }
                    Brackets.this.players.put(playerName, true);
                    String selectedPlayer = null;
                    for (Entry<String, Boolean> entry : Brackets.this.players.entrySet()) {
                        if (!entry.getValue()) {
                            selectedPlayer = entry.getKey();
                            if (StrikePractice.random.nextInt(Brackets.this.players.size()) == 0) {
                                break;
                            }
                        }
                    }
                    Brackets.this.players.put(selectedPlayer, true);
                    if (playerName != null && selectedPlayer != null && Bukkit.getPlayer(playerName) != null
                            && Bukkit.getPlayer(selectedPlayer) != null) {
                        Brackets.this.p1 = playerName;
                        Brackets.this.p2 = selectedPlayer;
                        for (String currentPlayerName : Brackets.this.players.keySet()) {
                            Player player = Bukkit.getPlayer(currentPlayerName);
                            if (player != null) {
                                Brackets.this.plugin.sendMessage(player, "brackets-next-fight",
                                        MapUtil.mapOf("<player1>", playerName, "<player2>", selectedPlayer));
                            }
                        }
                        if (Brackets.this.arena == null) {
                            Brackets.this.findArena();
                        }
                        if (Brackets.this.arena == null) {
                            Bukkit.broadcastMessage(ChatColor.RED
                                    + "Brackets cannot be started... the arena is invalid or it can not be used.");
                            Brackets.this.stop();
                            this.cancel();
                        } else {
                            Brackets.this.arena.removeItems();
                            BattleKit kit = RandomKitHelper.selectRandomKit(Brackets.this.kit,
                                    false, BattleKitType.BRACKETS);
                            Brackets.this.currentDuel = new Duel(Brackets.this.plugin,
                                    PlayerUtil.getPlayer(playerName), PlayerUtil.getPlayer(selectedPlayer), kit);
                            Brackets.this.currentDuel.setDoNotTeleport(true);
                            Brackets.this.currentDuel.setArena(Brackets.this.arena);
                            Brackets.this.currentDuel.start();
                            Brackets.this.lastRoundStartTime = System.currentTimeMillis();
                            this.cancel();
                            Brackets.this.updateSpectators();
                        }
                    } else {
                        Bukkit.broadcastMessage(ChatColor.RED + "Error: brackets player is invalid!");
                        Brackets.this.stop();
                        this.cancel();
                    }
                }
            }
        }).runTaskTimer(this.plugin, 20L, 20L);
    }

    protected void updateSpectators() {
        for (UUID playerId : Collections.unmodifiableSet(this.spectators)) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && !AbstractFight.isInFight(player) && !StrikePractice.getAPI().isInQueue(player)) {
                Location location = player.getLocation();
                if (location.getWorld() != this.arena.getCenter().getWorld()
                        || !this.plugin.getSpectatorHandler().isSpectator(player)
                        || location.distanceSquared(this.arena.getCenter()) > 5625.0) {
                    Teleporter.teleport(player, this.arena.getCenter());
                }
                this.plugin.getSpectatorHandler().addSpectator(player, this.currentDuel);
            } else {
                this.spectators.remove(playerId);
            }
        }
    }

    public void teleportToLobby(Player player) {
        Location lobbyLocation = getLobbyLocation("brackets");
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

    public void findArena() {
        for (Arena arena : this.plugin.getArenasManager().getArenas()) {
            if (arena.getName().toLowerCase().contains("brackets")
                    && arena.getKits().contains(this.kit.getName().toLowerCase())) {
                this.arena = arena;
                this.arena.setCustomMaxChangesPerTick(20);
            }
        }
        if (this.arena == null) {
            for (Arena arena : this.plugin.getArenasManager().getArenas()) {
                if (arena.getName().equalsIgnoreCase("brackets")) {
                    this.arena = arena;
                    this.arena.setCustomMaxChangesPerTick(20);
                }
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false);
        }
    }

    public static Location getLobbyLocation(String worldName) {
        Object configuration = StrikePractice.getInstance().getConfiguration().get(worldName + ".lobby");
        if (configuration == null) {
            Bukkit.getLogger().warning(ChatColor.RED + "Brackets lobby is not valid!");
            return null;
        }
        return ((SerializableLocation) configuration).toLocation();
    }

    public String getP1() {
        return this.p1;
    }

    public Duel getCurrentDuel() {
        return this.currentDuel;
    }

    public String getP2() {
        return this.p2;
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    @Deprecated
    public HashMap<String, Boolean> getPlayersMap() {
        return (HashMap<String, Boolean>) this.players;
    }

    public Map<String, Boolean> getPlayers() {
        return this.players;
    }

    @Override
    public long getStartTime() {
        return this.startTime;
    }

    public Arena getArena() {
        return this.arena;
    }

    @Override
    public boolean hasStarted() {
        return this.hasStarted;
    }

    public void setKit(BattleKit kit) {
        this.kit = kit;
    }

    public void setP1(String p1) {
        this.p1 = p1;
    }

    public void setP2(String p2) {
        this.p2 = p2;
    }

    @Deprecated
    public void setAlivePlayers(HashMap<String, Boolean> players) {
        this.players = players;
    }

    public void setPlayers(Map<String, Boolean> players) {
        this.players = players;
    }

    public void setHasStarted(boolean hasStarted) {
        this.hasStarted = hasStarted;
    }

    @Override
    public long getPhaseDuration() {
        return this.getCurrentDuel() != null ? this.getCurrentDuel().getDuration() : 0L;
    }

    @Override
    public int getTotalPlayers() {
        return this.totalPlayers;
    }

    @Override
    public int getPlayersLeft() {
        return this.players.size();
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.xR;
    }
}
