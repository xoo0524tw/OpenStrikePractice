package ga.strikepractice.utils.reflect;

public class EnumSearch {
    public static <E extends Enum<E>> E findBestMatch(Class<E> type, String name, String delimiter) {
        name = name.toUpperCase();
        Enum bestMatch = null;
        int bestScore = 0;
        for (Enum candidate : (Enum[]) type.getEnumConstants()) {
            String upperCase = candidate.toString().toUpperCase();
            if (name.equals(upperCase)) {
                return (E) candidate;
            }
            int count = 0;
            for (String token : upperCase.split(delimiter)) {
                if (token.equals(name)) {
                    count += 2;
                } else if (token.contains(name) || name.contains(token)) {
                    count++;
                }
            }
            if (count > bestScore) {
                bestScore = count;
                bestMatch = candidate;
            }
        }
        return (E) bestMatch;
    }
}
