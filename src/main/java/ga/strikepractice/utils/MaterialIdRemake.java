package ga.strikepractice.utils;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;

public class MaterialIdRemake {
    private static final Map<Material, Integer> materialToId = new HashMap<>();
    private static final Map<Integer, Material> idToMaterial = new HashMap<>();

    public static int getFakeId(Material var0) {
        return materialToId.getOrDefault(var0, 0);
    }

    public static Material fromFakeId(int var0) {
        return idToMaterial.getOrDefault(var0, Material.AIR);
    }

    static {
        int var0 = 0;
        for (Material var4 : Material.values()) {
            materialToId.put(var4, ++var0);
            idToMaterial.put(var0, var4);
        }
    }
}
