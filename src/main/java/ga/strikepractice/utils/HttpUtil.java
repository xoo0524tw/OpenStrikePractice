package ga.strikepractice.utils;

import kotlin.Unit;
import kotlin.io.CloseableKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.IntRange;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;

public final class HttpUtil {
    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11";

    public static final String postJson(String url, String json) {
        try {
            SPDebugger.Companion var2 = SPDebugger.Companion;
            int var3 = 0;
            SPDebugger.debug("sending http post to " + url + " with json string " + json);
            URLConnection var38 = new URL(url).openConnection();
            Intrinsics.checkNotNull(
                    var38, "null cannot be cast to non-null type java.net.HttpURLConnection");
            HttpURLConnection var20 = (HttpURLConnection) var38;
            HttpURLConnection var21 = var20;
            HttpURLConnection var24 = var21;
            var24.setDoInput(true);
            var24.setDoOutput(true);
            var24.setRequestMethod("POST");
            var24.setReadTimeout(10000);
            var24.setRequestProperty("Content-Type", "application/json");
            var24.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            var24.connect();
            OutputStreamWriter var22 = new OutputStreamWriter(var20.getOutputStream());
            Throwable var25 = null;
            try {
                OutputStreamWriter var27 = var22;
                var27.write(json);
                var27.flush();
                Unit var28 = Unit.INSTANCE;
            } catch (Throwable var17) {
                var25 = var17;
                throw var17;
            } finally {
                CloseableKt.closeFinally(var22, var25);
            }
            var3 = var20.getResponseCode();
            InputStream var10004 = var20.getErrorStream();
            if (var10004 == null) {
                var10004 = var20.getInputStream();
            }
            BufferedReader var26 = new BufferedReader(new InputStreamReader(var10004));
            StringBuilder var29 = new StringBuilder();
            String var30 = null;
            while (true) {
                String var7 = var26.readLine();
                String var8 = var7;
                var30 = var8;
                if (var7 == null) {
                    var26.close();
                    String var40 = var29.toString();
                    var7 = var40;
                    SPDebugger.debug(
                            "go response " + var7 + " from " + url + " (status=" + var3 + 41);
                    return new IntRange(200, 299).contains(var3) ? var7 : null;
                }
                var29.append(var30);
            }
        } catch (Exception var19) {
            var19.printStackTrace();
            return null;
        }
    }
}
