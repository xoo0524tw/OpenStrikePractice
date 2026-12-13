package ga.strikepractice.data.sql;

import ga.strikepractice.utils.CheckedFailure;

import kotlin.jvm.functions.Function1;

import java.sql.Connection;
import java.sql.SQLException;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class SQLDatabaseQuerierKt {
    public static final <T> T withConnection(MySQL mySQL, Function1<? super Connection, ? extends T> block) {
        checkNotNullParameter(mySQL, "<this>");
        checkNotNullParameter(block, "block");
        Connection connection = null;
        T result = null;
        Throwable failure = null;
        try {
            connection = mySQL.getConnection();
            result = block.invoke(connection);
        } catch (Throwable throwable) {
            failure = throwable;
        }
        failure = CheckedFailure.close(failure, connection);
        if (failure instanceof SQLException) {
            throw CheckedFailure.propagate((SQLException) failure);
        }
        if (failure instanceof RuntimeException) {
            throw (RuntimeException) failure;
        }
        if (failure instanceof Error) {
            throw (Error) failure;
        }
        return result;
    }
}
