package ga.strikepractice;

import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.data.sql.SQLDatabaseQuerier;
import ga.strikepractice.data.sql.SQLDatabaseQuerierKt;

import org.junit.Test;
import org.mockito.InOrder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SqlCloseOrderTest {
    private final StrikePractice plugin = mock(StrikePractice.class);
    private final Connection connection = mock(Connection.class);
    private final PreparedStatement statement = mock(PreparedStatement.class);
    private final ResultSet rows = mock(ResultSet.class);
    private final SQLDatabaseQuerier queries;

    public SqlCloseOrderTest() throws SQLException {
        plugin.mySQL = mock(MySQL.class);
        when(plugin.mySQL.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);
        queries = new SQLDatabaseQuerier(plugin);
    }

    private SQLException countFailure() throws SQLException {
        SQLException caught = assertThrows(SQLException.class,
                () -> queries.countWins(UUID.randomUUID(), null));
        InOrder order = inOrder(connection, statement, rows);
        order.verify(rows).next();
        order.verify(rows).close();
        order.verify(statement).close();
        order.verify(connection).close();
        return caught;
    }

    @Test
    public void keepsReadFailureWhenAllResourcesThrowTheSameInstance() throws SQLException {
        SQLException failure = new SQLException("shared");
        when(rows.next()).thenThrow(failure);
        doThrow(failure).when(rows).close();
        doThrow(failure).when(statement).close();
        doThrow(failure).when(connection).close();
        assertSame(failure, countFailure());
        assertEquals(0, failure.getSuppressed().length);
    }

    @Test
    public void closesInReverseOrderAndSuppressesDistinctFailures() throws SQLException {
        SQLException read = new SQLException("read");
        SQLException cursor = new SQLException("cursor");
        SQLException query = new SQLException("query");
        SQLException database = new SQLException("database");
        when(rows.next()).thenThrow(read);
        doThrow(cursor).when(rows).close();
        doThrow(query).when(statement).close();
        doThrow(database).when(connection).close();
        assertSame(read, countFailure());
        assertArrayEquals(new Throwable[] {cursor, query, database}, read.getSuppressed());
    }

    @Test
    public void firstCloseFailureWinsAfterSuccessfulRead() throws SQLException {
        SQLException first = new SQLException("cursor");
        SQLException last = new SQLException("database");
        when(rows.next()).thenReturn(false);
        doThrow(first).when(rows).close();
        doThrow(first).when(statement).close();
        doThrow(last).when(connection).close();
        assertSame(first, countFailure());
        assertArrayEquals(new Throwable[] {last}, first.getSuppressed());
    }

    @Test
    public void handlesIdenticalUncheckedFailuresInConnectionCallback() throws SQLException {
        RuntimeException failure = new IllegalStateException("shared");
        doThrow(failure).when(connection).close();
        RuntimeException caught = assertThrows(RuntimeException.class,
                () -> SQLDatabaseQuerierKt.withConnection(plugin.mySQL, conn -> {
                    throw failure;
                }));
        assertSame(failure, caught);
        assertEquals(0, caught.getSuppressed().length);
        verify(connection).close();
    }
}
