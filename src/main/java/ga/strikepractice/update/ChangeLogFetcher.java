package ga.strikepractice.update;

import com.google.gson.Gson;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CommonUtilKt;

import kotlin.io.CloseableKt;
import kotlin.io.TextStreamsKt;
import kotlin.jvm.functions.Function1;
import kotlin.random.Random;
import kotlin.text.Charsets;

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
import java.util.Map.Entry;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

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
                Objects.requireNonNull(urlConnection,
                        "null cannot be cast to non-null type java.net.HttpURLConnection");
                HttpURLConnection httpURLConnection = (HttpURLConnection) urlConnection;
                httpURLConnection.setConnectTimeout(10000);
                httpURLConnection.setReadTimeout(10000);
                InputStream inputStream = httpURLConnection.getInputStream();
                Charset charset = Charsets.UTF_8;
                Reader reader = new InputStreamReader(inputStream, charset);
                int bufferSize = 8192;
                java.io.BufferedReader bufferedReader = reader instanceof BufferedReader
                        ? (BufferedReader) reader : new BufferedReader(reader, bufferSize);
                Throwable primaryFailure = null;
                String response;
                try {
                    response = TextStreamsKt.readText(bufferedReader);
                } catch (Throwable failure) {
                    primaryFailure = failure;
                    throw failure;
                } finally {
                    CloseableKt.closeFinally(bufferedReader, primaryFailure);
                }
                String json = response;
                Object parsedResponse = new Gson().fromJson(json, CommonUtilKt.getMAP_TYPE());
                Map<?, ?> releaseData = (Map<?, ?>) parsedResponse;
                String version = (String) releaseData.get("version");
                if (version == null) {
                    throw new Exception("No 'version' in response: " + json);
                }
                String releaseVersion = version;
                String pluginVersion = plugin.getDescription().getVersion();
                if (releaseVersion.compareTo(pluginVersion) > 0) {
                    JoinMessages.Companion.getMessages().values().removeIf(messageType -> {
                        checkNotNullParameter(messageType, "it");
                        return messageType == JoinMessages.MessageType.CHANGELOG;
                    });
                    Map<String, JoinMessages.MessageType> messages = JoinMessages.Companion.getMessages();
                    messages.put(plugin.getPrefix() + "You're on " + pluginVersion + " and the latest version is "
                            + releaseVersion + '.', JoinMessages.MessageType.CHANGELOG);
                    Map<String, Object> changes = new LinkedHashMap<>();
                    for (Entry<?, ?> entry : releaseData.entrySet()) {
                        if (((String) entry.getKey()).startsWith("message-v")
                                && ((String) entry.getKey()).compareTo("message-v" + pluginVersion) > 0) {
                            changes.put((String) entry.getKey(), entry.getValue());
                        }
                    }
                    Map<String, Object> releaseMap = new TreeMap<>(changes);
                    for (Entry<String, Object> entry : releaseMap.entrySet()) {
                        version = entry.getKey();
                        String versionText = version.substring("message-".length());
                        StringBuilder builder = new StringBuilder().append(plugin.getPrefix())
                                .append(versionText).append(": ");
                        Object changeText = entry.getValue();
                        messages.put(builder.append(CommonUtilKt.translateColors((String) changeText)).toString(),
                                JoinMessages.MessageType.CHANGELOG);
                    }
                    for (Entry<String, JoinMessages.MessageType> entry : messages.entrySet()) {
                        Bukkit.getLogger().info(plugin.getPrefix()
                                + CommonUtilKt.translateColors(entry.getKey()));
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

        private static final boolean filterPredicate(Function1 callback, Object argument) {
            checkNotNullParameter(callback, "$tmp0");
            return (Boolean) callback.invoke(argument);
        }

        private static final boolean mapPredicate(Function1 callback, Object argument) {
            checkNotNullParameter(callback, "$tmp0");
            return (Boolean) callback.invoke(argument);
        }

        private static final void notifyAdmins(StrikePractice plugin) {}
    }
}
