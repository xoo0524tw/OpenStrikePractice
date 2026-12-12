package ga.strikepractice.utils;

import org.apache.commons.lang.StringUtils;

import java.util.List;
import java.util.regex.Pattern;

public class StringUtil {
    private static final Pattern ALPHANUMERIC_PATTERN = Pattern.compile("^[a-zA-Z0-9]*$");

    public static boolean isAlphaNumeric(String text) {
        return ALPHANUMERIC_PATTERN.matcher(text).matches();
    }

    public static double similarity(String first, String second) {
        double length = first.length();
        int levenshteinDistance = StringUtils.getLevenshteinDistance(first, second);
        return 1.0 - levenshteinDistance / length;
    }

    public static String toMultilineString(Object input) {
        if (input == null) {
            return null;
        }
        if (input instanceof String) {
            return (String) input;
        }
        if (input instanceof List) {
            List<? extends CharSequence> entries = (List<? extends CharSequence>) input;
            return entries.isEmpty() ? "" : String.join("\n", entries);
        }
        return String.valueOf(input);
    }

    public static String toMiniMessageLines(Object input) {
        if (input == null) {
            return null;
        }
        if (input instanceof String) {
            return ((String) input).replace("\\n", "<br>");
        }
        if (input instanceof List) {
            List<? extends CharSequence> entries = (List<? extends CharSequence>) input;
            return entries.isEmpty() ? "" : String.join("<br>", entries);
        }
        return String.valueOf(input);
    }
}
