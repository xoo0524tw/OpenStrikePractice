package ga.strikepractice.fights.savedfights;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.bukkit.configuration.serialization.ConfigurationSerializable;

public final class SavedFightKt {

    public static final Gson createGson() {
        return new GsonBuilder()
                .registerTypeHierarchyAdapter(
                        ConfigurationSerializable.class, SerializableDeserializer.instance)
                .registerTypeHierarchyAdapter(
                        ConfigurationSerializable.class, SerializableSerializer.instance)
                .create();
    }
}
