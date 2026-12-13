package ga.strikepractice;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerier;
import ga.strikepractice.data.sql.migration.StatsMigration_v3_8_1;
import ga.strikepractice.fights.savedfights.SavedFightDatabase;

import org.junit.Test;
import org.mockito.InOrder;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

@SuppressWarnings("deprecation")
public class SqlResourceTest {
    @Test
    public void queryFailureRetainsBothCloseErrorsInOrder() throws Exception {
        MySQL database = mock(MySQL.class);
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        RuntimeException primary = new RuntimeException("query");
        SQLException statementFailure = new SQLException("statement");
        SQLException connectionFailure = new SQLException("connection");
        when(database.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.executeQuery("test")).thenThrow(primary);
        doThrow(statementFailure).when(statement).close();
        doThrow(connectionFailure).when(connection).close();
        when(database.getResult("test")).thenCallRealMethod();

        RuntimeException caught = assertThrows(RuntimeException.class, () -> database.getResult("test"));
        assertSame(primary, caught);
        assertArrayEquals(new Throwable[] {statementFailure, connectionFailure}, caught.getSuppressed());
    }

    @Test
    public void migrationChecksColumnAndLeavesConnectionOpen() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet rows = mock(ResultSet.class);
        when(connection.prepareStatement("SHOW COLUMNS FROM stats LIKE 'sumo_wins'")).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(false, true);
        Method probe = StatsMigration_v3_8_1.class.getDeclaredMethod("needsMigration", Connection.class);
        probe.setAccessible(true);
        StatsMigration_v3_8_1 migration = new StatsMigration_v3_8_1();

        assertEquals(true, probe.invoke(migration, connection));
        assertEquals(false, probe.invoke(migration, connection));
        verify(statement, times(2)).close();
        verify(connection, never()).close();
    }

    @Test
    public void savedFightReadsTheLegacyColumnOrderBeforeClosingResources() throws Exception {
        StrikePractice plugin = mock(StrikePractice.class);
        plugin.mySQL = mock(MySQL.class);
        UUID replay = UUID.randomUUID();
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet rows = mock(ResultSet.class);
        when(plugin.mySQL.getConnection()).thenReturn(connection);
        when(connection.prepareStatement("SELECT * FROM fights WHERE playback=?")).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true);
        when(rows.getString(anyString())).thenAnswer(invocation -> invocation.getArgument(0));

        String[] columns = new SavedFightDatabase(plugin).get(replay);
        assertArrayEquals(new String[] {
            "winners", "losers", "kit_info", "arena", "started", "ended", "winners_old_elos",
            "losers_old_elos", "winners_new_elos", "losers_new_elos", "inventories", "hits",
            "longest_combo", "potions_thrown", "potions_missed", "potion_accuracy"
        }, columns);
        InOrder order = inOrder(statement, rows, connection);
        for (int i = 0; i < 2; i++) {
            order.verify(statement).setString(1, replay.toString());
            order.verify(statement).executeQuery();
            order.verify(rows).close();
            order.verify(statement).close();
            order.verify(connection).close();
        }
    }

    @Test
    public void countFightsBindsKitBeforeWinnerAndUuid() throws Exception {
        StrikePractice plugin = mock(StrikePractice.class);
        plugin.mySQL = mock(MySQL.class);
        SQLDatabaseQuerier queries = new SQLDatabaseQuerier(plugin);
        UUID id = UUID.randomUUID();
        BattleKit kit = mock(BattleKit.class);
        when(kit.getName()).thenReturn("nodebuff");
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet rows = mock(ResultSet.class);
        when(plugin.mySQL.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true, false);
        when(rows.getInt(1)).thenReturn(7);

        assertEquals(7, queries.countWins(id, kit));
        verify(connection).prepareStatement(contains("WHERE kit=? AND is_winner=? AND uuid=?"));
        verify(statement).setString(1, "nodebuff");
        verify(statement).setBoolean(2, true);
        verify(statement).setString(3, id.toString());

        assertEquals(0, queries.countLosses(id, null));
        verify(connection).prepareStatement("SELECT COUNT(*) FROM fight_players WHERE is_winner=? AND uuid=?");
        verify(statement).setBoolean(1, false);
        verify(statement).setString(2, id.toString());
        verify(rows, times(2)).close();
        verify(statement, times(2)).close();
        verify(connection, times(2)).close();
    }
}
