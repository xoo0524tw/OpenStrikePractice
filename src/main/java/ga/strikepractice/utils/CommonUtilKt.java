package ga.strikepractice.utils;

import com.google.gson.reflect.TypeToken;

import org.bukkit.Location;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.Objects;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class CommonUtilKt {
    private static final Type MAP_TYPE;

    public static final String translateColors(String text) {
        checkNotNullParameter(text, "<this>");
        return CommonUtil.Companion.translateColors(text);
    }

    public static final String toReadableLocation(Location location) {
        checkNotNullParameter(location, "<this>");
        String serialized = new SerializableLocation(location).toReadableString();
        return serialized;
    }

    public static final Type getMAP_TYPE() {
        return MAP_TYPE;
    }

    static {
        Type type = (new TypeToken<Map<String, ? extends Object>>() {}).getType();
        Objects.requireNonNull(type,
                "object : TypeToken<Map<String?, Any?>>() {}.type must not be null");
        MAP_TYPE = type;
    }
}
