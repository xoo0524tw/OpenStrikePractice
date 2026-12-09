package ga.strikepractice.update;

import com.google.gson.Gson;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtilKt;

import kotlin.collections.MapsKt;
import kotlin.io.CloseableKt;
import kotlin.io.TextStreamsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.random.Random;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class ChangeLogFetcher {
    public static final ChangeLogFetcher.Companion Companion = new ChangeLogFetcher.Companion();

    public static final void fetchChangelog() {
        Companion.fetchChangelog();
    }

    public static final void scheduleCheck() {
        Companion.scheduleCheck();
    }

    public static final class Companion {
        private Companion() {}

        public final void fetchChangelog() {
            StrikePractice var1 = StrikePractice.getInstance();
            try {
                var1.getLogger().info("Checking for StrikePractice updates...");
                URL var2 =
                        new URL(
                                "https://toppe.dev/strikepractice/version.json?ver="
                                        + var1.getDescription().getVersion());
                URLConnection var10000 = var2.openConnection();
                Intrinsics.checkNotNull(
                        var10000,
                        "null cannot be cast to non-null type java.net.HttpURLConnection");
                HttpURLConnection var3 = (HttpURLConnection) var10000;
                var3.setConnectTimeout(10000);
                var3.setReadTimeout(10000);
                InputStream var48 = var3.getInputStream();
                InputStream var5 = var48;
                Charset var6 = Charsets.UTF_8;
                Reader var7 = new InputStreamReader(var5, var6);
                int var8 = 8192;
                java.io.BufferedReader var26 =
                        var7 instanceof BufferedReader
                                ? (BufferedReader) var7
                                : new BufferedReader(var7, var8);
                Throwable var28 = null;
                String var31;
                try {
                    BufferedReader var30 = var26;
                    var31 = TextStreamsKt.readText(var30);
                } catch (Throwable var23) {
                    var28 = var23;
                    throw var23;
                } finally {
                    CloseableKt.closeFinally(var26, var28);
                }
                String var4 = var31;
                Object var49 = new Gson().fromJson(var4, CommonUtilKt.getMAP_TYPE());
                Map var27 = (Map) var49;
                String var50 = (String) var27.get("version");
                if (var50 == null) {
                    throw new Exception("No 'version' in response: " + var4);
                }
                String var29 = var50;
                String var32 = var1.getDescription().getVersion();
                if (var29.compareTo(var32) > 0) {
                    JoinMessages.Companion.getMessages()
                            .values()
                            .removeIf(it -> it == JoinMessages.MessageType.CHANGELOG);
                    Map var34 = JoinMessages.Companion.getMessages();
                    Map var9 = var34;
                    var9.put(
                            var1.getPrefix()
                                    + "You're on "
                                    + var32
                                    + " and the latest version is "
                                    + var29
                                    + 46,
                            JoinMessages.MessageType.CHANGELOG);
                    Map var11 = var27;
                    boolean var12 = false;
                    Map var13 = var11;
                    Map var14 = new LinkedHashMap();
                    for (Entry var17 : (Iterable<Entry>) (var13.entrySet())) {
                        Entry var18 = var17;
                        if (StringsKt.startsWith((String) var18.getKey(), "message-v", false)
                                && ((String) var18.getKey()).compareTo("message-v" + var32) > 0) {
                            var14.put(var17.getKey(), var17.getValue());
                        }
                    }
                    var11 = MapsKt.toSortedMap(var14);
                    var12 = false;
                    for (Entry var41 : (Iterable<Entry>) (var11.entrySet())) {
                        Entry var43 = var41;
                        var50 = (String) var43.getKey();
                        String var47 = StringsKt.substringAfter(var50, "message-", var50);
                        StringBuilder var10001 =
                                new StringBuilder()
                                        .append(var1.getPrefix())
                                        .append(var47)
                                        .append(": ");
                        Object var10002 = var43.getValue();
                        var9.put(
                                var10001.append(CommonUtilKt.translateColors((String) var10002))
                                        .toString(),
                                JoinMessages.MessageType.CHANGELOG);
                    }
                    var11 = var9;
                    var12 = false;
                    for (Entry var42 : (Iterable<Entry>) (var11.entrySet())) {
                        Entry var44 = var42;
                        Bukkit.getLogger()
                                .info(
                                        var1.getPrefix()
                                                + CommonUtilKt.translateColors(
                                                        (String) var44.getKey()));
                    }
                } else {
                    var1.getLogger().info("You're running latest StrikePractice version!");
                }
            } catch (Exception var25) {
                var1.getLogger().info("Failed to fetch version and changelogs. This is harmless.");
                var25.printStackTrace();
            }
        }

        public final void scheduleCheck() {
            StrikePractice var1 = StrikePractice.getInstance();
            Bukkit.getScheduler()
                    .runTaskLaterAsynchronously(
                            (Plugin) var1,
                            () -> notifyAdmins(var1),
                            1200L * (Random.Default.nextInt(30) + 20));
        }

        private static final boolean filterPredicate(Function1 $tmp0, Object var1) {
            return (Boolean) $tmp0.invoke(var1);
        }

        private static final boolean mapPredicate(Function1 $tmp0, Object var1) {
            return (Boolean) $tmp0.invoke(var1);
        }

        private static final void notifyAdmins(StrikePractice var0) {}
    }
}
