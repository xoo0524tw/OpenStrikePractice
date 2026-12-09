package ga.strikepractice.fights.savedfights;

import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.lang.reflect.Type;

public final class SerializableSerializer implements JsonSerializer<ConfigurationSerializable> {
    public static final SerializableSerializer instance = new SerializableSerializer();

    private SerializableSerializer() {}

    public JsonElement serialize(
            ConfigurationSerializable serializable, Type type, JsonSerializationContext context) {
        JsonElement var10000 = context.serialize(serializable.serialize());
        return var10000;
    }
}
