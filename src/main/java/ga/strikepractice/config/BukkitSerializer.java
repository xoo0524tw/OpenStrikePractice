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

    public Object deserialize(Map<Object, Object> serializedData) {
        Object serializedType = serializedData.get("==");
        if (serializedType == null) {
            return null;
        }
        String typeName = String.valueOf(serializedType);
        if (ConfigurationSerialization.getClassByAlias(typeName) == null) {
            return null;
        }
        LinkedHashMap<String, Object> serializedValues = new LinkedHashMap<>(serializedData.size());
        for (Entry<Object, Object> entry : serializedData.entrySet()) {
            serializedValues.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        try {
            return ConfigurationSerialization.deserializeObject(serializedValues);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public <T> Map<Object, Object> serialize(T input, MapSupplier mapSupplier) {
        if (!(input instanceof ConfigurationSerializable)) {
            return null;
        }
        ConfigurationSerializable configurationSerializable = (ConfigurationSerializable) input;
        Map<Object, Object> serializedData = mapSupplier.supply(4);
        Map<String, Object> serializedValues = configurationSerializable.serialize();
        if (serializedValues != null) {
            serializedData.putAll(serializedValues);
        }
        serializedData.putIfAbsent("==", ConfigurationSerialization.getAlias(configurationSerializable.getClass()));
        return serializedData;
    }

    public Set<Class<?>> getSupportedClasses() {
        return Collections.emptySet();
    }

    public Set<Class<?>> getSupportedParentClasses() {
        return supportedParentClasses;
    }
}
