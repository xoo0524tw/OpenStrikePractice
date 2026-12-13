package ga.strikepractice;

import ga.strikepractice.menu.api.Menu;
import ga.strikepractice.menu.api.MenuSize;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.menu.api.actions.BackAction;
import ga.strikepractice.menu.api.actions.ChatAction;
import ga.strikepractice.menu.api.actions.CloseAction;
import ga.strikepractice.menu.api.actions.CommandAction;
import ga.strikepractice.menu.api.actions.ConsoleAction;
import ga.strikepractice.menu.api.actions.LanguageAction;
import ga.strikepractice.menu.api.actions.MessageAction;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;

public class MenuActionTest {
    private final Player player = mock(Player.class);

    private Menu createMenu() {
        StrikePractice plugin = mock(StrikePractice.class);
        try (MockedStatic<StrikePractice> instance = mockStatic(StrikePractice.class)) {
            instance.when(StrikePractice::getInstance).thenReturn(plugin);
            return mock(Menu.class, withSettings().useConstructor(player, MenuSize.parse("ONE_ROW"), "Test")
                    .defaultAnswer(CALLS_REAL_METHODS));
        }
    }

    @Test
    public void resolvesOnlyKnownCaseSensitiveActions() {
        Menu menu = createMenu();
        assertEquals(LanguageAction.class, menu.deserializeAction("LANGUAGE", "key").getClass());
        assertEquals(BackAction.class, menu.deserializeAction("BACK", "").getClass());
        assertEquals(ChatAction.class, menu.deserializeAction("CHAT", "text").getClass());
        assertEquals(CloseAction.class, menu.deserializeAction("CLOSE", "").getClass());
        assertEquals(CommandAction.class, menu.deserializeAction("COMMAND", "cmd").getClass());
        assertEquals(ConsoleAction.class, menu.deserializeAction("CONSOLE", "cmd").getClass());
        assertEquals(MessageAction.class, menu.deserializeAction("MESSAGE", "text").getClass());
        assertNull(menu.deserializeAction("chat", "text"));
        assertEquals("BACK".hashCode(), "BAD,".hashCode());
        assertNull(menu.deserializeAction("BAD,", ""));
    }

    @Test
    public void keepsOriginalClickFilterAfterCallerChangesArray() {
        Menu menu = createMenu();
        ClickType[] clicks = {ClickType.LEFT};
        StrikeAction action = menu.deserializeAction("CLOSE", "", clicks);
        clicks[0] = ClickType.RIGHT;
        action.execute(ClickType.RIGHT);
        verify(player, never()).closeInventory();
        action.execute(ClickType.LEFT);
        verify(player).closeInventory();
    }
}
