package ga.strikepractice.utils;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitComponentSerializer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import net.kyori.adventure.util.Ticks;

public class AdventureUtil {
    private static final String[] LEGACY_TAGS = new String[128];
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_SERIALIZER =
            BukkitComponentSerializer.legacy();

    public static Component deserialize(String var0, TagResolver... var1) {
        return MINI_MESSAGE.deserialize(var0, var1);
    }

    public static Component parse(String var0, TagResolver... var1) {
        String var2 = CommonUtil.translateColors(var0);
        String var3 = legacyToMiniMessage(var2);
        return deserialize(var3, var1);
    }

    public static String legacyToMiniMessage(String var0) {
        StringBuilder var1 = new StringBuilder(var0.length() * 2);
        for (int var2 = 0; var2 < var0.length(); var2++) {
            char var3 = var0.charAt(var2);
            if (var3 == 167 && var2 + 1 < var0.length()) {
                int var4 = Character.toLowerCase(var0.charAt(++var2));
                if (var4 == 120 && var2 + 12 < var0.length()) {
                    StringBuilder var5 = new StringBuilder(6);
                    boolean var6 = true;
                    for (int var7 = 0; var7 < 6; var7++) {
                        if (var0.charAt(var2 + 1) != 167) {
                            var6 = false;
                            break;
                        }
                        var5.append(var0.charAt(var2 + 2));
                        var2 += 2;
                    }
                    if (var6) {
                        var1.append("<#").append(var5).append(">");
                        continue;
                    }
                }
                String var8 = var4 < 128 ? LEGACY_TAGS[var4] : null;
                if (var8 != null) {
                    var1.append(var8);
                    continue;
                }
            }
            var1.append(var3);
        }
        return var1.toString();
    }

    public static String toLegacy(Component var0) {
        return LEGACY_SERIALIZER.serialize(var0);
    }

    public static void sendTitle(Audience var0, Component var1, Component var2) {
        Title var3 = Title.title(var1, var2, Title.DEFAULT_TIMES);
        var0.showTitle(var3);
    }

    public static void sendTitle(
            Audience var0, Component var1, Component var2, int var3, int var4, int var5) {
        Title var6 =
                Title.title(
                        var1,
                        var2,
                        Times.times(
                                Ticks.duration(var3), Ticks.duration(var4), Ticks.duration(var5)));
        var0.showTitle(var6);
    }

    static {
        LEGACY_TAGS[48] = "<black>";
        LEGACY_TAGS[49] = "<dark_blue>";
        LEGACY_TAGS[50] = "<dark_green>";
        LEGACY_TAGS[51] = "<dark_aqua>";
        LEGACY_TAGS[52] = "<dark_red>";
        LEGACY_TAGS[53] = "<dark_purple>";
        LEGACY_TAGS[54] = "<gold>";
        LEGACY_TAGS[55] = "<gray>";
        LEGACY_TAGS[56] = "<dark_gray>";
        LEGACY_TAGS[57] = "<blue>";
        LEGACY_TAGS[97] = "<green>";
        LEGACY_TAGS[98] = "<aqua>";
        LEGACY_TAGS[99] = "<red>";
        LEGACY_TAGS[100] = "<light_purple>";
        LEGACY_TAGS[101] = "<yellow>";
        LEGACY_TAGS[102] = "<white>";
        LEGACY_TAGS[107] = "<obfuscated>";
        LEGACY_TAGS[108] = "<bold>";
        LEGACY_TAGS[109] = "<strikethrough>";
        LEGACY_TAGS[110] = "<underlined>";
        LEGACY_TAGS[111] = "<italic>";
        LEGACY_TAGS[114] = "<reset>";
    }
}
