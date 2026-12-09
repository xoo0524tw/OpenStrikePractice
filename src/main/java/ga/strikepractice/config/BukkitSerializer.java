package ga.strikepractice.config;

import dev.dejvokep.boostedyaml.serialization.YamlSerializer;
import dev.dejvokep.boostedyaml.utils.supplier.MapSupplier;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.ConfigurationSerialization;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

public final class BukkitSerializer implements YamlSerializer {

    private static final BukkitSerializer instance = new BukkitSerializer();

    private static final Set<Class<?>> supportedParentClasses =
            Collections.unmodifiableSet(
                    new HashSet<>(Collections.singletonList(ConfigurationSerializable.class)));

    private BukkitSerializer() {}

    public static BukkitSerializer getInstance() {
        return instance;
    }

    public Object deserialize(Map<Object, Object> var1) {
        Object var2 = var1.get("==");
        if (var2 == null) {
            return null;
        }
        String var3 = String.valueOf(var2);
        if (ConfigurationSerialization.getClassByAlias(var3) == null) {
            return null;
        }
        LinkedHashMap var4 = new LinkedHashMap(var1.size());
        for (Entry var6 : var1.entrySet()) {
            var4.put(String.valueOf(var6.getKey()), var6.getValue());
        }
        try {
            return ConfigurationSerialization.deserializeObject(var4);
        } catch (Throwable var7) {
            return null;
        }
    }

    public <T> Map<Object, Object> serialize(T var1, MapSupplier var2) {
        if (!(var1 instanceof ConfigurationSerializable)) {
            return null;
        }
        ConfigurationSerializable var3 = (ConfigurationSerializable) var1;
        Map var4 = var2.supply(4);
        Map var5 = var3.serialize();
        if (var5 != null) {
            var4.putAll(var5);
        }
        var4.putIfAbsent("==", ConfigurationSerialization.getAlias(var3.getClass()));
        return var4;
    }

    public Set<Class<?>> getSupportedClasses() {
        return Collections.emptySet();
    }

    public Set<Class<?>> getSupportedParentClasses() {
        return supportedParentClasses;
    }
}
