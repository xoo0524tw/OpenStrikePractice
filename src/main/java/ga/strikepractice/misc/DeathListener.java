package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Collection;
import java.util.HashSet;

public class DeathListener implements Listener {
    public static final String SKIP_RESPAWN_META = "StrikePracticeDoNotRespawn";
    private final StrikePractice plugin;
    private final boolean disableDeathMessage;
    private final boolean deathLightning;
    private final Collection<String> disabledWorlds = new HashSet<>();
    private boolean disableKeepInventory;

    public DeathListener(StrikePractice plugin) {
        this.plugin = plugin;
        this.disableDeathMessage = plugin.getConfiguration().getBoolean("death.disable-message");
        this.deathLightning = plugin.getConfiguration().getBoolean("death.lightning");
        this.disableKeepInventory = plugin.getConfiguration().getBoolean("death.disable-keep-inventory");
        plugin.getConfiguration().getStringList("disabled-worlds")
                .forEach(name -> this.disabledWorlds.add(name.toLowerCase()));
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDeath(PlayerDeathEvent event) {
        Player entity = event.getEntity();
        if (this.disabledWorlds.contains(entity.getWorld().getName().toLowerCase())) {
            return;
        }

        if (Bukkit.getPlayer(entity.getUniqueId()) != null && !entity.hasMetadata("StrikePracticeDoNotRespawn")
                && this.plugin.getConfiguration().getBoolean("death.respawn")) {
            Scheduler.runLater(() -> {
                if (entity.isDead()) {
                    entity.spigot().respawn();
                }
                this.plugin.practiceUtils.lobby(entity);
            },
            1L);
        }
        if (this.disableDeathMessage) {
            event.setDeathMessage(null);
        }
        if (this.deathLightning) {
            for (Player player : entity.getWorld().getPlayers()) {
                if (player.getWorld() == entity.getWorld()
                        && player.getLocation().distanceSquared(entity.getLocation()) < 40000.0) {
                    this.plugin.getNMSProvider().getAccess().strikeLightning(player, entity.getLocation());
                }
            }
        }
        if (!this.disableKeepInventory) {
            return;
        }

        try {
            event.setKeepInventory(false);
        } catch (Exception failure) {
            this.disableKeepInventory = false;
            if (SPDebugger.getDEBUG()) {
                failure.printStackTrace();
            }
        }
    }
}
