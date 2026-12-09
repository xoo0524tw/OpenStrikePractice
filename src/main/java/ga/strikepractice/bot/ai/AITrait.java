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

    public AITrait(String var1) {
        super(var1);
    }

    public void resetAI() {
        Player var1 = this.getTarget();
        if (var1 != null && this.npc.isSpawned()) {
            if (!this.npc.getNavigator().isNavigating()
                    || this.npc.getNavigator().getTargetType() != TargetType.ENTITY
                    || !var1.getUniqueId()
                            .equals(
                                    this.npc
                                            .getNavigator()
                                            .getEntityTarget()
                                            .getTarget()
                                            .getUniqueId())) {
                SPDebugger.debug("resetting AI for bot " + this.npc.getName());
                this.botSettings.applyToNPC(this.npc);
                this.npc.getNavigator().setPaused(false);
                this.npc.getNavigator().setTarget(var1, false);
            }
        }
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
        Player var1 = Bukkit.getPlayer(this.currentTarget);
        if (var1 != null
                && var1.isOnline()
                && !StrikePractice.getInstance().getSpectatorHandler().isSpectator(var1)) {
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

    public void applySettings(BotSettings var1) {
        this.botSettings = var1;
        this.onSettingsApplied();
    }

    public int getCurrentCombo() {
        return this.currentCombo;
    }

    public void setTargets(List<UUID> var1) {
        this.targets.clear();
        this.targets.addAll(var1);
        this.updateClosestTarget();
        this.resetAI();
    }

    public void updateClosestTarget() {
        try {
            this.currentTarget =
                    this.targets.stream()
                            .min(
                                    Comparator.comparingDouble(
                                            var1 -> {
                                                Player var2x = Bukkit.getPlayer(var1);
                                                return var2x != null
                                                                && var2x.isOnline()
                                                                && !StrikePractice.getInstance()
                                                                        .getSpectatorHandler()
                                                                        .isSpectator(var2x)
                                                        ? this.getBotPlayer()
                                                                .getLocation()
                                                                .distance(var2x.getLocation())
                                                        : Double.MAX_VALUE;
                                            }))
                            .orElse(null);
        } catch (Throwable var2) {
        }
    }

    public List<UUID> getTargets() {
        return this.targets;
    }

    public void setCurrentTarget(UUID var1) {
        this.currentTarget = var1;
    }

    public boolean isBotComboing() {
        return this.botComboing;
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent var1) {
        Entity var2 = var1.getDamager();
        Entity var3 = var1.getEntity();
        if (var2.equals(this.npc.getEntity()) && var3.getUniqueId().equals(this.currentTarget)) {
            if (!this.botComboing) {
                this.currentCombo = 0;
            }
            this.currentCombo++;
            this.botComboing = true;
        } else if (var3.equals(this.npc.getEntity())) {
            if (this.botComboing) {
                this.currentCombo = 0;
            }
            this.currentCombo++;
            this.botComboing = false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerTeleport(PlayerTeleportEvent var1) {
        Player var2 = var1.getPlayer();
        Player var3 = this.getBotPlayer();
        if (var3 != null) {
            if (var2.getUniqueId().equals(this.getBotPlayer().getUniqueId())) {
                if (this.teleportResetTask != null) {
                    this.teleportResetTask.cancel();
                }
                this.teleportResetTask =
                        Bukkit.getScheduler()
                                .runTaskLater(StrikePractice.getInstance(), this::resetAI, 22L);
            }
        }
    }
}
