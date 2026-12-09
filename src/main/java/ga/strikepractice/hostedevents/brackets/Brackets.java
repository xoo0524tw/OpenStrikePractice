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

    public Brackets(StrikePractice var1) {
        this.plugin = var1;
        this.allowSpectating = var1.getConfiguration().getBoolean("allow-brackets-spectating");
    }

    @Override
    public void start() {
        PvPEventStartEvent var1 = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(var1);
        if (!var1.isCancelled()) {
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
        for (String var2 : this.players.keySet()) {
            Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null) {
                if (this.allowSpectating && this.arena != null) {
                    Teleporter.teleport(var3, this.arena.getCenter());
                    this.plugin.getSpectatorHandler().addSpectator(var3);
                } else {
                    this.teleportToLobby(var3);
                }
            }
        }
        this.startNextFight();
    }

    public boolean hasEnoughPlayers() {
        int var1 = 0;
        for (String var3 : this.players.keySet()) {
            if (Bukkit.getPlayer(var3) != null) {
                var1++;
            }
        }
        return var1 >= 2;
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
                this.currentDuel.forceEnd(ChatColor.RED + "Brackets event ended.");
            } else if (this.arena != null && this.arena.isUsing()) {
                this.arena.setUsing(false, null);
            }
            (new BukkitRunnable() {

                        public void run() {
                            for (String var2 : Brackets.this.players.keySet()) {
                                final Player var3 = Bukkit.getPlayer(var2);
                                if (var3 != null) {
                                    Brackets.this.plugin.sendMessage(var3, "event-stopped");
                                    if (Brackets.this
                                            .plugin
                                            .getSpectatorHandler()
                                            .isSpectator(var3)) {
                                        Brackets.this
                                                .plugin
                                                .getSpectatorHandler()
                                                .removeSpectator(var3, true);
                                    }
                                    Brackets.this.plugin.clear(var3, true, true);
                                    (new BukkitRunnable() {

                                                public void run() {
                                                    if (var3 != null) {
                                                        Brackets.this.plugin.clear(
                                                                var3, true, true);
                                                    }
                                                }
                                            })
                                            .runTaskLater(Brackets.this.plugin, 40L);
                                }
                            }
                            Brackets.this.players.clear();
                        }
                    })
                    .runTaskLater(
                            this.plugin,
                            20L
                                    * this.plugin
                                            .getConfiguration()
                                            .getInt("wait-before-teleport")
                                            .intValue());
            this.clearCurrentFight();
            this.clearSpectators();
            BracketsCommand.brackets = null;
            BracketsCommand.starting = false;
        }
    }

    void clearCurrentFight() {
        this.p1 = null;
        this.p2 = null;
        this.currentDuel = null;
    }

    protected void clearSpectators() {
        for (UUID var2 : this.spectators) {
            final Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null) {
                this.plugin.sendMessage(var3, "event-stopped");
                if (StrikePractice.disabling) {
                    if (this.plugin.getSpectatorHandler().isSpectator(var3)) {
                        this.plugin.getSpectatorHandler().removeSpectator(var3, true);
                    }
                    this.plugin.clear(var3, true, true);
                } else {
                    (new BukkitRunnable() {

                                public void run() {
                                    if (Brackets.this
                                            .plugin
                                            .getSpectatorHandler()
                                            .isSpectator(var3)) {
                                        Brackets.this
                                                .plugin
                                                .getSpectatorHandler()
                                                .removeSpectator(var3, true);
                                    }
                                }
                            })
                            .runTaskLater(this.plugin, 20L);
                }
            }
        }
    }

    public String getEstimatedTimeLeft() {
        if (!this.hasStarted) {
            return "--:--";
        }
        int var1 = this.players.size() - 1;
        int var2 = this.totalPlayers - this.players.size();
        long var3 = System.currentTimeMillis() - this.startTime;
        long var5 = System.currentTimeMillis() - this.lastRoundStartTime;
        long var7;
        if (var2 > 0) {
            var7 = var3 / var2;
        } else if (var5 > 30L) {
            var7 = var5;
        } else {
            var7 = 30L;
        }
        long var9 = var7 * var1 - var5;
        if (var9 < 5000L) {
            var9 = 5000L;
        }
        return new SimpleDateFormat("mm:ss").format(new Date(var9 + StrikePractice.dateFix));
    }

    public void startNextFight() {
        (new BukkitRunnable() {

                    public void run() {
                        if (!Brackets.this.hasEnoughPlayers()) {
                            this.cancel();
                        } else if (Brackets.this.arena == null
                                || !Brackets.this.arena.needsRollback()
                                        && !Brackets.this.arena.isUsing()) {
                            int var1 = 0;
                            String var2 = null;
                            for (Entry var4 : Brackets.this.players.entrySet()) {
                                if (!(Boolean) var4.getValue()) {
                                    var1++;
                                    var2 = (String) var4.getKey();
                                }
                            }
                            if (var1 < 2) {
                                HashSet var7 = new HashSet();
                                for (String var5 : Brackets.this.players.keySet()) {
                                    if (var5 != null && Bukkit.getPlayer(var5) != null) {
                                        var7.add(var5);
                                    }
                                }
                                Brackets.this.players.clear();
                                for (String var16 : (Iterable<String>) (var7)) {
                                    Brackets.this.players.put(var16, false);
                                }
                            }
                            if (var2 == null) {
                                for (Entry var12 : Brackets.this.players.entrySet()) {
                                    if (!(Boolean) var12.getValue()) {
                                        var2 = (String) var12.getKey();
                                        if (StrikePractice.random.nextInt(
                                                        Brackets.this.players.size())
                                                == 0) {
                                            break;
                                        }
                                    }
                                }
                            }
                            Brackets.this.players.put(var2, true);
                            String var9 = null;
                            for (Entry var17 : Brackets.this.players.entrySet()) {
                                if (!(Boolean) var17.getValue()) {
                                    var9 = (String) var17.getKey();
                                    if (StrikePractice.random.nextInt(Brackets.this.players.size())
                                            == 0) {
                                        break;
                                    }
                                }
                            }
                            Brackets.this.players.put(var9, true);
                            if (var2 != null
                                    && var9 != null
                                    && Bukkit.getPlayer(var2) != null
                                    && Bukkit.getPlayer(var9) != null) {
                                Brackets.this.p1 = var2;
                                Brackets.this.p2 = var9;
                                for (String var18 : Brackets.this.players.keySet()) {
                                    Player var6 = Bukkit.getPlayer(var18);
                                    if (var6 != null) {
                                        Brackets.this.plugin.sendMessage(
                                                var6,
                                                "brackets-next-fight",
                                                MapUtil.mapOf(
                                                        "<player1>", var2, "<player2>", var9));
                                    }
                                }
                                if (Brackets.this.arena == null) {
                                    Brackets.this.findArena();
                                }
                                if (Brackets.this.arena == null) {
                                    Bukkit.broadcastMessage(
                                            ChatColor.RED
                                                    + "Brackets cannot be started... the arena is invalid or it can not be used.");
                                    Brackets.this.stop();
                                    this.cancel();
                                } else {
                                    Brackets.this.arena.removeItems();
                                    BattleKit var15 =
                                            RandomKitHelper.selectRandomKit(
                                                    Brackets.this.kit,
                                                    false,
                                                    BattleKitType.BRACKETS);
                                    Brackets.this.currentDuel =
                                            new Duel(
                                                    Brackets.this.plugin,
                                                    PlayerUtil.getPlayer(var2),
                                                    PlayerUtil.getPlayer(var9),
                                                    var15);
                                    Brackets.this.currentDuel.setDoNotTeleport(true);
                                    Brackets.this.currentDuel.setArena(Brackets.this.arena);
                                    Brackets.this.currentDuel.start();
                                    Brackets.this.lastRoundStartTime = System.currentTimeMillis();
                                    this.cancel();
                                    Brackets.this.updateSpectators();
                                }
                            } else {
                                Bukkit.broadcastMessage(
                                        ChatColor.RED + "Error: brackets player is invalid!");
                                Brackets.this.stop();
                                this.cancel();
                            }
                        }
                    }
                })
                .runTaskTimer(this.plugin, 20L, 20L);
    }

    protected void updateSpectators() {
        for (UUID var2 : Collections.unmodifiableSet(this.spectators)) {
            Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null
                    && !AbstractFight.isInFight(var3)
                    && !StrikePractice.getAPI().isInQueue(var3)) {
                Location var4 = var3.getLocation();
                if (var4.getWorld() != this.arena.getCenter().getWorld()
                        || !this.plugin.getSpectatorHandler().isSpectator(var3)
                        || var4.distanceSquared(this.arena.getCenter()) > 5625.0) {
                    Teleporter.teleport(var3, this.arena.getCenter());
                }
                this.plugin.getSpectatorHandler().addSpectator(var3, this.currentDuel);
            } else {
                this.spectators.remove(var2);
            }
        }
    }

    public void teleportToLobby(Player var1) {
        Location var2 = getLobbyLocation("brackets");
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

    public void findArena() {
        for (Arena var2 : this.plugin.getArenasManager().getArenas()) {
            if (var2.getName().toLowerCase().contains("brackets")
                    && var2.getKits().contains(this.kit.getName().toLowerCase())) {
                this.arena = var2;
                this.arena.setCustomMaxChangesPerTick(20);
            }
        }
        if (this.arena == null) {
            for (Arena var4 : this.plugin.getArenasManager().getArenas()) {
                if (var4.getName().equalsIgnoreCase("brackets")) {
                    this.arena = var4;
                    this.arena.setCustomMaxChangesPerTick(20);
                }
            }
        }
        if (this.arena != null) {
            this.arena.setUsing(false);
        }
    }

    public static Location getLobbyLocation(String var0) {
        Object var1 = StrikePractice.getInstance().getConfiguration().get(var0 + ".lobby");
        if (var1 == null) {
            Bukkit.getLogger().warning(ChatColor.RED + "Brackets lobby is not valid!");
            return null;
        } else {
            return ((SerializableLocation) var1).toLocation();
        }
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

    public void setKit(BattleKit var1) {
        this.kit = var1;
    }

    public void setP1(String var1) {
        this.p1 = var1;
    }

    public void setP2(String var1) {
        this.p2 = var1;
    }

    @Deprecated
    public void setAlivePlayers(HashMap<String, Boolean> var1) {
        this.players = var1;
    }

    public void setPlayers(Map<String, Boolean> var1) {
        this.players = var1;
    }

    public void setHasStarted(boolean var1) {
        this.hasStarted = var1;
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
