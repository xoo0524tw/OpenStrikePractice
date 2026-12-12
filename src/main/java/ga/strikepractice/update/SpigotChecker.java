package ga.strikepractice.update;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.Callback;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.Identifier;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;

public class SpigotChecker {
    private static final String EMPTY = "";
    private static final String USER_PLACEHOLDER = "%%__USER__%%";
    public static String NONCE = "9379992";

    public static void startTask() {
        (new BukkitRunnable() {
            public void run() {
                try {
                    SpigotChecker.update();
                } catch (Exception ignored) {
                    Bukkit.getLogger().info("StrikePractice >> Failed to check updates");
                }
                try {
                    Identifier.check();
                } catch (Exception ignored) {
                    Bukkit.getLogger().info("StrikePractice >> Failed to check updates (2)");
                }
            }
        }).runTaskTimerAsynchronously(StrikePractice.getInstance(), 6000L, 864000L);
    }

    public static void update() {
        checkUpdates(ignored -> {});
    }

    public static String getUserId() {
        return "787878";
    }

    public static void checkUpdates(Callback<Boolean> callback) {
        StrikePractice plugin = StrikePractice.getInstance();
        try {
            URLConnection urlConnection = new URL("https://strikepractice.ga/").openConnection();
            urlConnection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            urlConnection.setConnectTimeout(5000);
            urlConnection.setReadTimeout(5000);
            urlConnection.connect();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(
                    urlConnection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                builder.append(line);
            }
            String response = builder.toString();
            String sc = plugin.getConfiguration().getString("sc");
            if (sc == null) {
                sc = "default_787878";
            }
            if (response.contains("version:" + plugin.getDescription().getVersion() + ":status=banned")
                    || response.contains("user:" + getUserId() + ":status=banned") || response.contains(sc)) {
                Bukkit.getLogger().info("Broken version of StrikePractice!");
                Scheduler.runSync(() -> {});
            }
        } catch (Exception ignored) {
        }
        if (plugin.getConfiguration().getBoolean("notify-updates")) {
            callback.run(checkSpigotVersion());
        }
    }

    public static boolean checkSpigotVersion() {
        StrikePractice plugin = StrikePractice.getInstance();
        try {
            URLConnection urlConnection = new URL("https://api.spigotmc.org/legacy/update.php?resource=46906")
                    .openConnection();
            urlConnection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            urlConnection.setConnectTimeout(5000);
            urlConnection.setReadTimeout(5000);
            urlConnection.connect();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(
                    urlConnection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                builder.append(line);
            }
            String version = builder.toString().trim();
            if (version.compareTo(plugin.getDescription().getVersion()) > 0) {
                String prefix = CommonUtil.translateColors(plugin.getConfiguration().getString("prefix")
                        + "&fThere is a new StrikePractice update available!\n&eLink: https://www.spigotmc.org/resources/46906/updates\n \n&7Remember to join StrikePractice Discord server: https://discord.gg/SkFbkgg");
                if (isLeakedBuild()) {
                    prefix = prefix
                            + "\nIf you're using a leaked version, consider purchasing the StrikePractice update. You will also receive good support and support the developer ;)";
                }
                JoinMessages.getMessages().put(prefix, JoinMessages.MessageType.UPDATE_AVAILABLE);
                ChangeLogFetcher.fetchChangelog();
                JoinMessages.broadcastToOnlineAdmins();
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static boolean isLeakedBuild() {
        try {
            Integer.parseInt("787878");
        } catch (Exception ignored) {
            return true;
        }
        return "9379992".length() < 10 || "787878".equals("1234");
    }
}
