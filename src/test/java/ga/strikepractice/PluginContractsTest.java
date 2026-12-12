package ga.strikepractice;

import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.ArenasFilter;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerierKt;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.menu.api.Menu;
import ga.strikepractice.menu.api.TextResolver;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.EnumSet;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PluginContractsTest {
    @Test
    public void hostWildcardDoesNotGrantQueueBypass() {
        CommandSender sender = mock(CommandSender.class);
        when(sender.hasPermission("strikepractice.hostevent.*")).thenReturn(true);
        assertTrue(PermissionsManager.hasPermission(sender, Permission.HOSTEVENT_SUMO));
        assertFalse(PermissionsManager.hasPermission(sender, Permission.QUEUE_BYPASS));
        when(sender.hasPermission("strikepractice.admin")).thenReturn(true);
        assertTrue(PermissionsManager.hasPermission(sender, Permission.QUEUE_BYPASS));
    }

    @Test
    public void arenaNameMismatchStopsBeforeKitChecks() {
        Arena arena = mock(Arena.class);
        when(arena.getName()).thenReturn("desert-1");
        when(arena.getOriginalName()).thenReturn("desert");
        ArenasFilter filter = ArenasFilter.builder().withName("forest").buildFilter();
        assertFalse(filter.matches(arena, true));
        verify(arena, never()).getKits();
    }

    @Test
    public void queueRequiresEligibleTypeAndIcon() {
        QueueManager.Companion queues = mock(QueueManager.Companion.class, CALLS_REAL_METHODS);
        BattleKit kit = mock(BattleKit.class);
        when(kit.getKitTypes()).thenReturn(EnumSet.of(BattleKitType.QUEUE));
        assertFalse(queues.isQueueKit(kit));
        ItemStack icon = mock(ItemStack.class);
        when(kit.getIcon()).thenReturn(icon);
        for (BattleKitType type : BattleKitType.values()) {
            when(kit.getKitTypes()).thenReturn(EnumSet.of(type));
            boolean allowed = type == BattleKitType.ANY || type == BattleKitType.QUEUE
                    || type == BattleKitType.PREMIUM_QUEUE;
            assertEquals(type.name(), allowed, queues.isQueueKit(kit));
        }
    }

    @Test
    public void kitPlaceholdersUseClosingAngleBrackets() {
        BattleKit kit = mock(BattleKit.class);
        when(kit.getName()).thenReturn("classic");
        when(kit.getFancyName()).thenReturn("Classic");
        TextResolver resolver = mock(Menu.class, CALLS_REAL_METHODS).kitResolver(kit);
        assertEquals("<in_queue_count_classic>", resolver.resolve("<kit_in_queue>"));
        assertEquals("<in_fight_count_classic>", resolver.resolve("<kit_in_fight>"));
        assertEquals("<top_elo_classic10>", resolver.resolve("<kit_top10_elo>"));
        assertEquals("<top_wins_classic1>", resolver.resolve("<kit_top1_wins>"));
    }

    @Test
    public void itemSerializationUsesSlashSeparators() {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.STONE);
        when(item.getDurability()).thenReturn((short) 3);
        when(item.getAmount()).thenReturn(17);
        assertEquals("STONE/3/17", ItemStackUtil.serializeItem(item));
    }

    @Test
    public void connectionIsOpenInCallbackAndClosedOnceAfterwards() throws SQLException {
        MySQL database = mock(MySQL.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        String value = SQLDatabaseQuerierKt.withConnection(database, active -> {
            assertSame(connection, active);
            verifyNoInteractions(active);
            return "result";
        });
        assertEquals("result", value);
        verify(connection).close();
    }

    @Test
    public void closeFailureIsSuppressedOnOriginalFailure() throws SQLException {
        MySQL database = mock(MySQL.class);
        Connection connection = mock(Connection.class);
        when(database.getConnection()).thenReturn(connection);
        SQLException closeFailure = new SQLException("close");
        doThrow(closeFailure).when(connection).close();
        RuntimeException primary = new IllegalStateException("query");
        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> SQLDatabaseQuerierKt.withConnection(database, active -> { throw primary; }));
        assertSame(primary, thrown);
        assertArrayEquals(new Throwable[] {closeFailure}, thrown.getSuppressed());
        verify(connection).close();
    }
}
