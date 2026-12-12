package ga.strikepractice.bot.ai;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.BotSettings;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import net.citizensnpcs.api.ai.TargetType;
import net.citizensnpcs.api.trait.Trait;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public abstract class AITrait extends Trait {
    private final List<UUID> targets = new ArrayList<>();
    private BotSettings botSettings;
    private int currentCombo;
    private UUID currentTarget;
    private boolean botComboing;
    private BukkitTask teleportResetTask;

    public AITrait(String traitName) {
        super(traitName);
    }

    public void resetAI() {
        Player target = this.getTarget();
        if (!(target != null && this.npc.isSpawned())) {
            return;
        }

        if (!(!this.npc.getNavigator().isNavigating()
                || this.npc.getNavigator().getTargetType() != TargetType.ENTITY || !target.getUniqueId()
                .equals(this.npc.getNavigator().getEntityTarget().getTarget().getUniqueId()))) {
            return;
        }

        SPDebugger.debug("resetting AI for bot " + this.npc.getName());
        this.botSettings.applyToNPC(this.npc);
        this.npc.getNavigator().setPaused(false);
        this.npc.getNavigator().setTarget(target, false);
    }

    public Player getBotPlayer() {
        return NPCUtil.getPlayer(this.npc);
    }

    public Player getTarget() {
        if (this.targets.isEmpty()) {
            return null;
        }
        if (this.currentTarget == null) {
            Scheduler.runAsync(this::updateClosestTarget);
            return null;
        }
        Player player = Bukkit.getPlayer(this.currentTarget);
        if (player != null && player.isOnline()
                && !StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)) {
            return Bukkit.getPlayer(this.currentTarget);
        }
        this.targets.remove(this.currentTarget);
        this.currentTarget = null;
        this.updateClosestTarget();
        return null;
    }

    public BotSettings getBotSettings() {
        return this.botSettings;
    }

    public void onSettingsApplied() {}

    public void applySettings(BotSettings botSettings) {
        this.botSettings = botSettings;
        this.onSettingsApplied();
    }

    public int getCurrentCombo() {
        return this.currentCombo;
    }

    public void setTargets(List<UUID> playerIds) {
        this.targets.clear();
        this.targets.addAll(playerIds);
        this.updateClosestTarget();
        this.resetAI();
    }

    public void updateClosestTarget() {
        try {
            this.currentTarget = this.targets.stream().min(Comparator.comparingDouble(playerId -> {
                Player player = Bukkit.getPlayer(playerId);
                return player != null && player.isOnline() && !StrikePractice.getInstance()
                        .getSpectatorHandler().isSpectator(player) ? this.getBotPlayer()
                        .getLocation().distance(player.getLocation()) : Double.MAX_VALUE;
            })).orElse(null);
        } catch (Throwable ignored) {
        }
    }

    public List<UUID> getTargets() {
        return this.targets;
    }

    public void setCurrentTarget(UUID currentTarget) {
        this.currentTarget = currentTarget;
    }

    public boolean isBotComboing() {
        return this.botComboing;
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        Entity entity = event.getDamager();
        Entity damagedEntity = event.getEntity();
        if (entity.equals(this.npc.getEntity()) && damagedEntity.getUniqueId().equals(this.currentTarget)) {
            if (!this.botComboing) {
                this.currentCombo = 0;
            }
            this.currentCombo++;
            this.botComboing = true;
        } else if (damagedEntity.equals(this.npc.getEntity())) {
            if (this.botComboing) {
                this.currentCombo = 0;
            }
            this.currentCombo++;
            this.botComboing = false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        Player botPlayer = this.getBotPlayer();
        if (botPlayer == null) {
            return;
        }

        if (!player.getUniqueId().equals(this.getBotPlayer().getUniqueId())) {
            return;
        }

        if (this.teleportResetTask != null) {
            this.teleportResetTask.cancel();
        }
        this.teleportResetTask = Bukkit.getScheduler()
                .runTaskLater(StrikePractice.getInstance(), this::resetAI, 22L);
    }
}
