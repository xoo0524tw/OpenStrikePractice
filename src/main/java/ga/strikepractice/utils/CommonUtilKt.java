package ga.strikepractice.utils;

import com.google.gson.reflect.TypeToken;

import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Location;

import java.lang.reflect.Type;
import java.util.Map;

public final class CommonUtilKt {
    private static final Type MAP_TYPE;

    public static final String translateColors(String text) {
        return CommonUtil.Companion.translateColors(text);
    }

    public static final String toReadableLocation(Location location) {
        String serialized = new SerializableLocation(location).toReadableString();
        return serialized;
    }

    public static final Type getMAP_TYPE() {
        return MAP_TYPE;
    }

    static {
        Type type = (new TypeToken<Map<String, ? extends Object>>() {}).getType();
        Intrinsics.checkNotNullExpressionValue(type, "object : TypeToken<Map<String?, Any?>>() {}.type");
        MAP_TYPE = type;
    }
}
