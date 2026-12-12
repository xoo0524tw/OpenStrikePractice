package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import org.bukkit.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CommonUtil {
    public static final CommonUtil.Companion Companion = new CommonUtil.Companion();
    private static final Pattern pattern = Pattern.compile("#[a-fA-F0-9]{6}");

    private static final Lazy<Boolean> hexSupportDelegate = LazyKt.lazy(() -> {
        try {
            Boolean hexSupport = StrikePractice.getInstance().getConfiguration().getBoolean("hex-support");
            Intrinsics.checkNotNullExpressionValue(hexSupport,
                    "getInstance().configurat…getBoolean(\"hex-support\")");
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
            Lazy hexSupportDelegate = CommonUtil.hexSupportDelegate;
            return (Boolean) hexSupportDelegate.getValue();
        }

        public final String translateColors(String message) {
            String translated = ChatColor.translateAlternateColorCodes('&', this.hexColors(message));
            return translated;
        }

        private final String hexColors(String text) {
            if (!this.getHexSupport()) {
                return text;
            }
            String result = null;
            result = text;
            Matcher matcher = CommonUtil.pattern.matcher(result);
            SPDebugger.trace("translating hex colors: " + result);
            while (matcher.find()) {
                String hexColor = matcher.group();
                char[] chars = hexColor.toCharArray();
                result = StringsKt.replace(result, hexColor, CollectionsKt.joinToString(
                        ArraysKt.drop(chars, 1), "§", "§x§", "", -1, "...", null), false);
                SPDebugger.trace("hex replaced: " + hexColor + " -> " + result);
            }
            return result;
        }

        public final String stringDisplayFunc(String text) {
            return text == null ? null : (!StringsKt.contains(text, "[display=false]", false)
                    && !StringsKt.contains(text, "[display=!true]", false) ? StringsKt.replace(
                    StringsKt.replace(text, "[display=true]", "", false), "[display=!false]", "", false) : null);
        }
    }
}
