package ga.strikepractice.utils;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class SoundUtil {
    public static void playBreakSound(Player var0, Location var1, Material var2) {
        String var3 = null;
        String var4 = var2.toString();
        if (var4.contains("STONE")) {
            var3 = "DIG_STONE";
        } else if (var4.contains("WOOL")) {
            var3 = "DIG_WOOL";
        } else if (var4.contains("GRASS") || var4.contains("DIRT")) {
            var3 = "DIG_GRASS";
        } else if (var4.contains("GRAVEL")) {
            var3 = "DIG_GRAVEL";
        } else if (var4.contains("SAND")) {
            var3 = "DIG_SAND";
        } else if (var4.contains("SNOW")) {
            var3 = "DIG_SNOW";
        } else if (var4.contains("WOOD") || var4.contains("LOG")) {
            var3 = "DIG_WOOD";
        }
        if (var3 != null) {
            SoundManager.playSoundForPlayer(var0, var1, var3, 1.0F, 1.0F);
        }
    }

    public static void playStepSound(Player var0, Location var1, Material var2) {
        String var3 = null;
        String var4 = var2.toString();
        if (var4.contains("STONE")) {
            var3 = "STEP_STONE";
        } else if (var4.contains("WOOL")) {
            var3 = "STEP_WOOL";
        } else if (var4.contains("GRASS") || var4.contains("DIRT")) {
            var3 = "STEP_GRASS";
        } else if (var4.contains("GRAVEL")) {
            var3 = "STEP_GRAVEL";
        } else if (var4.contains("SAND")) {
            var3 = "STEP_SAND";
        } else if (var4.contains("SNOW")) {
            var3 = "STEP_SNOW";
        } else if (var4.contains("WOOD") || var4.contains("LOG")) {
            var3 = "STEP_WOOD";
        }
        if (var3 != null) {
            SoundManager.playSoundForPlayer(var0, var1, var3, 1.0F, 1.0F);
        }
    }
}
