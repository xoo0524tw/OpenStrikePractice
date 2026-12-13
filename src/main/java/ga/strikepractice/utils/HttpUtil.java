package ga.strikepractice.utils;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.Objects;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class HttpUtil {
    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 (KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11";

    public static final String postJson(String url, String json) {
        checkNotNullParameter(url, "url");
        checkNotNullParameter(json, "json");
        try {
            int responseCode = 0;
            SPDebugger.Companion.debug("sending http post to " + url + " with json string " + json);
            URLConnection urlConnection = new URL(url).openConnection();
            Objects.requireNonNull(urlConnection,
                    "null cannot be cast to non-null type java.net.HttpURLConnection");
            HttpURLConnection httpURLConnection = (HttpURLConnection) urlConnection;
            httpURLConnection.setDoInput(true);
            httpURLConnection.setDoOutput(true);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setReadTimeout(10000);
            httpURLConnection.setRequestProperty("Content-Type", "application/json");
            httpURLConnection.setRequestProperty("User-Agent", USER_AGENT);
            httpURLConnection.connect();
            try (OutputStreamWriter outputStreamWriter = new OutputStreamWriter(httpURLConnection.getOutputStream())) {
                outputStreamWriter.write(json);
                outputStreamWriter.flush();
            }
            responseCode = httpURLConnection.getResponseCode();
            InputStream inputStream = httpURLConnection.getErrorStream();
            if (inputStream == null) {
                inputStream = httpURLConnection.getInputStream();
            }
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                builder.append(line);
            }
            bufferedReader.close();
            String response = builder.toString();
            SPDebugger.debug("go response " + response + " from " + url + " (status=" + responseCode + ')');
            return responseCode >= 200 && responseCode < 300 ? response : null;
        } catch (Exception failure) {
            failure.printStackTrace();
            return null;
        }
    }
}
