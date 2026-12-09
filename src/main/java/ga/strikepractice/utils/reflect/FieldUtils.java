package ga.strikepractice.utils.reflect;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class FieldUtils {
    public static List<Field> getFieldsByType(Class<?> var0, Class<?> var1) {
        ArrayList var2 = new ArrayList();
        try {
            for (Field var6 : var0.getDeclaredFields()) {
                if (var6.getType().equals(var1)) {
                    var6.setAccessible(true);
                    var2.add(var6);
                }
            }
        } catch (IllegalArgumentException | SecurityException var7) {
            var7.printStackTrace();
        }
        return var2;
    }

    public static Object getValue(Field var0, Object var1) {
        try {
            return var0.get(var1);
        } catch (IllegalArgumentException | IllegalAccessException var3) {
            var3.printStackTrace();
            return null;
        }
    }

    public static boolean setValue(Field var0, Object var1, Object var2) {
        try {
            var0.set(var1, var2);
            return true;
        } catch (IllegalArgumentException | IllegalAccessException var4) {
            var4.printStackTrace();
            return false;
        }
    }

    public static Field getField(Class<?> var0, String var1) {
        try {
            Field var2 = var0.getDeclaredField(var1);
            var2.setAccessible(true);
            return var2;
        } catch (IllegalArgumentException | NoSuchFieldException | SecurityException var3) {
            return null;
        }
    }
}
