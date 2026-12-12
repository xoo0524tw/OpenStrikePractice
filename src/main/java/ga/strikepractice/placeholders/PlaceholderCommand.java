package ga.strikepractice.placeholders;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.HttpUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import kotlin.collections.CollectionsKt;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.function.Function;

public final class PlaceholderCommand {
    public final void handle(CommandSender sender) {
        sender.sendMessage(ChatColor.GRAY + "Creating a placeholder view...");
        SPDebugger.debug("sprac placeholders, executing:");
        StrikePractice plugin = StrikePractice.getInstance();
        plugin.placeholders.computeCommonPlaceholders("");
        Map mapping = plugin.placeholders.playerPlaceholders;
        Map playerMappings = mapping;
        boolean loopFlag = false;
        Map activeMappings = playerMappings;
        ArrayList results = new ArrayList(playerMappings.size());
        boolean mappingFlag = false;
        for (Entry entry : (Iterable<Entry>) (activeMappings.entrySet())) {
            Entry otherEntry = entry;
            ArrayList destination = results;
            String key = (String) otherEntry.getKey();
            Function entryValue = (Function) otherEntry.getValue();
            Object resolved;
            try {
                resolved = entryValue.apply(PlaceholderContext.of((Player) sender));
            } catch (Exception ignored) {
                resolved = "[not available now]";
            }
            Object resolvedValue = resolved;
            destination.add(new PlaceholderCommand.PlaceholderEntry(60 + key + 62,
                    resolvedValue != null ? resolvedValue.toString() : null, "per-player"));
        }
        Collection elements = results;
        Map commonMappings = plugin.placeholders.commonPlaceholders;
        playerMappings = commonMappings;
        loopFlag = false;
        activeMappings = playerMappings;
        results = new ArrayList(playerMappings.size());
        mappingFlag = false;
        for (Entry entry : (Iterable<Entry>) (activeMappings.entrySet())) {
            Entry otherEntry = entry;
            ArrayList output = results;
            String key = (String) otherEntry.getKey();
            String entryValue = (String) otherEntry.getValue();
            output.add(new PlaceholderCommand.PlaceholderEntry(key, entryValue, "common"));
        }
        List entries = CollectionsKt.plus(elements, results);
        SPDebugger.Companion companion = SPDebugger.Companion;
        loopFlag = false;
        SPDebugger.debug(entries.size() + " placeholders done");
        String requestId = UUID.randomUUID().toString();
        String token = requestId;
        String json = new Gson().toJson(new PlaceholderCommand.PlaceholderCategory(entries, token));
        Scheduler.runAsync(() -> PlaceholderCommand.sendPlaceholdersList(json, sender, token));
    }

    private static final void sendPlaceholdersList(String prefix, CommandSender $sender, String $token) {
        SPDebugger.debug("async...");
        String baseUrl = "https://sp-placeholders.toppe.dev";
        String endpoint = baseUrl + "/api/set-data";
        String response = HttpUtil.postJson(endpoint, prefix);
        SPDebugger.debug("received: " + response);
        $sender.sendMessage("");
        if (response == null) {
            $sender.sendMessage("An error occurred");
        } else {
            $sender.sendMessage(ChatColor.YELLOW + baseUrl + "/?token=" + $token);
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
