package ga.strikepractice.utils;

@FunctionalInterface
public interface Callback<V> {
    void run(V mappedValue);
}
