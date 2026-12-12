package ga.strikepractice.utils;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;

public class MaterialIdRemake {
    private static final Map<Material, Integer> materialToId = new HashMap<>();
    private static final Map<Integer, Material> idToMaterial = new HashMap<>();

    public static int getFakeId(Material material) {
        return materialToId.getOrDefault(material, 0);
    }

    public static Material fromFakeId(int fakeId) {
        return idToMaterial.getOrDefault(fakeId, Material.AIR);
    }

    static {
        int count = 0;
        for (Material material : Material.values()) {
            materialToId.put(material, ++count);
            idToMaterial.put(count, material);
        }
    }
}
