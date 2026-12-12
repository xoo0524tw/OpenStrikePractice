package ga.strikepractice.utils;

import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.update.SpigotChecker;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public final class LdIdentifier {
    public static final LdIdentifier instance = new LdIdentifier();
    private static final char CHAR_SLASH_1 = '/';
    private static final char CHAR_T_1 = 't';
    private static final char CHAR_R = 'r';
    private static final char CHAR_P_1 = 'p';
    private static final char CHAR_E_1 = 'e';
    private static final char CHAR_S_1 = 's';
    private static final char CHAR_SLASH_2 = '/';
    private static final char CHAR_V_1 = 'v';
    private static final char CHAR_D_1 = 'd';
    private static final char CHAR_H = 'h';
    private static final char CHAR_S_2 = 's';
    private static final char CHAR_E_2 = 'e';
    private static final char CHAR_SLASH_3 = '/';
    private static final char CHAR_K = 'k';
    private static final char CHAR_T_2 = 't';
    private static final char CHAR_P_2 = 'p';
    private static final char CHAR_T_3 = 't';
    private static final char CHAR_D_2 = 'd';
    private static final char CHAR_I = 'i';
    private static final char CHAR_DOT_1 = '.';
    private static final char CHAR_DOT_2 = '.';
    private static final char CHAR_E_3 = 'e';
    private static final char CHAR_COLON = ':';
    private static final char CHAR_E_4 = 'e';
    private static final char CHAR_V_2 = 'v';
    private static final char CHAR_O = 'o';
    private static final char CHAR_T_4 = 't';
    private static final char CHAR_P_3 = 'p';

    private LdIdentifier() {}

    public static final boolean isFlagged() {
        return false;
    }

    private static final void noop() {}

    private static final class IdentifierEntry {
        @SerializedName("dev")
        private final String dev;

        @SerializedName("spigot")
        private final String spigot = "787878";

        @SerializedName("nonce")
        private final String nonce = SpigotChecker.NONCE;

        @SerializedName("ver")
        private final String version = StrikePractice.getInstance().getDescription().getVersion();

        @SerializedName("fid")
        private final String fid = "9379992787878";

        public IdentifierEntry() {
            this.dev = this.readDevKey();
        }

        public final String getFid() {
            return this.fid;
        }

        private final String readDevKey() {
            try {
                InputStream inputStream = this.getClass().getResourceAsStream("/dev.key");
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
                String line = bufferedReader.readLine();
                return line;
            } catch (Exception ignored) {
                return "none";
            }
        }
    }
}
