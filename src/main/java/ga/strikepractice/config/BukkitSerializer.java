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
            Collections.unmodifiableSet(new HashSet<>(Collections.singletonList(ConfigurationSerializable.class)));

    private BukkitSerializer() {}

    public static BukkitSerializer getInstance() {
        return instance;
    }

    public Object deserialize(Map<Object, Object> map) {
        Object serializedType = map.get("==");
        if (serializedType == null) {
            return null;
        }
        String typeName = String.valueOf(serializedType);
        if (ConfigurationSerialization.getClassByAlias(typeName) == null) {
            return null;
        }
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>(map.size());
        for (Entry<Object, Object> entry : map.entrySet()) {
            linkedHashMap.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        try {
            return ConfigurationSerialization.deserializeObject(linkedHashMap);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public <T> Map<Object, Object> serialize(T input, MapSupplier mapSupplier) {
        if (!(input instanceof ConfigurationSerializable)) {
            return null;
        }
        ConfigurationSerializable configurationSerializable = (ConfigurationSerializable) input;
        Map<Object, Object> mapping = mapSupplier.supply(4);
        Map<String, Object> serializedValues = configurationSerializable.serialize();
        if (serializedValues != null) {
            mapping.putAll(serializedValues);
        }
        mapping.putIfAbsent("==", ConfigurationSerialization.getAlias(configurationSerializable.getClass()));
        return mapping;
    }

    public Set<Class<?>> getSupportedClasses() {
        return Collections.emptySet();
    }

    public Set<Class<?>> getSupportedParentClasses() {
        return supportedParentClasses;
    }
}
