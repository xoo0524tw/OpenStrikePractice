package ga.strikepractice.utils;

import org.bukkit.Location;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class KotlinExtensionsKt {
    public static final String toReadableLocation(Location location) {
        checkNotNullParameter(location, "<this>");
        return new SerializableLocation(location).toReadableString();
    }
}
