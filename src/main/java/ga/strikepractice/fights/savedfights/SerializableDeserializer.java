package ga.strikepractice.fights.savedfights;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.CommonUtilKt;

import org.bukkit.Bukkit;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Map;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class SerializableDeserializer implements JsonDeserializer<ConfigurationSerializable> {
    public static final SerializableDeserializer instance = new SerializableDeserializer();

    private SerializableDeserializer() {}

    public ConfigurationSerializable deserialize(JsonElement el, Type type, JsonDeserializationContext context) {
        checkNotNullParameter(el, "el");
        checkNotNullParameter(type, "type");
        checkNotNullParameter(context, "context");
        try {
            Map<String, Object> serializedValues = context.deserialize(el, CommonUtilKt.getMAP_TYPE());
            if (type == BattleKit.class) {
                return BattleKit.getKit((String) serializedValues.get("name"));
            }
            if (type == ItemStack.class && el.getAsJsonObject().has("meta")) {
                Map<String, Object> meta = context.deserialize(el.getAsJsonObject().get("meta"),
                        CommonUtilKt.getMAP_TYPE());
                serializedValues.put("meta", ConfigurationSerialization.deserializeObject(
                        meta, ConfigurationSerialization.getClassByAlias("ItemMeta")));
            }
            Class<?> targetType = Class.forName(type.getTypeName());
            Method method = targetType.getMethod("deserialize", Map.class);
            return (ConfigurationSerializable) method.invoke(null, serializedValues);
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to deserialize from json: " + type.getTypeName() + ", " + el);
            failure.printStackTrace();
            return null;
        }
    }
}
