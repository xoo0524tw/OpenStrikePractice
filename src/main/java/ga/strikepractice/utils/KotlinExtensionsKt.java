package ga.strikepractice.utils;

import org.bukkit.Location;

public final class KotlinExtensionsKt {
    public static final String toReadableLocation(Location location) {
        return new SerializableLocation(location).toReadableString();
    }
}
