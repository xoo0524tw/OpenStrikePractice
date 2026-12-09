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

    public DeathListener(StrikePractice var1) {
        this.plugin = var1;
        this.disableDeathMessage = var1.getConfiguration().getBoolean("death.disable-message");
        this.deathLightning = var1.getConfiguration().getBoolean("death.lightning");
        this.disableKeepInventory =
                var1.getConfiguration().getBoolean("death.disable-keep-inventory");
        var1.getConfiguration()
                .getStringList("disabled-worlds")
                .forEach(var1x -> this.disabledWorlds.add(var1x.toLowerCase()));
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDeath(PlayerDeathEvent var1) {
        Player var2 = var1.getEntity();
        if (!this.disabledWorlds.contains(var2.getWorld().getName().toLowerCase())) {
            if (Bukkit.getPlayer(var2.getUniqueId()) != null
                    && !var2.hasMetadata("StrikePracticeDoNotRespawn")
                    && this.plugin.getConfiguration().getBoolean("death.respawn")) {
                Scheduler.runLater(
                        () -> {
                            if (var2.isDead()) {
                                var2.spigot().respawn();
                            }
                            this.plugin.practiceUtils.lobby(var2);
                        },
                        1L);
            }
            if (this.disableDeathMessage) {
                var1.setDeathMessage(null);
            }
            if (this.deathLightning) {
                for (Player var4 : var2.getWorld().getPlayers()) {
                    if (var4.getWorld() == var2.getWorld()
                            && var4.getLocation().distanceSquared(var2.getLocation()) < 40000.0) {
                        this.plugin
                                .getNMSProvider()
                                .getAccess()
                                .strikeLightning(var4, var2.getLocation());
                    }
                }
            }
            if (this.disableKeepInventory) {
                try {
                    var1.setKeepInventory(false);
                } catch (Exception var5) {
                    this.disableKeepInventory = false;
                    if (SPDebugger.getDEBUG()) {
                        var5.printStackTrace();
                    }
                }
            }
        }
    }
}
