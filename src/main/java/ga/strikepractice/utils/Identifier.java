package ga.strikepractice.utils;

import com.google.gson.annotations.SerializedName;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class Identifier {
    public static boolean check() {
        return false;
    }

    private static class LicenseInfo {
        @SerializedName("dev")
        private final String dev;

        @SerializedName("spigot")
        private final String spigot = "787878";

        @SerializedName("nonce")
        private final String nonce = "9379992";

        public LicenseInfo() {
            this.dev = this.readDevKey();
        }

        private String readDevKey() {
            try {
                InputStream inputStream = this.getClass().getResourceAsStream("/dev.key");
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
                return bufferedReader.readLine();
            } catch (Exception ignored) {
                return "none";
            }
        }
    }
}
