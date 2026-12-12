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
            StrikePractice plugin = StrikePractice.getInstance();
            try {
                plugin.getLogger().info("Checking for StrikePractice updates...");
                URL url = new URL("https://toppe.dev/strikepractice/version.json?ver="
                + plugin.getDescription().getVersion());
                URLConnection urlConnection = url.openConnection();
                Intrinsics.checkNotNull(urlConnection,
                        "null cannot be cast to non-null type java.net.HttpURLConnection");
                HttpURLConnection httpURLConnection = (HttpURLConnection) urlConnection;
                httpURLConnection.setConnectTimeout(10000);
                httpURLConnection.setReadTimeout(10000);
                InputStream inputStream = httpURLConnection.getInputStream();
                InputStream responseStream = inputStream;
                Charset charset = Charsets.UTF_8;
                Reader reader = new InputStreamReader(responseStream, charset);
                int bufferSize = 8192;
                java.io.BufferedReader bufferedReader = reader instanceof BufferedReader
                        ? (BufferedReader) reader : new BufferedReader(reader, bufferSize);
                Throwable primaryFailure = null;
                String response;
                try {
                    BufferedReader responseReader = bufferedReader;
                    response = TextStreamsKt.readText(responseReader);
                } catch (Throwable failure) {
                    primaryFailure = failure;
                    throw failure;
                } finally {
                    CloseableKt.closeFinally(bufferedReader, primaryFailure);
                }
                String json = response;
                Object rawMap = new Gson().fromJson(json, CommonUtilKt.getMAP_TYPE());
                Map mapping = (Map) rawMap;
                String version = (String) mapping.get("version");
                if (version == null) {
                    throw new Exception("No 'version' in response: " + json);
                }
                String releaseVersion = version;
                String pluginVersion = plugin.getDescription().getVersion();
                if (releaseVersion.compareTo(pluginVersion) > 0) {
                    JoinMessages.Companion.getMessages().values()
                            .removeIf(it -> it == JoinMessages.MessageType.CHANGELOG);
                    Map messages = JoinMessages.Companion.getMessages();
                    Map releases = messages;
                    releases.put(plugin.getPrefix() + "You're on " + pluginVersion + " and the latest version is "
                            + releaseVersion + 46, JoinMessages.MessageType.CHANGELOG);
                    Map releaseMap = mapping;
                    boolean loopFlag = false;
                    Map changeEntries = releaseMap;
                    Map changes = new LinkedHashMap();
                    for (Entry entry : (Iterable<Entry>) (changeEntries.entrySet())) {
                        Entry otherEntry = entry;
                        if (StringsKt.startsWith((String) otherEntry.getKey(), "message-v", false)
                                && ((String) otherEntry.getKey()).compareTo("message-v" + pluginVersion) > 0) {
                            changes.put(entry.getKey(), entry.getValue());
                        }
                    }
                    releaseMap = MapsKt.toSortedMap(changes);
                    loopFlag = false;
                    for (Entry entry : (Iterable<Entry>) (releaseMap.entrySet())) {
                        Entry otherEntry = entry;
                        version = (String) otherEntry.getKey();
                        String versionText = StringsKt.substringAfter(version, "message-", version);
                        StringBuilder builder = new StringBuilder().append(plugin.getPrefix())
                                .append(versionText).append(": ");
                        Object entryValue = otherEntry.getValue();
                        releases.put(builder.append(CommonUtilKt.translateColors((String) entryValue)).toString(),
                                JoinMessages.MessageType.CHANGELOG);
                    }
                    releaseMap = releases;
                    loopFlag = false;
                    for (Entry entry : (Iterable<Entry>) (releaseMap.entrySet())) {
                        Entry otherEntry = entry;
                        Bukkit.getLogger().info(plugin.getPrefix()
                                + CommonUtilKt.translateColors((String) otherEntry.getKey()));
                    }
                } else {
                    plugin.getLogger().info("You're running latest StrikePractice version!");
                }
            } catch (Exception failure) {
                plugin.getLogger().info("Failed to fetch version and changelogs. This is harmless.");
                failure.printStackTrace();
            }
        }

        public final void scheduleCheck() {
            StrikePractice plugin = StrikePractice.getInstance();
            Bukkit.getScheduler().runTaskLaterAsynchronously((Plugin) plugin,
                    () -> notifyAdmins(plugin), 1200L * (Random.Default.nextInt(30) + 20));
        }

        private static final boolean filterPredicate(Function1 $tmp0, Object argument) {
            return (Boolean) $tmp0.invoke(argument);
        }

        private static final boolean mapPredicate(Function1 $tmp0, Object argument) {
            return (Boolean) $tmp0.invoke(argument);
        }

        private static final void notifyAdmins(StrikePractice plugin) {}
    }
}
