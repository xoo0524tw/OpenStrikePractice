package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import io.papermc.lib.PaperLib;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.NumberConversions;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class Teleporter {
    public static final Teleporter INSTANCE = new Teleporter();

    private Teleporter() {}

    public static final boolean teleport(Player player, Location to, boolean direct) {
        checkNotNullParameter(player, "p");
        checkNotNullParameter(to, "to");
        if (direct) {
            teleportDirect((Entity) player, to);
            return true;
        }
        Location location = to.clone();
        Location targetLocation = location;
        player.setMetadata("StrikePracticeTeleportingTo",
                (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), targetLocation)));
        if (!Bukkit.isPrimaryThread()) {
            Scheduler.runSync(() -> Teleporter.executeTeleport(player, targetLocation));
            return true;
        }

        boolean teleported = INSTANCE.execute(player, targetLocation);
        if (!teleported) {
            Boolean allowUnsafeTeleport = StrikePractice.getInstance().getConfiguration()
                    .getBoolean("allow-unsafe-teleport");
            Boolean asyncTeleport = StrikePractice.getInstance().getConfiguration().getBoolean("async-teleport");
            SPDebugger.debug("Teleport seems failed for " + player.getName()
                    + ". allow-unsafe-teleport: " + allowUnsafeTeleport + ", async-teleport: " + asyncTeleport);
            if (!allowUnsafeTeleport && !asyncTeleport) {
                Bukkit.getLogger().warning("StrikePractice >> Teleport failed for " + player.getName()
                        + ". If you're using a custom spigot with async teleportation, set 'allow-unsafe-teleport: false' in the StrikePractice config.yml. Otherwise, something is preventing the player from teleporting.");
                return false;
            }
        }
        return true;
    }

    public static final void teleportDirect(Entity entity, Location location) {
        Scheduler.ensureMainThread(() -> Teleporter.teleportEntityOnMainThread(entity, location));
    }

    private final boolean execute(final Player player, final Location location) {
        Boolean asyncTeleport = StrikePractice.getInstance().getConfiguration().getBoolean("async-teleport");
        if (asyncTeleport) {
            SPDebugger.debug("Teleporting " + player.getName()
                    + " to " + CommonUtilKt.toReadableLocation(location) + " async");
            PaperLib.teleportAsync((Entity) player, location).thenApply(teleported -> {
                SPDebugger.Companion companion = SPDebugger.Companion;
                if (companion.getDEBUG()) {
                    Bukkit.getLogger().info("[SP DEBUG] Teleported " + player.getName()
                            + " to " + CommonUtilKt.toReadableLocation(location) + " async, success: " + teleported);
                }
                removeDroppedItems(location);
                return kotlin.Unit.INSTANCE;
            });
            return true;
        }
        SPDebugger.debug("Teleporting " + player.getName() + " to " + CommonUtilKt.toReadableLocation(location)
                + " sync");
        removeDroppedItems(location);
        player.setFallDistance(0.0F);
        if (player.teleport(location)) {
            SPDebugger.debug("Teleported " + player.getName()
                    + " to " + CommonUtilKt.toReadableLocation(location) + " sync, even success: true");
            Location targetLocation = player.getLocation();
            if (targetLocation.getWorld() == location.getWorld()) {
                return this.dist(targetLocation.getX(), location.getX(),
                        targetLocation.getZ(), location.getZ()) <= 25.0;
            }
        }
        SPDebugger.debug("Teleported " + player.getName() + " to " + CommonUtilKt.toReadableLocation(location)
                + " sync, even success: false");
        return false;
    }

    private static void removeDroppedItems(Location location) {
        // Finish selecting items before removal can change the remaining entities.
        List<Entity> droppedItems = new ArrayList<>();
        for (Entity entity : location.getChunk().getEntities()) {
            if (entity instanceof Item && entity.hasMetadata("StrikePracticeItemDrop")) {
                droppedItems.add(entity);
            }
        }
        for (Entity item : droppedItems) {
            item.remove();
        }
    }

    private final double dist(double x1, double z1, double x2, double z2) {
        return NumberConversions.square(x1 - z1) + NumberConversions.square(x2 - z2);
    }

    public static final Location getLastTeleportingTo(Player player) {
        checkNotNullParameter(player, "p");
        List<MetadataValue> metadata = player.getMetadata("StrikePracticeTeleportingTo");
        Location location;
        if (metadata.isEmpty()) {
            location = null;
        } else {
            location = (Location) (metadata.get(0)).value();
            Objects.requireNonNull(location, "null cannot be cast to non-null type org.bukkit.Location");
        }
        return location;
    }

    public static final boolean teleport(Player player, Location to) {
        checkNotNullParameter(player, "p");
        checkNotNullParameter(to, "to");
        return teleport(player, to, false);
    }

    private static final void executeTeleport(Player player, Location destination) {
        checkNotNullParameter(player, "$p");
        checkNotNullParameter(destination, "$finalTo");
        INSTANCE.execute(player, destination);
    }

    private static final void teleportEntityOnMainThread(Entity entity, Location location) {
        Objects.requireNonNull(entity);
        entity.setFallDistance(0.0F);
        entity.setMetadata("StrikePracticeTeleportingTo",
                (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), location)));
        boolean success = entity.teleport(location);
        SPDebugger.debug("Teleported " + entity.getName()
                + " to " + (location != null ? CommonUtilKt.toReadableLocation(location) : null)
                + " sync, success: " + success);
    }

    private static final Unit invokeCallback(Function1 callback, Object argument) {
        checkNotNullParameter(callback, "$tmp0");
        return (Unit) callback.invoke(argument);
    }
}
