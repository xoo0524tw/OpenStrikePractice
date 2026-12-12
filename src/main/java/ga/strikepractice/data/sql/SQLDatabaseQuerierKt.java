package ga.strikepractice.data.sql;

import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.functions.Function1;

import java.sql.Connection;

public final class SQLDatabaseQuerierKt {
    public static final <T> T withConnection(MySQL mySQL, Function1<? super Connection, ? extends T> block) {
        java.sql.Connection connection = mySQL.getConnection();
        Throwable primaryFailure = null;
        try {
            Connection activeConnection = (Connection) connection;
            return (T) block.invoke(activeConnection);
        } catch (Throwable failure) {
            primaryFailure = failure;
            throw failure;
        } finally {
            AutoCloseableKt.closeFinally(connection, primaryFailure);
        }
    }
}
