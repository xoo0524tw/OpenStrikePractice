package ga.strikepractice.fights.other;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FFAFight extends AbstractFight {
    private final StrikePractice plugin;
    private final Collection<UUID> players = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private boolean ended;

    public FFAFight(StrikePractice var1) {
        this.plugin = var1;
        this.setStartedAfterCountdown();
    }

    @Override
    public void start() {
        if (this.arena != null) {
            this.arena.setUsing(true, this);
        }
    }

    public void joinPlayer(Player var1, BattleKit var2) {
        if (var1.isOnline()) {
            this.players.add(var1.getUniqueId());
            QueueManager.leaveQueue(var1, true);
            if (this.plugin.getSpectatorHandler().isSpectator(var1)) {
                this.plugin.getSpectatorHandler().removeSpectator(var1, false);
            }
            if (var1.isDead()) {
                var1.spigot().respawn();
                Scheduler.runLater(() -> this.joinPlayer(var1, var2), 2L);
            } else {
                this.plugin.clear(var1, false, false);
                if (!Teleporter.teleport(var1, this.arena.getCenter())) {
                    this.forceEnd(ChatColor.RED + "An error occurred when joining the FFA arena!");
                } else {
                    var1.setHealth(var1.getMaxHealth());
                    var1.setFoodLevel(20);
                    var1.setFireTicks(0);
                    AbstractFight.setCurrentFight(var1, this);
                    var2.giveKit(var1);
                    int var3 = this.plugin.getConfiguration().getInt("ffa-countdown");
                    if (var3 >= 0) {
                        Countdown.startCountdown(
                                Collections.singletonList(var1), var3, var2.isStickSpawn());
                    }
                    var1.closeInventory();
                    var2.sendFightInfo(var1);
                }
            }
        }
    }

    @Override
    public boolean addBlockChange(DefaultCachedBlockChange var1) {
        this.blockChanges.putIfAbsent(var1.getLocation(), var1);
        this.handleDisappear(var1);
        return true;
    }

    @Override
    public boolean allowSpectating() {
        return false;
    }

    @Override
    public boolean hasEnded() {
        return this.ended;
    }

    @Override
    public void setArena(Arena var1) {
        super.setArena(var1);
        this.kit = StrikePractice.getAPI().getKit(var1.getKits().get(0));
        Bukkit.getLogger()
                .info(
                        var1.getName()
                                + " (ffa arena) main kit: "
                                + (this.kit == null ? "null" : this.kit.getName()));
        Bukkit.getLogger().info(var1.getName() + " (ffa arena) all kit options: " + var1.getKits());
    }

    public void setEnded(boolean var1) {
        this.ended = var1;
    }

    @Override
    public boolean canStart() {
        return this.arena != null && this.arena.getCenter() != null;
    }

    @Override
    public void handleDeath(Player var1) {
        if (AbstractFight.getCurrentFight(var1) == this) {
            BattleKit var2 = BattleKit.getCurrentKit(var1);
            AbstractFight.setCurrentFight(var1, null);
            this.plugin.clear(var1, true, true);
            this.players.remove(var1.getUniqueId());
            if (this.plugin.getConfiguration().getBoolean("ffa-rejoin-automatically")) {
                Scheduler.runLater(() -> this.joinPlayer(var1, var2), 4L);
            }
        }
    }

    @Override
    public void forceEnd(String var1) {
        for (Player var3 : this.getPlayersInFight()) {
            this.handleDeath(var3);
            if (var1 != null) {
                var3.sendMessage(var1);
            }
        }
    }

    @Override
    public List<String> getTeammates(Player var1) {
        return Collections.singletonList(var1.getName());
    }

    @Override
    public List<String> getOpponents(Player var1) {
        ArrayList var2 = new ArrayList(this.players.size() - 1);
        for (UUID var4 : this.players) {
            Player var5 = Bukkit.getPlayer(var4);
            if (var5 != null && var5 != var1) {
                var2.add(var5.getName());
            }
        }
        return var2;
    }

    public Collection<UUID> getPlayers() {
        return this.players;
    }
}
