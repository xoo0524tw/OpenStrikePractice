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
            SPDebugger.Companion companion = SPDebugger.Companion;
            int responseCode = 0;
            SPDebugger.debug("sending http post to " + url + " with json string " + json);
            URLConnection urlConnection = new URL(url).openConnection();
            Intrinsics.checkNotNull(urlConnection,
                    "null cannot be cast to non-null type java.net.HttpURLConnection");
            HttpURLConnection httpURLConnection = (HttpURLConnection) urlConnection;
            HttpURLConnection httpConnection = httpURLConnection;
            HttpURLConnection activeConnection = httpConnection;
            activeConnection.setDoInput(true);
            activeConnection.setDoOutput(true);
            activeConnection.setRequestMethod("POST");
            activeConnection.setReadTimeout(10000);
            activeConnection.setRequestProperty("Content-Type", "application/json");
            activeConnection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11");
            activeConnection.connect();
            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(httpURLConnection.getOutputStream());
            Throwable primaryFailure = null;
            try {
                OutputStreamWriter requestWriter = outputStreamWriter;
                requestWriter.write(json);
                requestWriter.flush();
                Unit instance = Unit.INSTANCE;
            } catch (Throwable failure) {
                primaryFailure = failure;
                throw failure;
            } finally {
                CloseableKt.closeFinally(outputStreamWriter, primaryFailure);
            }
            responseCode = httpURLConnection.getResponseCode();
            InputStream inputStream = httpURLConnection.getErrorStream();
            if (inputStream == null) {
                inputStream = httpURLConnection.getInputStream();
            }
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder builder = new StringBuilder();
            String line = null;
            while (true) {
                String responseText = bufferedReader.readLine();
                String currentLine = responseText;
                line = currentLine;
                if (responseText == null) {
                    bufferedReader.close();
                    String response = builder.toString();
                    responseText = response;
                    SPDebugger.debug("go response " + responseText + " from "
                            + url + " (status=" + responseCode + 41);
                    return new IntRange(200, 299).contains(responseCode) ? responseText : null;
                }
                builder.append(line);
            }
        } catch (Exception failure) {
            failure.printStackTrace();
            return null;
        }
    }
}
