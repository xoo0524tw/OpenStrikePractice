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
    private static final LegacyComponentSerializer LEGACY_SERIALIZER = BukkitComponentSerializer.legacy();

    public static Component deserialize(String text, TagResolver... resolver) {
        return MINI_MESSAGE.deserialize(text, resolver);
    }

    public static Component parse(String text, TagResolver... resolver) {
        String translated = CommonUtil.translateColors(text);
        String miniMessage = legacyToMiniMessage(translated);
        return deserialize(miniMessage, resolver);
    }

    public static String legacyToMiniMessage(String text) {
        StringBuilder builder = new StringBuilder(text.length() * 2);
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == 167 && index + 1 < text.length()) {
                int i = Character.toLowerCase(text.charAt(++index));
                if (i == 120 && index + 12 < text.length()) {
                    StringBuilder hexDigits = new StringBuilder(6);
                    boolean valid = true;
                    for (int j = 0; j < 6; j++) {
                        if (text.charAt(index + 1) != 167) {
                            valid = false;
                            break;
                        }
                        hexDigits.append(text.charAt(index + 2));
                        index += 2;
                    }
                    if (valid) {
                        builder.append("<#").append(hexDigits).append(">");
                        continue;
                    }
                }
                String tag = i < 128 ? LEGACY_TAGS[i] : null;
                if (tag != null) {
                    builder.append(tag);
                    continue;
                }
            }
            builder.append(character);
        }
        return builder.toString();
    }

    public static String toLegacy(Component component) {
        return LEGACY_SERIALIZER.serialize(component);
    }

    public static void sendTitle(Audience audience, Component title, Component subtitle) {
        Title renderedTitle = Title.title(title, subtitle, Title.DEFAULT_TIMES);
        audience.showTitle(renderedTitle);
    }

    public static void sendTitle(Audience audience, Component title, Component subtitle,
            int fadeIn, int stay, int fadeOut) {
        Title renderedTitle = Title.title(title, subtitle, Times.times(Ticks.duration(fadeIn),
                Ticks.duration(stay), Ticks.duration(fadeOut)));
        audience.showTitle(renderedTitle);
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
