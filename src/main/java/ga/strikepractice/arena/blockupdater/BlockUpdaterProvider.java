package ga.strikepractice.arena.blockupdater;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;

public final class BlockUpdaterProvider {

    private static final BlockUpdater bukkitUpdater = new BukkitBlockUpdater();

    private static BlockUpdater activeUpdater;

    public static BlockUpdater getUpdater(boolean var0) {
        if (var0) {
            return bukkitUpdater;
        }
        if (activeUpdater == null) {
            if (isExperimentalAvailable()) {
                activeUpdater = new NMS18R3BlockUpdater();
                if (DefaultArena.maxBlockChangesPerTick < 5) {
                    Bukkit.getLogger()
                            .info(
                                    String.format(
                                            "The experimental block updater has about x4 better performance. It's recommended you increase the current reset value (max-block-changes-per-tick-per-arena in the config.yml) from %d to between %d and 50. You may decrease it if it causes lag.",
                                            DefaultArena.maxBlockChangesPerTick,
                                            DefaultArena.maxBlockChangesPerTick * 5));
                }
            } else {
                Bukkit.getLogger()
                        .info(
                                "Not using NMS block resetting even though it's available.experimental-block-updater is set to false");
            }
            if (activeUpdater == null) {
                activeUpdater = bukkitUpdater;
            }
            Bukkit.getLogger()
                    .info("Using " + activeUpdater.getClass().getName() + " block updater");
            Bukkit.getLogger()
                    .warning(
                            "If you experience problems with arena rollback, toggle 'experimental-block-updater: <false/true>' in the config.yml");
        }
        return activeUpdater;
    }

    public static boolean isExperimentalAvailable() {
        StrikePractice var0 = StrikePractice.getInstance();
        return VersionUtil.NMS.contains("1_8_R3")
                && var0.getConfiguration().getBoolean("experimental-block-updater");
    }
}
