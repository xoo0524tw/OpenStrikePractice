package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import kotlin.Lazy;
import kotlin.LazyKt;

import org.bukkit.ChatColor;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class CommonUtil {
    public static final CommonUtil.Companion Companion = new CommonUtil.Companion();
    private static final Pattern pattern = Pattern.compile("#[a-fA-F0-9]{6}");

    private static final Lazy<Boolean> hexSupportDelegate = LazyKt.lazy(() -> {
        try {
            Boolean hexSupport = StrikePractice.getInstance().getConfiguration().getBoolean("hex-support");
            Objects.requireNonNull(hexSupport,
                    "getInstance().configurat…getBoolean(\"hex-support\") must not be null");
            return hexSupport;
        } catch (Exception ignored) {
            return true;
        }
    });

    public static final String translateColors(String text) {
        return Companion.translateColors(text);
    }

    public static final String stringDisplayFunc(String text) {
        return Companion.stringDisplayFunc(text);
    }

    public static final class Companion {
        private Companion() {}

        private final boolean getHexSupport() {
            Lazy<?> hexSupportDelegate = CommonUtil.hexSupportDelegate;
            return (Boolean) hexSupportDelegate.getValue();
        }

        public final String translateColors(String message) {
            checkNotNullParameter(message, "message");
            String translated = ChatColor.translateAlternateColorCodes('&', this.hexColors(message));
            return translated;
        }

        private final String hexColors(String text) {
            if (!this.getHexSupport()) {
                return text;
            }
            String result = text;
            Matcher matcher = CommonUtil.pattern.matcher(result);
            SPDebugger.trace("translating hex colors: " + result);
            while (matcher.find()) {
                String hexColor = matcher.group();
                StringBuilder replacement = new StringBuilder("\u00a7x\u00a7");
                for (int i = 1; i < hexColor.length(); i++) {
                    if (i > 1) {
                        replacement.append('\u00a7');
                    }
                    replacement.append(hexColor.charAt(i));
                }
                result = result.replace(hexColor, replacement);
                SPDebugger.trace("hex replaced: " + hexColor + " -> " + result);
            }
            return result;
        }

        public final String stringDisplayFunc(String text) {
            if (text == null || text.contains("[display=false]") || text.contains("[display=!true]")) {
                return null;
            }
            return text.replace("[display=true]", "").replace("[display=!false]", "");
        }
    }
}
