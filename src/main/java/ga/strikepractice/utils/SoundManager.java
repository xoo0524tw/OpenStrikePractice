package ga.strikepractice.utils;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.XSound.Record;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SoundManager {
    private static final Map<String, Record> soundCache = new ConcurrentHashMap<>();

    private SoundManager() {}

    public static void playSound(Player var0, String var1) {
        if (var1 != null) {
            StrikePractice var2 = StrikePractice.getInstance();
            YamlConfiguration var3 = var2.getFileManager().getMiscConfig();
            ConfigurationSection var4 = var3.getConfigurationSection("sounds." + var1);
            if (var4 != null) {
                String var5 = var4.getString("sound");
                if ("false".equalsIgnoreCase(var5)) {
                    SPDebugger.debug(
                            "Sound '"
                                    + var1
                                    + "' is set to 'false', skipping sound playback for player '"
                                    + var0.getName()
                                    + "'.");
                    return;
                }
                float var6 = (float) var4.getDouble("volume", 1.0);
                float var7 = (float) var4.getDouble("pitch", 1.0);
                playSoundForPlayer(var0, var0.getLocation(), var5, var6, var7);
            } else {
                Bukkit.getLogger()
                        .warning(
                                "StrikePractice >> Sound configuration for '"
                                        + var1
                                        + "' not found in misc.yml.");
            }
        }
    }

    public static void playSoundAt(Location var0, String var1) {
        if (var1 != null) {
            StrikePractice var2 = StrikePractice.getInstance();
            YamlConfiguration var3 = var2.getFileManager().getMiscConfig();
            ConfigurationSection var4 = var3.getConfigurationSection("sounds." + var1);
            if (var4 != null) {
                String var5 = var4.getString("sound");
                float var6 = (float) var4.getDouble("volume", 1.0);
                float var7 = (float) var4.getDouble("pitch", 1.0);
                playSoundAt(var0, var5, var6, var7);
            } else {
                Bukkit.getLogger()
                        .warning(
                                "StrikePractice >> Sound configuration for '"
                                        + var1
                                        + "' not found in misc.yml.");
            }
        }
    }

    public static void playSoundAt(Location var0, String var1, float var2, float var3) {
        if (var1 != null && !var1.equalsIgnoreCase("false")) {
            Record var4 = getCachedSound(var1);
            if (var4 != null) {
                try {
                    var4.withVolume(var2).withPitch(var3).soundPlayer().atLocation(var0).play();
                    SPDebugger.debug(
                            "Played sound '"
                                    + var1
                                    + "' at location "
                                    + var0.toString()
                                    + " with volume "
                                    + var2
                                    + " and pitch "
                                    + var3
                                    + ".");
                } catch (Exception var7) {
                    String var6 =
                            "StrikePractice >> Error playing sound '"
                                    + var1
                                    + "' at location: "
                                    + var7.getMessage();
                    Bukkit.getLogger().warning(var6);
                    SPDebugger.debug(var6);
                }
            } else {
                String var5 =
                        "StrikePractice >> Sound '"
                                + var1
                                + "' could not be played because it was not found.";
                Bukkit.getLogger().warning(var5);
                SPDebugger.debug(var5);
            }
        } else {
            SPDebugger.debug("Sound is null or set to 'false', skipping sound playback.");
        }
    }

    public static void playSoundForPlayer(
            Player var0, Location var1, String var2, float var3, float var4) {
        if (var2 != null && !var2.equalsIgnoreCase("false")) {
            Record var5 = getCachedSound(var2);
            if (var5 != null) {
                try {
                    var5.withVolume(var3)
                            .withPitch(var4)
                            .soundPlayer()
                            .forPlayers(new Player[] {var0})
                            .play();
                    SPDebugger.debug(
                            "Played sound '"
                                    + var2
                                    + "' for player '"
                                    + var0.getName()
                                    + "' at location "
                                    + var1.toString()
                                    + " with volume "
                                    + var3
                                    + " and pitch "
                                    + var4
                                    + ".");
                } catch (Exception var7) {
                    Bukkit.getLogger()
                            .warning(
                                    "StrikePractice >> Error playing sound '"
                                            + var2
                                            + "' for player '"
                                            + var0.getName()
                                            + "': "
                                            + var7.getMessage());
                    if (SPDebugger.getDEBUG()) {
                        var7.printStackTrace();
                    }
                }
            } else {
                Bukkit.getLogger()
                        .warning(
                                "StrikePractice >> Sound '"
                                        + var2
                                        + "' could not be played for player '"
                                        + var0.getName()
                                        + "' because it was not found.");
            }
        } else {
            SPDebugger.debug(
                    "Sound is null or set to 'false', skipping sound playback for player '"
                            + var0.getName()
                            + "'.");
        }
    }

    private static Record getCachedSound(String var0) {
        Record var1 = soundCache.get(var0);
        if (var1 != null) {
            SPDebugger.trace("Retrieved cached sound '" + var0 + "'.");
            return var1.clone();
        }
        try {
            Record var2 = XSound.parse(var0);
            if (var2 != null) {
                soundCache.put(var0, var2);
                SPDebugger.trace("Parsed and cached sound '" + var0 + "'.");
                return var2.clone();
            } else {
                Bukkit.getLogger()
                        .warning(
                                "StrikePractice >> Couldn't parse sound '"
                                        + var0
                                        + "'. Make sure the sound name is correct.");
                return null;
            }
        } catch (IllegalArgumentException var3) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Invalid sound '" + var0 + "': " + var3.getMessage());
            if (SPDebugger.getDEBUG()) {
                var3.printStackTrace();
            }
            return null;
        } catch (Exception var4) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Unexpected error parsing sound '"
                                    + var0
                                    + "': "
                                    + var4.getMessage());
            if (SPDebugger.getDEBUG()) {
                var4.printStackTrace();
            }
            return null;
        }
    }
}
