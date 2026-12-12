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

    public static void playSound(Player player, String sound) {
        if (sound == null) {
            return;
        }

        StrikePractice plugin = StrikePractice.getInstance();
        YamlConfiguration config = plugin.getFileManager().getMiscConfig();
        ConfigurationSection sounds = config.getConfigurationSection("sounds." + sound);
        if (sounds != null) {
            String soundName = sounds.getString("sound");
            if ("false".equalsIgnoreCase(soundName)) {
                SPDebugger.debug("Sound '" + sound + "' is set to 'false', skipping sound playback for player '"
                        + player.getName() + "'.");
                return;
            }
            float volume = (float) sounds.getDouble("volume", 1.0);
            float pitch = (float) sounds.getDouble("pitch", 1.0);
            playSoundForPlayer(player, player.getLocation(), soundName, volume, pitch);
        } else {
            Bukkit.getLogger().warning("StrikePractice >> Sound configuration for '"
                    + sound + "' not found in misc.yml.");
        }
    }

    public static void playSoundAt(Location location, String sound) {
        if (sound == null) {
            return;
        }

        StrikePractice plugin = StrikePractice.getInstance();
        YamlConfiguration config = plugin.getFileManager().getMiscConfig();
        ConfigurationSection sounds = config.getConfigurationSection("sounds." + sound);
        if (sounds != null) {
            String soundName = sounds.getString("sound");
            float volume = (float) sounds.getDouble("volume", 1.0);
            float pitch = (float) sounds.getDouble("pitch", 1.0);
            playSoundAt(location, soundName, volume, pitch);
        } else {
            Bukkit.getLogger().warning("StrikePractice >> Sound configuration for '"
                    + sound + "' not found in misc.yml.");
        }
    }

    public static void playSoundAt(Location location, String sound, float volume, float pitch) {
        if (sound != null && !sound.equalsIgnoreCase("false")) {
            Record record = getCachedSound(sound);
            if (record != null) {
                try {
                    record.withVolume(volume).withPitch(pitch).soundPlayer().atLocation(location).play();
                    SPDebugger.debug("Played sound '" + sound + "' at location " + location.toString()
                            + " with volume " + volume + " and pitch " + pitch + ".");
                } catch (Exception failure) {
                    String message = "StrikePractice >> Error playing sound '"
                            + sound + "' at location: " + failure.getMessage();
                    Bukkit.getLogger().warning(message);
                    SPDebugger.debug(message);
                }
            } else {
                String warning = "StrikePractice >> Sound '" + sound
                        + "' could not be played because it was not found.";
                Bukkit.getLogger().warning(warning);
                SPDebugger.debug(warning);
            }
        } else {
            SPDebugger.debug("Sound is null or set to 'false', skipping sound playback.");
        }
    }

    public static void playSoundForPlayer(
            Player player, Location location, String sound, float volume, float pitch) {
        if (sound != null && !sound.equalsIgnoreCase("false")) {
            Record record = getCachedSound(sound);
            if (record != null) {
                try {
                    record.withVolume(volume).withPitch(pitch).soundPlayer().forPlayers(new Player[] {player})
                            .play();
                    SPDebugger.debug("Played sound '" + sound + "' for player '" + player.getName()
                            + "' at location " + location.toString()
                            + " with volume " + volume + " and pitch " + pitch + ".");
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("StrikePractice >> Error playing sound '"
                            + sound + "' for player '" + player.getName() + "': " + failure.getMessage());
                    if (SPDebugger.getDEBUG()) {
                        failure.printStackTrace();
                    }
                }
            } else {
                Bukkit.getLogger().warning("StrikePractice >> Sound '" + sound
                        + "' could not be played for player '" + player.getName() + "' because it was not found.");
            }
        } else {
            SPDebugger.debug("Sound is null or set to 'false', skipping sound playback for player '"
                    + player.getName() + "'.");
        }
    }

    private static Record getCachedSound(String name) {
        Record record = soundCache.get(name);
        if (record != null) {
            SPDebugger.trace("Retrieved cached sound '" + name + "'.");
            return record.clone();
        }
        try {
            Record parsedSound = XSound.parse(name);
            if (parsedSound != null) {
                soundCache.put(name, parsedSound);
                SPDebugger.trace("Parsed and cached sound '" + name + "'.");
                return parsedSound.clone();
            }
            Bukkit.getLogger().warning("StrikePractice >> Couldn't parse sound '"
                    + name + "'. Make sure the sound name is correct.");
            return null;
        } catch (IllegalArgumentException illegalArgumentException) {
            Bukkit.getLogger().warning("StrikePractice >> Invalid sound '"
                    + name + "': " + illegalArgumentException.getMessage());
            if (SPDebugger.getDEBUG()) {
                illegalArgumentException.printStackTrace();
            }
            return null;
        } catch (Exception failure) {
            Bukkit.getLogger().warning("StrikePractice >> Unexpected error parsing sound '"
                    + name + "': " + failure.getMessage());
            if (SPDebugger.getDEBUG()) {
                failure.printStackTrace();
            }
            return null;
        }
    }
}
