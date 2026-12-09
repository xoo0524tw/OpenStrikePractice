package ga.strikepractice.utils;

import com.google.gson.reflect.TypeToken;

import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Location;

import java.lang.reflect.Type;
import java.util.Map;

public final class CommonUtilKt {
    private static final Type MAP_TYPE;

    public static final String translateColors(String var0) {
        return CommonUtil.Companion.translateColors(var0);
    }

    public static final String toReadableLocation(Location var0) {
        String var10000 = new SerializableLocation(var0).toReadableString();
        return var10000;
    }

    public static final Type getMAP_TYPE() {
        return MAP_TYPE;
    }

    static {
        Type var10000 = (new TypeToken<Map<String, ? extends Object>>() {}).getType();
        Intrinsics.checkNotNullExpressionValue(
                var10000, "object : TypeToken<Map<String?, Any?>>() {}.type");
        MAP_TYPE = var10000;
    }
}
