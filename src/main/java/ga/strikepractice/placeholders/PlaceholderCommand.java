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
        StrikePractice var22 = StrikePractice.getInstance();
        var22.placeholders.computeCommonPlaceholders("");
        Map var47 = var22.placeholders.playerPlaceholders;
        Map var24 = var47;
        boolean var5 = false;
        Map var6 = var24;
        ArrayList var7 = new ArrayList(var24.size());
        boolean var8 = false;
        for (Entry var10 : (Iterable<Entry>) (var6.entrySet())) {
            Entry var11 = var10;
            ArrayList var41 = var7;
            String var13 = (String) var11.getKey();
            Function var14 = (Function) var11.getValue();
            Object var15;
            try {
                var15 = var14.apply(PlaceholderContext.of((Player) sender));
            } catch (Exception var21) {
                var15 = "[not available now]";
            }
            Object var17 = var15;
            var41.add(
                    new PlaceholderCommand.PlaceholderEntry(
                            60 + var13 + 62,
                            var17 != null ? var17.toString() : null,
                            "per-player"));
        }
        Collection var42 = var7;
        Map var10001 = var22.placeholders.commonPlaceholders;
        var24 = var10001;
        var5 = false;
        var6 = var24;
        var7 = new ArrayList(var24.size());
        var8 = false;
        for (Entry var36 : (Iterable<Entry>) (var6.entrySet())) {
            Entry var37 = var36;
            ArrayList var44 = var7;
            String var39 = (String) var37.getKey();
            String var40 = (String) var37.getValue();
            var44.add(new PlaceholderCommand.PlaceholderEntry(var39, var40, "common"));
        }
        List var23 = CollectionsKt.plus(var42, var7);
        SPDebugger.Companion var26 = SPDebugger.Companion;
        var5 = false;
        SPDebugger.debug(var23.size() + " placeholders done");
        String var50 = UUID.randomUUID().toString();
        String var27 = var50;
        String var30 = new Gson().toJson(new PlaceholderCommand.PlaceholderCategory(var23, var27));
        Scheduler.runAsync(() -> PlaceholderCommand.sendPlaceholdersList(var30, sender, var27));
    }

    private static final void sendPlaceholdersList(
            String var0, CommandSender $sender, String $token) {
        SPDebugger.debug("async...");
        String var11 = "https://sp-placeholders.toppe.dev";
        String var17 = var11 + "/api/set-data";
        String var12 = HttpUtil.postJson(var17, var0);
        SPDebugger.debug("received: " + var12);
        $sender.sendMessage("");
        if (var12 == null) {
            $sender.sendMessage("An error occurred");
        } else {
            $sender.sendMessage(ChatColor.YELLOW + var11 + "/?token=" + $token);
        }
    }

    public static final class PlaceholderEntry {

        @SerializedName("placeholder")
        private final String placeholder;

        @SerializedName("currentValue")
        private final String currentValue;

        @SerializedName("type")
        private final String type;

        public PlaceholderEntry(String placeholder, String var2, String var3) {
            this.placeholder = placeholder;
            this.currentValue = var2;
            this.type = var3;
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

        public PlaceholderCategory(
                List<PlaceholderCommand.PlaceholderEntry> placeholders, String token) {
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
