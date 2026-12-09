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

    private static final Lazy<Boolean> hexSupportDelegate =
            LazyKt.lazy(
                    () -> {
                        try {
                            Boolean var10000 =
                                    StrikePractice.getInstance()
                                            .getConfiguration()
                                            .getBoolean("hex-support");
                            Intrinsics.checkNotNullExpressionValue(
                                    var10000,
                                    "getInstance().configurat…getBoolean(\"hex-support\")");
                            return var10000;
                        } catch (Exception var2) {
                            return true;
                        }
                    });

    public static final String translateColors(String var0) {
        return Companion.translateColors(var0);
    }

    public static final String stringDisplayFunc(String var0) {
        return Companion.stringDisplayFunc(var0);
    }

    public static final class Companion {
        private Companion() {}

        private final boolean getHexSupport() {
            Lazy var1 = CommonUtil.hexSupportDelegate;
            return (Boolean) var1.getValue();
        }

        public final String translateColors(String message) {
            String var10000 = ChatColor.translateAlternateColorCodes('&', this.hexColors(message));
            return var10000;
        }

        private final String hexColors(String var1) {
            if (!this.getHexSupport()) {
                return var1;
            }
            String var2 = null;
            var2 = var1;
            Matcher var3 = CommonUtil.pattern.matcher(var2);
            SPDebugger.trace("translating hex colors: " + var2);
            while (var3.find()) {
                String var12 = var3.group();
                char[] var10002 = var12.toCharArray();
                var2 =
                        StringsKt.replace(
                                var2,
                                var12,
                                CollectionsKt.joinToString(
                                        ArraysKt.drop(var10002, 1),
                                        "§",
                                        "§x§",
                                        "",
                                        -1,
                                        "...",
                                        null),
                                false);
                SPDebugger.trace("hex replaced: " + var12 + " -> " + var2);
            }
            return var2;
        }

        public final String stringDisplayFunc(String var1) {
            return var1 == null
                    ? null
                    : (!StringsKt.contains(var1, "[display=false]", false)
                                    && !StringsKt.contains(var1, "[display=!true]", false)
                            ? StringsKt.replace(
                                    StringsKt.replace(var1, "[display=true]", "", false),
                                    "[display=!false]",
                                    "",
                                    false)
                            : null);
        }
    }
}
