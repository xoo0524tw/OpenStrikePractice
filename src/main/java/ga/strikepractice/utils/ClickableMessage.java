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

    public static void sendMessage(Player player, String message, String command) {
        message = StrikePractice.getInstance().placeholders.replacePlaceholders(player, message, "", true);
        dispatchCommand(player, buildJson(message, command, true));
    }

    static String buildTellrawJson(String text, String command) {
        return buildJson(text, command, true);
    }

    static String buildComponentJson(String text, String command) {
        return buildJson(text, command, false);
    }

    private static String buildJson(String text, String command, boolean legacy) {
        List<String> messageSegments = splitHexSegments(text, command);
        if (messageSegments.size() == 1 && (messageSegments.get(0)).isEmpty()) {
            String json = "{\"text\":\"" + text + (legacy ? " " : "") + "\"," + buildClickEventJson(command) + "}";
            return legacy ? " [\"\"," + json + "]" : "," + json;
        }
        StringBuilder builder = new StringBuilder(legacy ? " [\"\"" : "");
        for (String segment : (Iterable<String>) (messageSegments)) {
            builder.append(segment);
        }
        if (legacy) {
            builder.append("]");
        }
        return builder.toString();
    }

    private static List<String> splitHexSegments(String text, String command) {
        ArrayList<String> segments = new ArrayList<>();
        Matcher matcher = HEX_COLOR_PATTERN.matcher(text);
        if (!matcher.find()) {
            segments.add("");
            return segments;
        }
        int cursor = 0;
        matcher.reset();
        while (matcher.find()) {
            if (matcher.start() > cursor) {
                String plainText = text.substring(cursor, matcher.start());
                segments.add(",{\"text\":\"" + escapeJson(plainText) + "\"," + buildClickEventJson(command) + "}");
            }
            int length = text.length();
            for (int index = matcher.end(); index < text.length(); index++) {
                int character = text.charAt(index);
                if (character == 167 && index + 1 < text.length() || character == 35 && index + 6 < text.length()
                        && HEX_COLOR_PATTERN.matcher(text.substring(index, index + 7)).matches()) {
                    length = index;
                    break;
                }
            }
            String remaining = text.substring(matcher.end(), length);
            if (!remaining.isEmpty()) {
                segments.add(",{\"text\":\"" + escapeJson(remaining) + "\",\"color\":\"" + matcher.group()
                        + "\"," + buildClickEventJson(command) + "}");
            }
            cursor = length;
        }
        if (cursor < text.length()) {
            segments.add(",{\"text\":\"" + escapeJson(text.substring(cursor))
                    + "\"," + buildClickEventJson(command) + "}");
        }
        return segments;
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                .replace("\r", "\\r").replace("\t", "\\t");
    }

    private static String buildClickEventJson(String command) {
        try {
            if (VersionUtil.isOver(1, 21, 4)) {
                return "\"click_event\":{\"action\":\"run_command\",\"command\":\"" + command + "\"}";
            }
        } catch (NoClassDefFoundError | ExceptionInInitializerError linkageError) {
            System.err.println("VersionUtil initialization failed, using fallback for click event JSON: "
                    + linkageError.getMessage());
        }
        return "\"clickEvent\":{\"action\":\"run_command\",\"value\":\"" + command + "\"}";
    }

    private static void dispatchCommand(Player player, String command) {
        if (!(player != null && Bukkit.getPlayer(player.getUniqueId()) != null)) {
            return;
        }

        SPDebugger.debug("Sending clickable message to " + player.getName() + ": " + command);
        StrikePractice.getInstance().getNMSProvider().getAccess().sendJsonMessage(player, command);
    }
}
