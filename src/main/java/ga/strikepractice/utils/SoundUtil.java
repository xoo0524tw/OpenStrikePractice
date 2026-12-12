package ga.strikepractice.utils;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class SoundUtil {
    public static void playBreakSound(Player player, Location location, Material material) {
        String sound = null;
        String materialName = material.toString();
        if (materialName.contains("STONE")) {
            sound = "DIG_STONE";
        } else if (materialName.contains("WOOL")) {
            sound = "DIG_WOOL";
        } else if (materialName.contains("GRASS") || materialName.contains("DIRT")) {
            sound = "DIG_GRASS";
        } else if (materialName.contains("GRAVEL")) {
            sound = "DIG_GRAVEL";
        } else if (materialName.contains("SAND")) {
            sound = "DIG_SAND";
        } else if (materialName.contains("SNOW")) {
            sound = "DIG_SNOW";
        } else if (materialName.contains("WOOD") || materialName.contains("LOG")) {
            sound = "DIG_WOOD";
        }
        if (sound != null) {
            SoundManager.playSoundForPlayer(player, location, sound, 1.0F, 1.0F);
        }
    }

    public static void playStepSound(Player player, Location location, Material material) {
        String sound = null;
        String materialName = material.toString();
        if (materialName.contains("STONE")) {
            sound = "STEP_STONE";
        } else if (materialName.contains("WOOL")) {
            sound = "STEP_WOOL";
        } else if (materialName.contains("GRASS") || materialName.contains("DIRT")) {
            sound = "STEP_GRASS";
        } else if (materialName.contains("GRAVEL")) {
            sound = "STEP_GRAVEL";
        } else if (materialName.contains("SAND")) {
            sound = "STEP_SAND";
        } else if (materialName.contains("SNOW")) {
            sound = "STEP_SNOW";
        } else if (materialName.contains("WOOD") || materialName.contains("LOG")) {
            sound = "STEP_WOOD";
        }
        if (sound != null) {
            SoundManager.playSoundForPlayer(player, location, sound, 1.0F, 1.0F);
        }
    }
}
