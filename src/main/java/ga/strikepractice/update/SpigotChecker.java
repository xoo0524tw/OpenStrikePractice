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
                        } catch (Exception var3) {
                            Bukkit.getLogger().info("StrikePractice >> Failed to check updates");
                        }
                        try {
                            Identifier.check();
                        } catch (Exception var2) {
                            Bukkit.getLogger()
                                    .info("StrikePractice >> Failed to check updates (2)");
                        }
                    }
                })
                .runTaskTimerAsynchronously(StrikePractice.getInstance(), 6000L, 864000L);
    }

    public static void update() {
        checkUpdates(var0 -> {});
    }

    public static String getUserId() {
        return "787878";
    }

    public static void checkUpdates(Callback<Boolean> var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        try {
            URLConnection var2 = new URL("https://strikepractice.ga/").openConnection();
            var2.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            var2.setConnectTimeout(5000);
            var2.setReadTimeout(5000);
            var2.connect();
            BufferedReader var3 =
                    new BufferedReader(
                            new InputStreamReader(var2.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder var4 = new StringBuilder();
            String var5;
            while ((var5 = var3.readLine()) != null) {
                var4.append(var5);
            }
            String var6 = var4.toString();
            String var7 = var1.getConfiguration().getString("sc");
            if (var7 == null) {
                var7 = "default_787878";
            }
            if (var6.contains("version:" + var1.getDescription().getVersion() + ":status=banned")
                    || var6.contains("user:" + getUserId() + ":status=banned")
                    || var6.contains(var7)) {
                Bukkit.getLogger().info("Broken version of StrikePractice!");
                Scheduler.runSync(() -> {});
            }
        } catch (Exception var8) {
        }
        if (var1.getConfiguration().getBoolean("notify-updates")) {
            var0.run(checkSpigotVersion());
        }
    }

    public static boolean checkSpigotVersion() {
        StrikePractice var0 = StrikePractice.getInstance();
        try {
            URLConnection var1 =
                    new URL("https://api.spigotmc.org/legacy/update.php?resource=46906")
                            .openConnection();
            var1.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            var1.setConnectTimeout(5000);
            var1.setReadTimeout(5000);
            var1.connect();
            BufferedReader var2 =
                    new BufferedReader(
                            new InputStreamReader(var1.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder var3 = new StringBuilder();
            String var4;
            while ((var4 = var2.readLine()) != null) {
                var3.append(var4);
            }
            String var5 = var3.toString().trim();
            if (var5.compareTo(var0.getDescription().getVersion()) > 0) {
                String var6 =
                        CommonUtil.translateColors(
                                var0.getConfiguration().getString("prefix")
                                        + "&fThere is a new StrikePractice update available!\n&eLink: https://www.spigotmc.org/resources/46906/updates\n \n&7Remember to join StrikePractice Discord server: https://discord.gg/SkFbkgg");
                if (isLeakedBuild()) {
                    var6 =
                            var6
                                    + "\nIf you're using a leaked version, consider purchasing the StrikePractice update. You will also receive good support and support the developer ;)";
                }
                JoinMessages.getMessages().put(var6, JoinMessages.MessageType.UPDATE_AVAILABLE);
                ChangeLogFetcher.fetchChangelog();
                JoinMessages.broadcastToOnlineAdmins();
                return true;
            }
        } catch (Exception var7) {
        }
        return false;
    }

    private static boolean isLeakedBuild() {
        try {
            Integer.parseInt("787878");
        } catch (Exception var1) {
            return true;
        }
        return "9379992".length() < 10 || "787878".equals("1234");
    }
}
