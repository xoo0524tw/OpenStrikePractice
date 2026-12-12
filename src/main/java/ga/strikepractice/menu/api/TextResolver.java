package ga.strikepractice.menu.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

public class TextResolver {
    private final Map<String, String> replacements = new HashMap<>();

    public TextResolver replace(String key, String replacement) {
        this.replacements.put(key, replacement);
        return this;
    }

    public TextResolver replaceObject(String key, Object replacement) {
        return this.replace(key, String.valueOf(replacement));
    }

    public TextResolver merge(TextResolver... textResolvers) {
        for (TextResolver textResolver : textResolvers) {
            this.replacements.putAll(textResolver.getReplacements());
        }
        return this;
    }

    public String resolve(String key) {
        String resolved = key;
        for (Entry<String, String> entry : this.replacements.entrySet()) {
            resolved = resolved.replace((CharSequence) entry.getKey(), (CharSequence) entry.getValue());
        }
        return resolved;
    }

    public List<String> resolveList(List<String> lines) {
        return lines.stream().map(this::resolve).collect(Collectors.toList());
    }

    public Map<String, String> getReplacements() {
        return this.replacements;
    }
}
