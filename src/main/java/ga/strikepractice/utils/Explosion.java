package ga.strikepractice.utils;

import org.bukkit.Location;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;

import java.util.HashMap;
import java.util.Map;

@SerializableAs("ExplosionInfo")
public final class Explosion implements ConfigurationSerializable {
    private final float radius;
    private final boolean fire;

    public Explosion(float radius, boolean fire) {
        this.radius = radius;
        this.fire = fire;
    }

    public static Explosion deserialize(Map<String, Object> explosionData) {
        float radius = ((Number) explosionData.get("radius")).floatValue();
        boolean fire = (Boolean) explosionData.get("fire");
        return new Explosion(radius, fire);
    }

    public void explode(Location location) {
        location.getWorld().createExplosion(location, this.radius, this.fire);
    }

    @Override
    public String toString() {
        return "radius: " + this.radius + ", fire: " + this.fire;
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("radius", this.radius);
        serialized.put("fire", this.fire);
        return serialized;
    }

    public float getRadius() {
        return this.radius;
    }

    public boolean isFire() {
        return this.fire;
    }
}
