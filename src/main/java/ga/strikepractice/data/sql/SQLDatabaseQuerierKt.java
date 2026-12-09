package ga.strikepractice.data.sql;

import kotlin.jdk7.AutoCloseableKt;
import kotlin.jvm.functions.Function1;

import java.sql.Connection;

public final class SQLDatabaseQuerierKt {

    public static final <T> T withConnection(
            MySQL var0, Function1<? super Connection, ? extends T> block) {
        java.sql.Connection var2 = var0.getConnection();
        Throwable var3 = null;
        try {
            Connection var4 = (Connection) var2;
            return (T) block.invoke(var4);
        } catch (Throwable var8) {
            var3 = var8;
            throw var8;
        } finally {
            AutoCloseableKt.closeFinally(var2, var3);
        }
    }
}
