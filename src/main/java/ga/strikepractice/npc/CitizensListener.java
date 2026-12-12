package ga.strikepractice.npc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.bot.ai.CombatVersion;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.Scheduler;

import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.event.NPCDespawnEvent;
import net.citizensnpcs.api.event.NPCSpawnEvent;
import net.citizensnpcs.api.npc.NPC;

import org.bukkit.entity.Damageable;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;

public class CitizensListener implements Listener {
    @EventHandler
    public void onDespawn(NPCDespawnEvent event) {
        try {
            CitizensNPC citizensNPC = CitizensNPC.npcMap.get(event.getNPC().getUniqueId());
            if (citizensNPC != null) {
                CombatTask combatTask = citizensNPC.combatTask;
                if (combatTask != null) {
                    combatTask.cancel();
                    if (event.getReason() == DespawnReason.PENDING_RESPAWN) {
                        Scheduler.runLater(() -> citizensNPC.combatTask = new CombatTask(citizensNPC,
                                combatTask.players, combatTask.fight, combatTask.difficulty), 5L);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity().hasMetadata("BOT_PEARL") && event.getEntity().getShooter() != null
                && event.getEntity().getShooter() instanceof LivingEntity)) {
            return;
        }

        LivingEntity livingEntity = (LivingEntity) event.getEntity().getShooter();
        CitizensNPC citizensNPC = CitizensNPC.npcMap.get(livingEntity.getUniqueId());
        if (!(citizensNPC != null && citizensNPC.getBukkitEntity() == livingEntity)) {
            return;
        }

        citizensNPC.getNPC().getNavigator().cancelNavigation();
        Scheduler.runLater(() -> {
            if (citizensNPC.getNPC() != null && citizensNPC.getBukkitEntity() != null) {
                citizensNPC.getNPC().teleport(event.getEntity().getLocation().add(0.0, 1.0, 0.0),
                        TeleportCause.ENDER_PEARL);
                citizensNPC.getBukkitEntity().damage(0.2);
            }
        },
        1L);
    }

    @EventHandler
    public void onPotionSplash(PotionSplashEvent event) {
        ProjectileSource projectileSource = event.getEntity().getShooter();
        if (!(projectileSource instanceof Player)) {
            return;
        }

        Player player = (Player) projectileSource;
        if (!player.hasMetadata("NPC")) {
            return;
        }

        NPC npc = NPCUtil.getNPCRegistry().getByUniqueId(player.getUniqueId());
        if (!(npc != null && npc.hasTrait(CombatVersion.current().getTraitClass()))) {
            return;
        }

        ThrownPotion thrownPotion = event.getPotion();
        AITrait aiTrait = (AITrait) npc.getOrAddTrait(CombatVersion.current().getTraitClass());
        if (!thrownPotion.getEffects().stream().map(PotionEffect::getType)
                .anyMatch(PotionEffectType.HEAL::equals)) {
            return;
        }

        if (StrikePractice.random.nextDouble() * 100.0 >= aiTrait.getBotSettings().getHitMissChance()) {
            event.setIntensity(player, 1.0);
        } else {
            event.setIntensity(player, 0.0);
        }
    }

    @EventHandler
    public void onSpawn(NPCSpawnEvent event) {
        if (!(event.getNPC() != null && event.getNPC().getEntity() instanceof Damageable)) {
            return;
        }

        Damageable damageable = (Damageable) event.getNPC().getEntity();
        if (damageable != null && damageable.getHealth() <= 0.0) {
            event.setCancelled(true);
        }
    }
}
