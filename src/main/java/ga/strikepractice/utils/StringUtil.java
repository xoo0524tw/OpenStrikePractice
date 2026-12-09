package ga.strikepractice.utils;

import org.apache.commons.lang.StringUtils;

import java.util.List;
import java.util.regex.Pattern;

public class StringUtil {
    private static final Pattern ALPHANUMERIC_PATTERN = Pattern.compile("^[a-zA-Z0-9]*$");

    public static boolean isAlphaNumeric(String var0) {
        return ALPHANUMERIC_PATTERN.matcher(var0).matches();
    }

    public static double similarity(String var0, String var1) {
        double var2 = var0.length();
        int var4 = StringUtils.getLevenshteinDistance(var0, var1);
        return 1.0 - var4 / var2;
    }

    public static String toMultilineString(Object var0) {
        if (var0 == null) {
            return null;
        } else if (var0 instanceof String) {
            return (String) var0;
        } else if (var0 instanceof List) {
            List var1 = (List) var0;
            return var1.isEmpty() ? "" : String.join("\n", var1);
        } else {
            return String.valueOf(var0);
        }
    }

    public static String toMiniMessageLines(Object var0) {
        if (var0 == null) {
            return null;
        } else if (var0 instanceof String) {
            return ((String) var0).replace("\\n", "<br>");
        } else if (var0 instanceof List) {
            List var1 = (List) var0;
            return var1.isEmpty() ? "" : String.join("<br>", var1);
        } else {
            return String.valueOf(var0);
        }
    }
}
