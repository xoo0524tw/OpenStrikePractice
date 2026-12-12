package ga.strikepractice;

import ga.strikepractice.utils.CheckedFailure;

import org.junit.Test;

import java.io.IOException;
import java.sql.SQLException;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

public class CheckedFailureTest {
    @Test
    public void callbackPreservesOriginalFailureAndSuppressedCloseError() {
        SQLException query = new SQLException("query", "42000");
        IOException close = new IOException("close");
        query.addSuppressed(close);
        Runnable callback = () -> {
            throw CheckedFailure.propagate(query);
        };

        try {
            callback.run();
            fail("Expected the original database failure");
        } catch (Exception caught) {
            assertSame(query, caught);
            assertSame(close, caught.getSuppressed()[0]);
        }
    }
}
