package ga.strikepractice.utils;

import org.bukkit.Location;

public final class KotlinExtensionsKt {
    public static final String toReadableLocation(Location var0) {
        return new SerializableLocation(var0).toReadableString();
    }
}
