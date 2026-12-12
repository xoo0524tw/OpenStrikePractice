package ga.strikepractice.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@SerializableAs("Location")
public class SerializableLocation implements Serializable, ConfigurationSerializable {
    private static final long serialVersionUID = -3174227815222499224L;
    private final double x;
    private final double y;
    private final double z;
    private float yaw;
    private float pitch;
    private String worldName;

    public SerializableLocation(Location location) {
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
        if (location.getWorld() != null) {
            this.worldName = location.getWorld().getName();
        }
    }

    public SerializableLocation(double x, double y, double z, float yaw, float pitch, String worldName) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.worldName = worldName;
    }

    public SerializableLocation(double x, double y, double z, float yaw, float pitch) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public SerializableLocation(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public SerializableLocation(double x, double y, double z, float yaw, float pitch, World world) {
        this(x, y, z, yaw, pitch, world.getName());
    }

    public SerializableLocation(double x, double y, double z, World world) {
        this(x, y, z, 0.0F, 0.0F, world.getName());
    }

    public SerializableLocation(double x, double y, double z, String worldName) {
        this(x, y, z, 0.0F, 0.0F, worldName);
    }

    public Location toLocation() {
        World world = Bukkit.getServer().getWorld(this.worldName);
        return new Location(world, this.x, this.y, this.z, this.yaw, this.pitch);
    }

    public static SerializableLocation fromString(String serialized) {
        String[] parts = serialized.split(", ");
        double x = Double.parseDouble(parts[0]);
        double y = Double.parseDouble(parts[1]);
        double z = Double.parseDouble(parts[2]);
        if (parts.length > 5) {
            float yaw = Float.parseFloat(parts[3]);
            float pitch = Float.parseFloat(parts[4]);
            return new SerializableLocation(x, y, z, yaw, pitch, parts[5]);
        }
        if (parts.length > 4) {
            float yaw = Float.parseFloat(parts[3]);
            float pitch = Float.parseFloat(parts[4]);
            return new SerializableLocation(x, y, z, yaw, pitch);
        }
        return new SerializableLocation(x, y, z);
    }

    @Override
    public String toString() {
        if (this.worldName == null && this.yaw == 0.0F && this.pitch == 0.0F) {
            return this.x + ", " + this.y + ", " + this.z;
        }
        return this.worldName == null ? this.x + ", " + this.y + ", " + this.z + ", " + this.yaw + ", " + this.pitch
                : this.x + ", " + this.y + ", " + this.z + ", " + this.yaw
                + ", " + this.pitch + ", " + this.worldName;
    }

    public String toReadableString() {
        return round(this.x, 2) + ", " + round(this.y, 2) + ", " + round(this.z, 2) + " @ " + this.worldName;
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("x", this.x);
        serialized.put("y", this.y);
        serialized.put("z", this.z);
        serialized.put("yaw", this.yaw);
        serialized.put("pitch", this.pitch);
        if (this.worldName != null) {
            serialized.put("world", this.worldName);
        }
        return serialized;
    }

    public SerializableLocation(Map<String, Object> locationData) {
        this.x = this.toDouble(locationData.get("x"));
        this.y = this.toDouble(locationData.get("y"));
        this.z = this.toDouble(locationData.get("z"));
        this.yaw = this.toFloat(locationData.get("yaw"));
        this.pitch = this.toFloat(locationData.get("pitch"));
        if (locationData.containsKey("world")) {
            this.worldName = (String) locationData.get("world");
        }
    }

    public SerializableLocation deserialize(Map<String, Object> locationData) {
        return new SerializableLocation(locationData);
    }

    public SerializableLocation valueOf(Map<String, Object> locationData) {
        return new SerializableLocation(locationData);
    }

    private static double round(double number, int precision) {
        if (precision < 0) {
            throw new IllegalArgumentException();
        }
        BigDecimal bigDecimal = new BigDecimal(number);
        bigDecimal = bigDecimal.setScale(precision, RoundingMode.HALF_UP);
        return bigDecimal.doubleValue();
    }

    private double toDouble(Object input) {
        return input instanceof Double ? (Double) input : Double.parseDouble(input.toString());
    }

    private float toFloat(Object input) {
        return input instanceof Float ? (Float) input : Float.parseFloat(input.toString());
    }

    public double getX() {
        return this.x;
    }

    public double getY() {
        return this.y;
    }

    public double getZ() {
        return this.z;
    }

    public float getYaw() {
        return this.yaw;
    }

    public float getPitch() {
        return this.pitch;
    }

    public String toCompactString() {
        return this.worldName;
    }

    public void setWorld(String worldName) {
        this.worldName = worldName;
    }
}
