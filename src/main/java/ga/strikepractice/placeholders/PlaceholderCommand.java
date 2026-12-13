package ga.strikepractice.placeholders;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.HttpUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class PlaceholderCommand {
    public final void handle(CommandSender sender) {
        checkNotNullParameter(sender, "sender");
        sender.sendMessage(ChatColor.GRAY + "Creating a placeholder view...");
        SPDebugger.debug("sprac placeholders, executing:");
        StrikePractice plugin = StrikePractice.getInstance();
        plugin.placeholders.computeCommonPlaceholders("");
        Map<String, Function<PlaceholderContext, Object>> playerMappings = plugin.placeholders.playerPlaceholders;
        List<PlaceholderEntry> playerEntries = new ArrayList<>(playerMappings.size());
        for (Entry<String, Function<PlaceholderContext, Object>> entry : playerMappings.entrySet()) {
            String key = entry.getKey();
            Function<PlaceholderContext, Object> resolver = entry.getValue();
            Object resolved;
            try {
                resolved = resolver.apply(PlaceholderContext.of((Player) sender));
            } catch (Exception ignored) {
                resolved = "[not available now]";
            }
            playerEntries.add(new PlaceholderEntry('<' + key + '>',
                    resolved == null ? null : resolved.toString(), "per-player"));
        }
        Map<String, String> commonMappings = plugin.placeholders.commonPlaceholders;
        List<PlaceholderEntry> commonEntries = new ArrayList<>(commonMappings.size());
        for (Entry<String, String> entry : commonMappings.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            commonEntries.add(new PlaceholderEntry(key, value, "common"));
        }

        List<PlaceholderEntry> entries = new ArrayList<>(playerEntries);
        entries.addAll(commonEntries);
        SPDebugger.Companion.debug(entries.size() + " placeholders done");
        String token = UUID.randomUUID().toString();
        String json = new Gson().toJson(new PlaceholderCommand.PlaceholderCategory(entries, token));
        Scheduler.runAsync(() -> PlaceholderCommand.sendPlaceholdersList(json, sender, token));
    }

    private static final void sendPlaceholdersList(String prefix, CommandSender sender, String token) {
        checkNotNullParameter(sender, "$sender");
        checkNotNullParameter(token, "$token");
        SPDebugger.debug("async...");
        String baseUrl = "https://sp-placeholders.toppe.dev";
        String endpoint = baseUrl + "/api/set-data";
        String response = HttpUtil.postJson(endpoint, prefix);
        SPDebugger.debug("received: " + response);
        sender.sendMessage("");
        if (response == null) {
            sender.sendMessage("An error occurred");
        } else {
            sender.sendMessage(ChatColor.YELLOW + baseUrl + "/?token=" + token);
        }
    }

    public static final class PlaceholderEntry {
        @SerializedName("placeholder")
        private final String placeholder;

        @SerializedName("currentValue")
        private final String currentValue;

        @SerializedName("type")
        private final String type;

        public PlaceholderEntry(String placeholder, String currentValue, String type) {
            checkNotNullParameter(placeholder, "placeholder");
            this.placeholder = placeholder;
            this.currentValue = currentValue;
            this.type = type;
        }

        public final String getPlaceholder() {
            return this.placeholder;
        }

        public final String getCurrentValue() {
            return this.currentValue;
        }

        public final String getType() {
            return this.type;
        }
    }

    public static final class PlaceholderCategory {
        @SerializedName("placeholders")
        private final List<PlaceholderCommand.PlaceholderEntry> placeholders;

        @SerializedName("token")
        private final String token;

        public PlaceholderCategory(List<PlaceholderCommand.PlaceholderEntry> placeholders, String token) {
            checkNotNullParameter(placeholders, "placeholders");
            checkNotNullParameter(token, "token");
            this.placeholders = placeholders;
            this.token = token;
        }

        public final List<PlaceholderCommand.PlaceholderEntry> getPlaceholders() {
            return this.placeholders;
        }

        public final String getToken() {
            return this.token;
        }
    }
}
