package ga.strikepractice.menu.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

public class TextResolver {

    private final Map<String, String> replacements = new HashMap<>();

    public TextResolver replace(String var1, String var2) {
        this.replacements.put(var1, var2);
        return this;
    }

    public TextResolver replaceObject(String var1, Object var2) {
        return this.replace(var1, String.valueOf(var2));
    }

    public TextResolver merge(TextResolver... var1) {
        for (TextResolver var5 : var1) {
            this.replacements.putAll(var5.getReplacements());
        }
        return this;
    }

    public String resolve(String var1) {
        String var2 = var1;
        for (Entry var4 : this.replacements.entrySet()) {
            var2 = var2.replace((CharSequence) var4.getKey(), (CharSequence) var4.getValue());
        }
        return var2;
    }

    public List<String> resolveList(List<String> var1) {
        return var1.stream().map(this::resolve).collect(Collectors.toList());
    }

    public Map<String, String> getReplacements() {
        return this.replacements;
    }
}
