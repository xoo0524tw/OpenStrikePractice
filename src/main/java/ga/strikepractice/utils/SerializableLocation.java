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

    public SerializableLocation(Location var1) {
        this.x = var1.getX();
        this.y = var1.getY();
        this.z = var1.getZ();
        this.yaw = var1.getYaw();
        this.pitch = var1.getPitch();
        if (var1.getWorld() != null) {
            this.worldName = var1.getWorld().getName();
        }
    }

    public SerializableLocation(
            double var1, double var3, double var5, float var7, float var8, String var9) {
        this.x = var1;
        this.y = var3;
        this.z = var5;
        this.yaw = var7;
        this.pitch = var8;
        this.worldName = var9;
    }

    public SerializableLocation(double var1, double var3, double var5, float var7, float var8) {
        this.x = var1;
        this.y = var3;
        this.z = var5;
        this.yaw = var7;
        this.pitch = var8;
    }

    public SerializableLocation(double var1, double var3, double var5) {
        this.x = var1;
        this.y = var3;
        this.z = var5;
    }

    public SerializableLocation(
            double var1, double var3, double var5, float var7, float var8, World var9) {
        this(var1, var3, var5, var7, var8, var9.getName());
    }

    public SerializableLocation(double var1, double var3, double var5, World var7) {
        this(var1, var3, var5, 0.0F, 0.0F, var7.getName());
    }

    public SerializableLocation(double var1, double var3, double var5, String var7) {
        this(var1, var3, var5, 0.0F, 0.0F, var7);
    }

    public Location toLocation() {
        World var1 = Bukkit.getServer().getWorld(this.worldName);
        return new Location(var1, this.x, this.y, this.z, this.yaw, this.pitch);
    }

    public static SerializableLocation fromString(String var0) {
        String[] var1 = var0.split(", ");
        double var2 = Double.parseDouble(var1[0]);
        double var4 = Double.parseDouble(var1[1]);
        double var6 = Double.parseDouble(var1[2]);
        if (var1.length > 5) {
            float var10 = Float.parseFloat(var1[3]);
            float var11 = Float.parseFloat(var1[4]);
            return new SerializableLocation(var2, var4, var6, var10, var11, var1[5]);
        } else if (var1.length > 4) {
            float var8 = Float.parseFloat(var1[3]);
            float var9 = Float.parseFloat(var1[4]);
            return new SerializableLocation(var2, var4, var6, var8, var9);
        } else {
            return new SerializableLocation(var2, var4, var6);
        }
    }

    @Override
    public String toString() {
        if (this.worldName == null && this.yaw == 0.0F && this.pitch == 0.0F) {
            return this.x + ", " + this.y + ", " + this.z;
        } else {
            return this.worldName == null
                    ? this.x + ", " + this.y + ", " + this.z + ", " + this.yaw + ", " + this.pitch
                    : this.x
                            + ", "
                            + this.y
                            + ", "
                            + this.z
                            + ", "
                            + this.yaw
                            + ", "
                            + this.pitch
                            + ", "
                            + this.worldName;
        }
    }

    public String toReadableString() {
        return round(this.x, 2)
                + ", "
                + round(this.y, 2)
                + ", "
                + round(this.z, 2)
                + " @ "
                + this.worldName;
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("x", this.x);
        var1.put("y", this.y);
        var1.put("z", this.z);
        var1.put("yaw", this.yaw);
        var1.put("pitch", this.pitch);
        if (this.worldName != null) {
            var1.put("world", this.worldName);
        }
        return var1;
    }

    public SerializableLocation(Map<String, Object> var1) {
        this.x = this.toDouble(var1.get("x"));
        this.y = this.toDouble(var1.get("y"));
        this.z = this.toDouble(var1.get("z"));
        this.yaw = this.toFloat(var1.get("yaw"));
        this.pitch = this.toFloat(var1.get("pitch"));
        if (var1.containsKey("world")) {
            this.worldName = (String) var1.get("world");
        }
    }

    public SerializableLocation deserialize(Map<String, Object> var1) {
        return new SerializableLocation(var1);
    }

    public SerializableLocation valueOf(Map<String, Object> var1) {
        return new SerializableLocation(var1);
    }

    private static double round(double var0, int var2) {
        if (var2 < 0) {
            throw new IllegalArgumentException();
        }
        BigDecimal var3 = new BigDecimal(var0);
        var3 = var3.setScale(var2, RoundingMode.HALF_UP);
        return var3.doubleValue();
    }

    private double toDouble(Object var1) {
        return var1 instanceof Double ? (Double) var1 : Double.parseDouble(var1.toString());
    }

    private float toFloat(Object var1) {
        return var1 instanceof Float ? (Float) var1 : Float.parseFloat(var1.toString());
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

    public void setWorld(String var1) {
        this.worldName = var1;
    }
}
