package ga.strikepractice.utils.reflect;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class FieldUtils {
    public static List<Field> getFieldsByType(Class<?> type, Class<?> fieldType) {
        ArrayList<Field> fields = new ArrayList<>();
        try {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType().equals(fieldType)) {
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
        } catch (IllegalArgumentException | SecurityException runtimeException) {
            runtimeException.printStackTrace();
        }
        return fields;
    }

    public static Object getValue(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalArgumentException | IllegalAccessException failure) {
            failure.printStackTrace();
            return null;
        }
    }

    public static boolean setValue(Field field, Object target, Object newValue) {
        try {
            field.set(target, newValue);
            return true;
        } catch (IllegalArgumentException | IllegalAccessException failure) {
            failure.printStackTrace();
            return false;
        }
    }

    public static Field getField(Class<?> type, String fieldName) {
        try {
            Field field = type.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field;
        } catch (IllegalArgumentException | NoSuchFieldException | SecurityException ignored) {
            return null;
        }
    }
}
