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

    public ConfigurationSerializable deserialize(
            JsonElement el, Type type, JsonDeserializationContext context) {
        try {
            Object var10000 = context.deserialize(el, CommonUtilKt.getMAP_TYPE());
            Map var4 = (Map) var10000;
            Class var5 = Class.forName(type.getTypeName());
            Class[] var7 = new Class[] {Map.class};
            Method var10 = var5.getMethod("deserialize", var7);
            Object[] var9 = new Object[] {var4};
            Object var6 = var10.invoke(null, var9);
            return (ConfigurationSerializable) var6;
        } catch (Exception var8) {
            Bukkit.getLogger()
                    .warning("Failed to deserialize from json: " + type.getTypeName() + ", " + el);
            var8.printStackTrace();
            return null;
        }
    }
}
