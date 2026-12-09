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

    public Explosion(float var1, boolean var2) {
        this.radius = var1;
        this.fire = var2;
    }

    public static Explosion deserialize(Map<String, Object> var0) {
        float var1 = ((Number) var0.get("radius")).floatValue();
        boolean var2 = (Boolean) var0.get("fire");
        return new Explosion(var1, var2);
    }

    public void explode(Location var1) {
        var1.getWorld().createExplosion(var1, this.radius, this.fire);
    }

    @Override
    public String toString() {
        return "radius: " + this.radius + ", fire: " + this.fire;
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("radius", this.radius);
        var1.put("fire", this.fire);
        return var1;
    }

    public float getRadius() {
        return this.radius;
    }

    public boolean isFire() {
        return this.fire;
    }
}
