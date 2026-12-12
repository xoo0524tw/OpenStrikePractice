package ga.strikepractice.fights.savedfights;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;

import ga.strikepractice.utils.CommonUtilKt;

import org.bukkit.Bukkit;
import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Map;

public final class SerializableDeserializer implements JsonDeserializer<ConfigurationSerializable> {
    public static final SerializableDeserializer instance = new SerializableDeserializer();

    private SerializableDeserializer() {}

    public ConfigurationSerializable deserialize(JsonElement el, Type type, JsonDeserializationContext context) {
        try {
            Object decodedData = context.deserialize(el, CommonUtilKt.getMAP_TYPE());
            Map<?, ?> serializedValues = (Map<?, ?>) decodedData;
            Class<?> targetType = Class.forName(type.getTypeName());
            Class<?>[] classes = new Class<?>[] {Map.class};
            Method method = targetType.getMethod("deserialize", classes);
            Object[] arguments = new Object[] {serializedValues};
            Object deserializedValue = method.invoke(null, arguments);
            return (ConfigurationSerializable) deserializedValue;
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to deserialize from json: " + type.getTypeName() + ", " + el);
            failure.printStackTrace();
            return null;
        }
    }
}
