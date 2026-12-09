package ga.strikepractice.utils;

import java.util.Comparator;

public class ContainsComparator implements Comparator<String> {
    private final String prefix;

    public ContainsComparator(String var1) {
        this.prefix = var1;
    }

    public int compare(String var1, String var2) {
        if (var1.startsWith(this.prefix)) {
            return var2.startsWith(this.prefix) ? var1.compareTo(var2) : -1;
        } else {
            return var2.startsWith(this.prefix) ? 1 : var1.compareTo(var2);
        }
    }
}
