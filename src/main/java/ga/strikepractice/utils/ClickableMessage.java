package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ClickableMessage {
    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");

    public static void sendMessage(Player var0, String var1, String var2) {
        var1 = StrikePractice.getInstance().placeholders.replacePlaceholders(var0, var1, "", true);
        dispatchCommand(var0, buildJson(var1, var2, true));
    }

    static String buildTellrawJson(String var0, String var1) {
        return buildJson(var0, var1, true);
    }

    static String buildComponentJson(String var0, String var1) {
        return buildJson(var0, var1, false);
    }

    private static String buildJson(String var0, String var1, boolean var2) {
        List var3 = splitHexSegments(var0, var1);
        if (var3.size() == 1 && ((String) var3.get(0)).isEmpty()) {
            String var7 =
                    "{\"text\":\""
                            + var0
                            + (var2 ? " " : "")
                            + "\","
                            + buildClickEventJson(var1)
                            + "}";
            return var2 ? " [\"\"," + var7 + "]" : "," + var7;
        }
        StringBuilder var4 = new StringBuilder(var2 ? " [\"\"" : "");
        for (String var6 : (Iterable<String>) (var3)) {
            var4.append(var6);
        }
        if (var2) {
            var4.append("]");
        }
        return var4.toString();
    }

    private static List<String> splitHexSegments(String var0, String var1) {
        ArrayList var2 = new ArrayList();
        Matcher var3 = HEX_COLOR_PATTERN.matcher(var0);
        if (!var3.find()) {
            var2.add("");
            return var2;
        }
        int var4 = 0;
        var3.reset();
        while (var3.find()) {
            if (var3.start() > var4) {
                String var5 = var0.substring(var4, var3.start());
                var2.add(
                        ",{\"text\":\""
                                + escapeJson(var5)
                                + "\","
                                + buildClickEventJson(var1)
                                + "}");
            }
            int var8 = var0.length();
            for (int var6 = var3.end(); var6 < var0.length(); var6++) {
                int var7 = var0.charAt(var6);
                if (var7 == 167 && var6 + 1 < var0.length()
                        || var7 == 35
                                && var6 + 6 < var0.length()
                                && HEX_COLOR_PATTERN
                                        .matcher(var0.substring(var6, var6 + 7))
                                        .matches()) {
                    var8 = var6;
                    break;
                }
            }
            String var9 = var0.substring(var3.end(), var8);
            if (!var9.isEmpty()) {
                var2.add(
                        ",{\"text\":\""
                                + escapeJson(var9)
                                + "\",\"color\":\""
                                + var3.group()
                                + "\","
                                + buildClickEventJson(var1)
                                + "}");
            }
            var4 = var8;
        }
        if (var4 < var0.length()) {
            var2.add(
                    ",{\"text\":\""
                            + escapeJson(var0.substring(var4))
                            + "\","
                            + buildClickEventJson(var1)
                            + "}");
        }
        return var2;
    }

    private static String escapeJson(String var0) {
        return var0.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String buildClickEventJson(String var0) {
        try {
            if (VersionUtil.isOver(1, 21, 4)) {
                return "\"click_event\":{\"action\":\"run_command\",\"command\":\"" + var0 + "\"}";
            }
        } catch (NoClassDefFoundError | ExceptionInInitializerError var2) {
            System.err.println(
                    "VersionUtil initialization failed, using fallback for click event JSON: "
                            + var2.getMessage());
        }
        return "\"clickEvent\":{\"action\":\"run_command\",\"value\":\"" + var0 + "\"}";
    }

    private static void dispatchCommand(Player var0, String var1) {
        if (var0 != null && Bukkit.getPlayer(var0.getUniqueId()) != null) {
            SPDebugger.debug("Sending clickable message to " + var0.getName() + ": " + var1);
            StrikePractice.getInstance().getNMSProvider().getAccess().sendJsonMessage(var0, var1);
        }
    }
}
