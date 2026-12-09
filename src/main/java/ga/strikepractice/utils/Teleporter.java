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

    public static final boolean teleport(Player p, Location to, boolean var2) {
        if (var2) {
            teleportDirect((Entity) p, to);
            return true;
        }
        Location var10000 = to.clone();
        Location var3 = var10000;
        p.setMetadata(
                "StrikePracticeTeleportingTo",
                (MetadataValue)
                        (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), var3)));
        if (Bukkit.isPrimaryThread()) {
            boolean var4 = INSTANCE.execute(p, var3);
            if (!var4) {
                Boolean var5 =
                        StrikePractice.getInstance()
                                .getConfiguration()
                                .getBoolean("allow-unsafe-teleport");
                Boolean var6 =
                        StrikePractice.getInstance()
                                .getConfiguration()
                                .getBoolean("async-teleport");
                SPDebugger.debug(
                        "Teleport seems failed for "
                                + p.getName()
                                + ". allow-unsafe-teleport: "
                                + var5
                                + ", async-teleport: "
                                + var6);
                if (!var5 && !var6) {
                    Bukkit.getLogger()
                            .warning(
                                    "StrikePractice >> Teleport failed for "
                                            + p.getName()
                                            + ". If you're using a custom spigot with async teleportation, set 'allow-unsafe-teleport: false' in the StrikePractice config.yml. Otherwise, something is preventing the player from teleporting.");
                    return false;
                }
            }
            return true;
        } else {
            Scheduler.runSync(() -> Teleporter.executeTeleport(p, var3));
            return true;
        }
    }

    public static final void teleportDirect(Entity var0, Location var1) {
        Scheduler.ensureMainThread(() -> Teleporter.teleportEntityOnMainThread(var0, var1));
    }

    private final boolean execute(final Player var1, final Location var2) {
        Boolean var10000 =
                StrikePractice.getInstance().getConfiguration().getBoolean("async-teleport");
        if (var10000) {
            SPDebugger.debug(
                    "Teleporting "
                            + var1.getName()
                            + " to "
                            + CommonUtilKt.toReadableLocation(var2)
                            + " async");
            PaperLib.teleportAsync((Entity) var1, var2)
                    .thenApply(
                            it -> {
                                SPDebugger.Companion var2x = SPDebugger.Companion;
                                if (var2x.getDEBUG()) {
                                    Bukkit.getLogger()
                                            .info(
                                                    "[SP DEBUG] Teleported "
                                                            + var1.getName()
                                                            + " to "
                                                            + CommonUtilKt.toReadableLocation(var2)
                                                            + " async, success: "
                                                            + it);
                                }
                                for (Entity var10 : var2.getChunk().getEntities()) {
                                    if (var10 instanceof Item
                                            && var10.hasMetadata("StrikePracticeItemDrop")) {
                                        var10.remove();
                                    }
                                }
                                return kotlin.Unit.INSTANCE;
                            });
            return true;
        } else {
            SPDebugger.Companion var3 = SPDebugger.Companion;
            boolean var4 = false;
            SPDebugger.debug(
                    "Teleporting "
                            + var1.getName()
                            + " to "
                            + CommonUtilKt.toReadableLocation(var2)
                            + " sync");
            Entity[] var46 = var2.getChunk().getEntities();
            Object[] var16 = var46;
            var4 = false;
            Object[] var28 = var16;
            ArrayList var6 = new ArrayList();
            int var8 = 0;
            for (int var9 = var28.length; var8 < var9; var8++) {
                Object var10 = var28[var8];
                Entity var11 = (Entity) var10;
                if (var11 instanceof Item && var11.hasMetadata("StrikePracticeItemDrop")) {
                    var6.add(var10);
                }
            }
            List var17 = var6;
            var4 = false;
            for (Object var33 : var17) {
                Entity var34 = (Entity) var33;
                var34.remove();
            }
            var1.setFallDistance(0.0F);
            if (var1.teleport(var2)) {
                var3 = SPDebugger.Companion;
                var4 = false;
                SPDebugger.debug(
                        "Teleported "
                                + var1.getName()
                                + " to "
                                + CommonUtilKt.toReadableLocation(var2)
                                + " sync, even success: true");
                Location var19 = var1.getLocation();
                Location var25 = var2;
                if (var19.getWorld() == var25.getWorld()) {
                    return this.dist(var19.getX(), var25.getX(), var19.getZ(), var25.getZ())
                            <= 25.0;
                }
            }
            var3 = SPDebugger.Companion;
            var4 = false;
            SPDebugger.debug(
                    "Teleported "
                            + var1.getName()
                            + " to "
                            + CommonUtilKt.toReadableLocation(var2)
                            + " sync, even success: false");
            return false;
        }
    }

    private final double dist(double var1, double var3, double var5, double var7) {
        return NumberConversions.square(var1 - var3) + NumberConversions.square(var5 - var7);
    }

    public static final Location getLastTeleportingTo(Player p) {
        List var1 = p.getMetadata("StrikePracticeTeleportingTo");
        Location var10000;
        if (var1.isEmpty()) {
            var10000 = null;
        } else {
            var10000 = (Location) ((MetadataValue) var1.get(0)).value();
            Intrinsics.checkNotNull(
                    var10000, "null cannot be cast to non-null type org.bukkit.Location");
            var10000 = var10000;
        }
        return var10000;
    }

    public static final boolean teleport(Player p, Location to) {
        return teleport(p, to, false);
    }

    private static final void executeTeleport(Player $p, Location $finalTo) {
        INSTANCE.execute($p, $finalTo);
    }

    private static final void teleportEntityOnMainThread(Entity var0, Location var1) {
        Intrinsics.checkNotNull(var0);
        var0.setFallDistance(0.0F);
        var0.setMetadata(
                "StrikePracticeTeleportingTo",
                (MetadataValue)
                        (new FixedMetadataValue((Plugin) StrikePractice.getInstance(), var1)));
        boolean var2 = var0.teleport(var1);
        boolean var3 = var2;
        SPDebugger.debug(
                "Teleported "
                        + var0.getName()
                        + " to "
                        + (var1 != null ? CommonUtilKt.toReadableLocation(var1) : null)
                        + " sync, success: "
                        + var3);
    }

    private static final Unit invokeCallback(Function1 $tmp0, Object var1) {
        return (Unit) $tmp0.invoke(var1);
    }
}
