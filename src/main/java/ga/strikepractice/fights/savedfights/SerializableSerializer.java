package ga.strikepractice.fights.savedfights;

import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import org.bukkit.configuration.serialization.ConfigurationSerializable;

import java.lang.reflect.Type;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class SerializableSerializer implements JsonSerializer<ConfigurationSerializable> {
    public static final SerializableSerializer instance = new SerializableSerializer();

    private SerializableSerializer() {}

    public JsonElement serialize(
            ConfigurationSerializable serializable, Type type, JsonSerializationContext context) {
        checkNotNullParameter(serializable, "serializable");
        checkNotNullParameter(type, "type");
        checkNotNullParameter(context, "context");
        JsonElement jsonElement = context.serialize(serializable.serialize());
        return jsonElement;
    }
}
