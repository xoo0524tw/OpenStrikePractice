package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import io.papermc.lib.PaperLib;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;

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

public final class Teleporter {
    public static final Teleporter INSTANCE = new Teleporter();

    private Teleporter() {}

    public static final boolean teleport(Player p, Location to, boolean direct) {
        if (direct) {
            teleportDirect((Entity) p, to);
            return true;
        }
        Location location = to.clone();
        Location targetLocation = location;
        p.setMetadata("StrikePracticeTeleportingTo",
                (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), targetLocation)));
        if (!Bukkit.isPrimaryThread()) {
            Scheduler.runSync(() -> Teleporter.executeTeleport(p, targetLocation));
            return true;
        }

        boolean teleported = INSTANCE.execute(p, targetLocation);
        if (!teleported) {
            Boolean allowUnsafeTeleport = StrikePractice.getInstance().getConfiguration()
                    .getBoolean("allow-unsafe-teleport");
            Boolean asyncTeleport = StrikePractice.getInstance().getConfiguration().getBoolean("async-teleport");
            SPDebugger.debug("Teleport seems failed for " + p.getName()
                    + ". allow-unsafe-teleport: " + allowUnsafeTeleport + ", async-teleport: " + asyncTeleport);
            if (!allowUnsafeTeleport && !asyncTeleport) {
                Bukkit.getLogger().warning("StrikePractice >> Teleport failed for " + p.getName()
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
            PaperLib.teleportAsync((Entity) player, location).thenApply(it -> {
                SPDebugger.Companion companion = SPDebugger.Companion;
                if (companion.getDEBUG()) {
                    Bukkit.getLogger().info("[SP DEBUG] Teleported " + player.getName()
                            + " to " + CommonUtilKt.toReadableLocation(location) + " async, success: " + it);
                }
                for (Entity entity : location.getChunk().getEntities()) {
                    if (entity instanceof Item && entity.hasMetadata("StrikePracticeItemDrop")) {
                        entity.remove();
                    }
                }
                return kotlin.Unit.INSTANCE;
            });
            return true;
        }
        SPDebugger.Companion companion = SPDebugger.Companion;
        boolean loopFlag = false;
        SPDebugger.debug("Teleporting " + player.getName() + " to " + CommonUtilKt.toReadableLocation(location)
                + " sync");
        Entity[] entities = location.getChunk().getEntities();
        Object[] arguments = entities;
        loopFlag = false;
        Object[] rawArguments = arguments;
        ArrayList locations = new ArrayList();
        int index = 0;
        for (int i = rawArguments.length; index < i; index++) {
            Object rawEntity = rawArguments[index];
            Entity entity = (Entity) rawEntity;
            if (entity instanceof Item && entity.hasMetadata("StrikePracticeItemDrop")) {
                locations.add(rawEntity);
            }
        }
        List entries = locations;
        loopFlag = false;
        for (Object rawEntity : entries) {
            Entity entity = (Entity) rawEntity;
            entity.remove();
        }
        player.setFallDistance(0.0F);
        if (player.teleport(location)) {
            companion = SPDebugger.Companion;
            loopFlag = false;
            SPDebugger.debug("Teleported " + player.getName()
                    + " to " + CommonUtilKt.toReadableLocation(location) + " sync, even success: true");
            Location targetLocation = player.getLocation();
            Location otherLocation = location;
            if (targetLocation.getWorld() == otherLocation.getWorld()) {
                return this.dist(targetLocation.getX(), otherLocation.getX(),
                        targetLocation.getZ(), otherLocation.getZ()) <= 25.0;
            }
        }
        companion = SPDebugger.Companion;
        loopFlag = false;
        SPDebugger.debug("Teleported " + player.getName() + " to " + CommonUtilKt.toReadableLocation(location)
                + " sync, even success: false");
        return false;
    }

    private final double dist(double x1, double z1, double x2, double z2) {
        return NumberConversions.square(x1 - z1) + NumberConversions.square(x2 - z2);
    }

    public static final Location getLastTeleportingTo(Player p) {
        List metadata = p.getMetadata("StrikePracticeTeleportingTo");
        Location location;
        if (metadata.isEmpty()) {
            location = null;
        } else {
            location = (Location) ((MetadataValue) metadata.get(0)).value();
            Intrinsics.checkNotNull(location, "null cannot be cast to non-null type org.bukkit.Location");
            location = location;
        }
        return location;
    }

    public static final boolean teleport(Player p, Location to) {
        return teleport(p, to, false);
    }

    private static final void executeTeleport(Player $p, Location $finalTo) {
        INSTANCE.execute($p, $finalTo);
    }

    private static final void teleportEntityOnMainThread(Entity entity, Location location) {
        Intrinsics.checkNotNull(entity);
        entity.setFallDistance(0.0F);
        entity.setMetadata("StrikePracticeTeleportingTo",
                (MetadataValue) (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), location)));
        boolean success = entity.teleport(location);
        boolean result = success;
        SPDebugger.debug("Teleported " + entity.getName()
                + " to " + (location != null ? CommonUtilKt.toReadableLocation(location) : null)
                + " sync, success: " + result);
    }

    private static final Unit invokeCallback(Function1 $tmp0, Object argument) {
        return (Unit) $tmp0.invoke(argument);
    }
}
