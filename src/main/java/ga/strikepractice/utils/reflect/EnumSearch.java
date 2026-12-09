package ga.strikepractice.utils.reflect;

public class EnumSearch {
    public static <E extends Enum<E>> E findBestMatch(Class<E> var0, String var1, String var2) {
        var1 = var1.toUpperCase();
        Enum var3 = null;
        int var4 = 0;
        for (Enum var8 : (Enum[]) var0.getEnumConstants()) {
            String var9 = var8.toString().toUpperCase();
            if (var1.equals(var9)) {
                return (E) var8;
            }
            int var10 = 0;
            for (String var14 : var9.split(var2)) {
                if (var14.equals(var1)) {
                    var10 += 2;
                } else if (var14.contains(var1) || var1.contains(var14)) {
                    var10++;
                }
            }
            if (var10 > var4) {
                var4 = var10;
                var3 = var8;
            }
        }
        return (E) var3;
    }
}
