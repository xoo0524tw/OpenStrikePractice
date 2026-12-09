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
                InputStream var1 = this.getClass().getResourceAsStream("/dev.key");
                BufferedReader var2 = new BufferedReader(new InputStreamReader(var1));
                return var2.readLine();
            } catch (Exception var3) {
                return "none";
            }
        }
    }
}
