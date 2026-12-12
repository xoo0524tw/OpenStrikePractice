package ga.strikepractice.utils;

import java.util.Comparator;

public class ContainsComparator implements Comparator<String> {
    private final String prefix;

    public ContainsComparator(String prefix) {
        this.prefix = prefix;
    }

    public int compare(String left, String right) {
        if (left.startsWith(this.prefix)) {
            return right.startsWith(this.prefix) ? left.compareTo(right) : -1;
        }
        return right.startsWith(this.prefix) ? 1 : left.compareTo(right);
    }
}
