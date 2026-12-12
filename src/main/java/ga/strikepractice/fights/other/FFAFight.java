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

    public FFAFight(StrikePractice plugin) {
        this.plugin = plugin;
        this.setStartedAfterCountdown();
    }

    @Override
    public void start() {
        if (this.arena != null) {
            this.arena.setUsing(true, this);
        }
    }

    public void joinPlayer(Player player, BattleKit kit) {
        if (!player.isOnline()) {
            return;
        }

        this.players.add(player.getUniqueId());
        QueueManager.leaveQueue(player, true);
        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
            this.plugin.getSpectatorHandler().removeSpectator(player, false);
        }
        if (player.isDead()) {
            player.spigot().respawn();
            Scheduler.runLater(() -> this.joinPlayer(player, kit), 2L);
        } else {
            this.plugin.clear(player, false, false);
            if (!Teleporter.teleport(player, this.arena.getCenter())) {
                this.forceEnd(ChatColor.RED + "An error occurred when joining the FFA arena!");
            } else {
                player.setHealth(player.getMaxHealth());
                player.setFoodLevel(20);
                player.setFireTicks(0);
                AbstractFight.setCurrentFight(player, this);
                kit.giveKit(player);
                int ffaCountdown = this.plugin.getConfiguration().getInt("ffa-countdown");
                if (ffaCountdown >= 0) {
                    Countdown.startCountdown(Collections.singletonList(player), ffaCountdown, kit.isStickSpawn());
                }
                player.closeInventory();
                kit.sendFightInfo(player);
            }
        }
    }

    @Override
    public boolean addBlockChange(DefaultCachedBlockChange defaultCachedBlockChange) {
        this.blockChanges.putIfAbsent(defaultCachedBlockChange.getLocation(), defaultCachedBlockChange);
        this.handleDisappear(defaultCachedBlockChange);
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
    public void setArena(Arena arena) {
        super.setArena(arena);
        this.kit = StrikePractice.getAPI().getKit(arena.getKits().get(0));
        Bukkit.getLogger().info(arena.getName() + " (ffa arena) main kit: "
                + (this.kit == null ? "null" : this.kit.getName()));
        Bukkit.getLogger().info(arena.getName() + " (ffa arena) all kit options: " + arena.getKits());
    }

    public void setEnded(boolean ended) {
        this.ended = ended;
    }

    @Override
    public boolean canStart() {
        return this.arena != null && this.arena.getCenter() != null;
    }

    @Override
    public void handleDeath(Player player) {
        if (AbstractFight.getCurrentFight(player) != this) {
            return;
        }

        BattleKit currentKit = BattleKit.getCurrentKit(player);
        AbstractFight.setCurrentFight(player, null);
        this.plugin.clear(player, true, true);
        this.players.remove(player.getUniqueId());
        if (this.plugin.getConfiguration().getBoolean("ffa-rejoin-automatically")) {
            Scheduler.runLater(() -> this.joinPlayer(player, currentKit), 4L);
        }
    }

    @Override
    public void forceEnd(String reason) {
        for (Player player : this.getPlayersInFight()) {
            this.handleDeath(player);
            if (reason != null) {
                player.sendMessage(reason);
            }
        }
    }

    @Override
    public List<String> getTeammates(Player player) {
        return Collections.singletonList(player.getName());
    }

    @Override
    public List<String> getOpponents(Player player) {
        ArrayList<String> opponents = new ArrayList<>(this.players.size() - 1);
        for (UUID playerId : this.players) {
            Player targetPlayer = Bukkit.getPlayer(playerId);
            if (targetPlayer != null && targetPlayer != player) {
                opponents.add(targetPlayer.getName());
            }
        }
        return opponents;
    }

    public Collection<UUID> getPlayers() {
        return this.players;
    }
}
