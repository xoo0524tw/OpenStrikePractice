package ga.strikepractice.utils;

/** Preserve checked failures crossing callbacks whose JVM signatures declare no throws clause. */
public final class CheckedFailure {
    private CheckedFailure() {}

    @SuppressWarnings("unchecked")
    public static <T extends Throwable> RuntimeException propagate(Exception failure) throws T {
        throw (T) failure;
    }

    /** Add {@code secondary} as suppressed unless it is the primary failure itself. */
    public static void suppress(Throwable primary, Throwable secondary) {
        if (secondary != null && secondary != primary) {
            primary.addSuppressed(secondary);
        }
    }

    /**
     * Close {@code resource}, folding any close failure into {@code primary} the way
     * try-with-resources would, except that an identical exception instance is not
     * self-suppressed. Returns the failure to propagate, or null if there is none.
     */
    public static Throwable close(Throwable primary, AutoCloseable resource) {
        if (resource == null) {
            return primary;
        }
        try {
            resource.close();
        } catch (Throwable failure) {
            if (primary == null) {
                return failure;
            }
            suppress(primary, failure);
        }
        return primary;
    }
}
