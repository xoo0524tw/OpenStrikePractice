package ga.strikepractice.utils;

/** Preserve checked failures crossing callbacks whose JVM signatures declare no throws clause. */
public final class CheckedFailure {
    private CheckedFailure() {}

    @SuppressWarnings("unchecked")
    public static <T extends Throwable> RuntimeException propagate(Exception failure) throws T {
        throw (T) failure;
    }
}
