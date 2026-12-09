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
    public void onDespawn(NPCDespawnEvent var1) {
        try {
            CitizensNPC var2 = CitizensNPC.npcMap.get(var1.getNPC().getUniqueId());
            if (var2 != null) {
                CombatTask var3 = var2.combatTask;
                if (var3 != null) {
                    var3.cancel();
                    if (var1.getReason() == DespawnReason.PENDING_RESPAWN) {
                        Scheduler.runLater(
                                () ->
                                        var2.combatTask =
                                                new CombatTask(
                                                        var2,
                                                        var3.players,
                                                        var3.fight,
                                                        var3.difficulty),
                                5L);
                    }
                }
            }
        } catch (Exception var4) {
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent var1) {
        if (var1.getEntity().hasMetadata("BOT_PEARL")
                && var1.getEntity().getShooter() != null
                && var1.getEntity().getShooter() instanceof LivingEntity) {
            LivingEntity var2 = (LivingEntity) var1.getEntity().getShooter();
            CitizensNPC var3 = CitizensNPC.npcMap.get(var2.getUniqueId());
            if (var3 != null && var3.getBukkitEntity() == var2) {
                var3.getNPC().getNavigator().cancelNavigation();
                Scheduler.runLater(
                        () -> {
                            if (var3.getNPC() != null && var3.getBukkitEntity() != null) {
                                var3.getNPC()
                                        .teleport(
                                                var1.getEntity().getLocation().add(0.0, 1.0, 0.0),
                                                TeleportCause.ENDER_PEARL);
                                var3.getBukkitEntity().damage(0.2);
                            }
                        },
                        1L);
            }
        }
    }

    @EventHandler
    public void onPotionSplash(PotionSplashEvent var1) {
        ProjectileSource var2 = var1.getEntity().getShooter();
        if (var2 instanceof Player) {
            Player var3 = (Player) var2;
            if (var3.hasMetadata("NPC")) {
                NPC var4 = NPCUtil.getNPCRegistry().getByUniqueId(var3.getUniqueId());
                if (var4 != null && var4.hasTrait(CombatVersion.current().getTraitClass())) {
                    ThrownPotion var5 = var1.getPotion();
                    AITrait var6 =
                            (AITrait) var4.getOrAddTrait(CombatVersion.current().getTraitClass());
                    if (var5.getEffects().stream()
                            .map(PotionEffect::getType)
                            .anyMatch(PotionEffectType.HEAL::equals)) {
                        if (StrikePractice.random.nextDouble() * 100.0
                                >= var6.getBotSettings().getHitMissChance()) {
                            var1.setIntensity(var3, 1.0);
                        } else {
                            var1.setIntensity(var3, 0.0);
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onSpawn(NPCSpawnEvent var1) {
        if (var1.getNPC() != null && var1.getNPC().getEntity() instanceof Damageable) {
            Damageable var2 = (Damageable) var1.getNPC().getEntity();
            if (var2 != null && var2.getHealth() <= 0.0) {
                var1.setCancelled(true);
            }
        }
    }
}
