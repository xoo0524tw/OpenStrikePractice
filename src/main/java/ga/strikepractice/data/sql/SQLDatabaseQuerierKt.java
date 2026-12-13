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
        try (Connection connection = mySQL.getConnection()) {
            return block.invoke(connection);
        } catch (SQLException failure) {
            throw CheckedFailure.propagate(failure);
        }
    }
}
