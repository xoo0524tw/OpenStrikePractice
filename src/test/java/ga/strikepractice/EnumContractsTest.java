package ga.strikepractice;

import ga.strikepractice.bot.PathfinderType;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEventType;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.packetlistener.PacketType;
import ga.strikepractice.permissions.Permission;

import org.junit.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.Assert.*;

public class EnumContractsTest {
    private String menuSize(String name) throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/" + name)) {
            assertNotNull(name, input);
            // Bukkit registers ItemMeta only during server startup. Read the scalar before item conversion.
            Map<?, ?> menu = (Map<?, ?>) new Yaml().load(new InputStreamReader(input, StandardCharsets.UTF_8));
            Map<?, ?> general = (Map<?, ?>) menu.get("general");
            return (String) general.get("rows");
        }
    }

    @Test
    public void bundledMenusResolveToTheirConfiguredRows() throws Exception {
        String[] menus = {
            "arena/arena-selector", "duel/arena-selector", "duel/kit-selector",
            "party2v2-queue", "party2v2ranked-queue", "premium-queue", "ranked-queue",
            "unranked-queue", "bot/difficulty-selector"
        };
        for (String menu : menus) {
            String size = menuSize("menus/" + menu + ".yml");
            assertEquals(menu, menu.startsWith("bot/") ? 27 : 45, MenuSize.parse(size).getSize());
        }
    }

    @Test
    public void previousMenuNamesAndNumericSizesStillWork() {
        String[] names = {"ONE_ROW", "TWO_ROWS", "THREE_ROWS", "FOUR_ROWS", "FIVE_ROWS", "SIX_ROWS"};
        for (int i = 0; i < names.length; i++) {
            MenuSize size = MenuSize.values()[i];
            assertSame(size, MenuSize.parse(names[i]));
            assertSame(size, MenuSize.parse(Integer.toString(i + 1)));
            assertSame(size, MenuSize.parse(Integer.toString(9 * (i + 1))));
        }
    }

    @Test
    public void configurationIdentifiersMatchRuntimeNames() {
        assertSame(PathfinderType.CITIZENS, PathfinderType.valueOf("CITIZENS"));
        assertEquals("KOTH", AutomaticEventType.fromString("king-of-the-hill").toString());
        assertEquals("Brackets", AutomaticEventType.fromString("1v1tournament").toString());
        assertEquals("PacketPlayInUpdateSign", PacketType.PLAY_IN_UPDATE_SIGN.getName());
        assertEquals("strikepractice.hostevent.juggernaut", Permission.valueOf("AUTOMATIC_JUGGERNUT").toString());
    }
}
