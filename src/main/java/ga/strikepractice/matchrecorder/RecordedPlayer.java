package ga.strikepractice.matchrecorder;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.SerializableProjectile;
import ga.strikepractice.utils.SimpleItem;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

@APIClass
@SerializableAs("RecordedPlayer")
public class RecordedPlayer implements ConfigurationSerializable {
    private List<Location> locations = new ArrayList<>();
    private List<Vector> velocities = new ArrayList<>();
    private Map<Integer, Damage> tookDamage = new HashMap<>();
    private List<Integer> swung = new ArrayList<>();
    private Map<Integer, Map<Location, SimpleItem>> blocksPlaced = new HashMap<>();
    private Map<Integer, Entry<Location, Integer>> blocksBroken = new HashMap<>();
    private Map<Integer, SimpleItem> itemsInHand = new HashMap<>();
    private Map<Integer, SimpleItem> helmets = new HashMap<>();
    private Map<Integer, SimpleItem> chestplates = new HashMap<>();
    private Map<Integer, SimpleItem> leggings = new HashMap<>();
    private Map<Integer, SimpleItem> boots = new HashMap<>();
    private Map<Integer, Boolean> sneaks = new HashMap<>();
    private Map<Integer, Boolean> sprints = new HashMap<>();
    private Map<Integer, SerializableProjectile> projectiles = new HashMap<>();
    private int death;
    private UUID uuid;
    private String name;
    public Map<RecordedPlayer.RecordState, SimpleItem> quickCache =
            new EnumMap<>(RecordedPlayer.RecordState.class);

    public RecordedPlayer(UUID var1, String var2) {
        this.uuid = var1;
        this.name = var2;
        for (RecordedPlayer.RecordState var6 : RecordedPlayer.RecordState.values()) {
            this.quickCache.put(var6, new SimpleItem(new ItemStack(Material.AIR)));
        }
    }

    public RecordedPlayer(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                if (var1.containsKey("name") && var1.get("name") instanceof String) {
                    this.name = (String) var1.get("name");
                }
                if (var1.containsKey("uuid") && var1.get("uuid") instanceof String) {
                    this.uuid = UUID.fromString((String) var1.get("uuid"));
                }
                World var2 = (World) Bukkit.getWorlds().get(0);
                if (var1.containsKey("locations") && var1.get("locations") instanceof List) {
                    for (Object var4 : (List) var1.get("locations")) {
                        if (var4 instanceof String) {
                            SerializableLocation var5 =
                                    SerializableLocation.fromString((String) var4);
                            var5.setWorld(var2.getName());
                            this.locations.add(var5.toLocation());
                        }
                    }
                }
                if (var1.containsKey("velocities") && var1.get("velocities") instanceof List) {
                    for (Object var24 : (List) var1.get("velocities")) {
                        if (var24 instanceof String) {
                            SerializableLocation var37 =
                                    SerializableLocation.fromString((String) var24);
                            this.velocities.add(
                                    new Vector(var37.getX(), var37.getY(), var37.getZ()));
                        }
                    }
                }
                if (var1.containsKey("swung") && var1.get("swung") instanceof List) {
                    for (Object var25 : (List) var1.get("swung")) {
                        if (var25 instanceof Integer) {
                            this.swung.add((Integer) var25);
                        }
                    }
                }
                if (var1.containsKey("took-damage") && var1.get("took-damage") instanceof List) {
                    for (Object var26 : (List) var1.get("took-damage")) {
                        if (var26 instanceof String) {
                            String[] var38 = ((String) var26).split("-");
                            if (var38.length == 2) {
                                this.tookDamage.put(
                                        Integer.parseInt(var38[0]), Damage.fromString(var38[1]));
                            } else {
                                this.tookDamage.put(
                                        Integer.parseInt((String) var26),
                                        new Damage(false, false, false));
                            }
                        }
                    }
                }
                if (var1.containsKey("blocks-placed")
                        && var1.get("blocks-placed") instanceof List) {
                    for (Object var27 : (List) var1.get("blocks-placed")) {
                        if (var27 instanceof String) {
                            String var39 = (String) var27;
                            String[] var6 = var39.split(":");
                            int var7 = Integer.parseInt(var6[0]);
                            Material var8 = Material.getMaterial(var6[1]);
                            short var9 = Short.parseShort(var6[2]);
                            if (!this.blocksPlaced.containsKey(var7)) {
                                HashMap var10 = new HashMap(1);
                                var10.put(
                                        SerializableLocation.fromString(var6[3]).toLocation(),
                                        new SimpleItem(var8, var9));
                                this.blocksPlaced.put(var7, var10);
                            } else {
                                Map var76 = this.blocksPlaced.get(var7);
                                var76.put(
                                        SerializableLocation.fromString(var6[3]).toLocation(),
                                        new SimpleItem(var8, var9));
                                this.blocksPlaced.put(var7, var76);
                            }
                        }
                    }
                }
                if (var1.containsKey("blocks-broken")
                        && var1.get("blocks-broken") instanceof List) {
                    for (Object var28 : (List) var1.get("blocks-broken")) {
                        if (var28 instanceof String) {
                            String var40 = (String) var28;
                            String[] var49 = var40.split(":");
                            this.blocksBroken.put(
                                    Integer.parseInt(var49[0]),
                                    new SimpleEntry<>(
                                            SerializableLocation.fromString(var49[1]).toLocation(),
                                            Integer.parseInt(var49[2])));
                        }
                    }
                }
                if (var1.containsKey("hands") && var1.get("hands") instanceof List) {
                    for (Object var29 : (List) var1.get("hands")) {
                        if (var29 instanceof String) {
                            String var41 = (String) var29;
                            String[] var50 = var41.split(":");
                            int var57 = Integer.parseInt(var50[0]);
                            Material var64 = Material.getMaterial(var50[1]);
                            boolean var71 = Boolean.parseBoolean(var50[2]);
                            this.itemsInHand.put(
                                    var57,
                                    new SimpleItem(var64, var71, Short.parseShort(var50[3])));
                        }
                    }
                }
                if (var1.containsKey("helmets") && var1.get("helmets") instanceof List) {
                    for (Object var30 : (List) var1.get("helmets")) {
                        if (var30 instanceof String) {
                            String var42 = (String) var30;
                            String[] var51 = var42.split(":");
                            int var58 = Integer.parseInt(var51[0]);
                            Material var65 = Material.getMaterial(var51[1]);
                            boolean var72 = Boolean.parseBoolean(var51[2]);
                            this.helmets.put(
                                    var58,
                                    new SimpleItem(var65, var72, Short.parseShort(var51[3])));
                        }
                    }
                }
                if (var1.containsKey("chestplates") && var1.get("chestplates") instanceof List) {
                    for (Object var31 : (List) var1.get("chestplates")) {
                        if (var31 instanceof String) {
                            String var43 = (String) var31;
                            String[] var52 = var43.split(":");
                            int var59 = Integer.parseInt(var52[0]);
                            Material var66 = Material.getMaterial(var52[1]);
                            boolean var73 = Boolean.parseBoolean(var52[2]);
                            this.chestplates.put(
                                    var59,
                                    new SimpleItem(var66, var73, Short.parseShort(var52[3])));
                        }
                    }
                }
                if (var1.containsKey("leggings") && var1.get("leggings") instanceof List) {
                    for (Object var32 : (List) var1.get("leggings")) {
                        if (var32 instanceof String) {
                            String var44 = (String) var32;
                            String[] var53 = var44.split(":");
                            int var60 = Integer.parseInt(var53[0]);
                            Material var67 = Material.getMaterial(var53[1]);
                            boolean var74 = Boolean.parseBoolean(var53[2]);
                            this.leggings.put(
                                    var60,
                                    new SimpleItem(var67, var74, Short.parseShort(var53[3])));
                        }
                    }
                }
                if (var1.containsKey("boots") && var1.get("boots") instanceof List) {
                    for (Object var33 : (List) var1.get("boots")) {
                        if (var33 instanceof String) {
                            String var45 = (String) var33;
                            String[] var54 = var45.split(":");
                            int var61 = Integer.parseInt(var54[0]);
                            Material var68 = Material.getMaterial(var54[1]);
                            boolean var75 = Boolean.parseBoolean(var54[2]);
                            this.boots.put(
                                    var61,
                                    new SimpleItem(var68, var75, Short.parseShort(var54[3])));
                        }
                    }
                }
                if (var1.containsKey("sneaks") && var1.get("sneaks") instanceof List) {
                    for (Object var34 : (List) var1.get("sneaks")) {
                        if (var34 instanceof String) {
                            String var46 = (String) var34;
                            String[] var55 = var46.split(":");
                            int var62 = Integer.parseInt(var55[0]);
                            boolean var69 = Boolean.parseBoolean(var55[1]);
                            this.sneaks.put(var62, var69);
                        }
                    }
                }
                if (var1.containsKey("sprints") && var1.get("sprints") instanceof List) {
                    for (Object var35 : (List) var1.get("sprints")) {
                        if (var35 instanceof String) {
                            String var47 = (String) var35;
                            String[] var56 = var47.split(":");
                            int var63 = Integer.parseInt(var56[0]);
                            boolean var70 = Boolean.parseBoolean(var56[1]);
                            this.sprints.put(var63, var70);
                        }
                    }
                }
                if (var1.containsKey("projectiles") && var1.get("projectiles") instanceof List) {
                    for (Object var36 : (List) var1.get("projectiles")) {
                        if (var36 instanceof SerializableProjectile) {
                            SerializableProjectile var48 = (SerializableProjectile) var36;
                            this.projectiles.put(var48.getTick(), var48);
                        }
                    }
                }
                if (var1.containsKey("death") && var1.get("death") instanceof Integer) {
                    this.death = (Integer) var1.get("death");
                }
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("name", this.name);
        var1.put("uuid", this.uuid.toString());
        ArrayList var2 = new ArrayList();
        for (Entry var4 : this.itemsInHand.entrySet()) {
            var2.add(
                    var4.getKey()
                            + ":"
                            + ((SimpleItem) var4.getValue()).getMaterial()
                            + ":"
                            + ((SimpleItem) var4.getValue()).isEnchanted()
                            + ":"
                            + ((SimpleItem) var4.getValue()).getDurability());
        }
        var1.put("hands", var2);
        ArrayList var18 = new ArrayList();
        for (Entry var5 : this.helmets.entrySet()) {
            var18.add(
                    var5.getKey()
                            + ":"
                            + ((SimpleItem) var5.getValue()).getMaterial()
                            + ":"
                            + ((SimpleItem) var5.getValue()).isEnchanted()
                            + ":"
                            + ((SimpleItem) var5.getValue()).getDurability());
        }
        var1.put("helmets", var18);
        ArrayList var20 = new ArrayList();
        for (Entry var6 : this.chestplates.entrySet()) {
            var20.add(
                    var6.getKey()
                            + ":"
                            + ((SimpleItem) var6.getValue()).getMaterial()
                            + ":"
                            + ((SimpleItem) var6.getValue()).isEnchanted()
                            + ":"
                            + ((SimpleItem) var6.getValue()).getDurability());
        }
        var1.put("chestplates", var20);
        ArrayList var22 = new ArrayList();
        for (Entry var7 : this.leggings.entrySet()) {
            var22.add(
                    var7.getKey()
                            + ":"
                            + ((SimpleItem) var7.getValue()).getMaterial()
                            + ":"
                            + ((SimpleItem) var7.getValue()).isEnchanted()
                            + ":"
                            + ((SimpleItem) var7.getValue()).getDurability());
        }
        var1.put("leggings", var22);
        ArrayList var24 = new ArrayList();
        for (Entry var8 : this.boots.entrySet()) {
            var24.add(
                    var8.getKey()
                            + ":"
                            + ((SimpleItem) var8.getValue()).getMaterial()
                            + ":"
                            + ((SimpleItem) var8.getValue()).isEnchanted()
                            + ":"
                            + ((SimpleItem) var8.getValue()).getDurability());
        }
        var1.put("boots", var24);
        ArrayList var26 = new ArrayList();
        ArrayList var27 = new ArrayList();
        for (Entry var10 : this.sneaks.entrySet()) {
            var27.add(var10.getKey() + ":" + var10.getValue());
        }
        var1.put("sneaks", var27);
        ArrayList var28 = new ArrayList();
        for (Entry var11 : this.sprints.entrySet()) {
            var28.add(var11.getKey() + ":" + var11.getValue());
        }
        var1.put("sprints", var28);
        for (Location var32 : new ArrayList<>(this.locations)) {
            SerializableLocation var12 = new SerializableLocation(var32);
            var12.setWorld(null);
            var26.add(var12.toString());
        }
        var1.put("locations", var26);
        var1.put("projectiles", this.projectiles.values().toArray());
        ArrayList var31 = new ArrayList();
        for (Vector var35 : this.velocities) {
            SerializableLocation var13 =
                    new SerializableLocation(var35.toLocation(this.locations.get(0).getWorld()));
            var13.setWorld(null);
            var31.add(var13.toString());
        }
        var1.put("velocities", var31);
        ArrayList var34 = new ArrayList();
        for (Entry var38 : this.blocksBroken.entrySet()) {
            var34.add(
                    var38.getKey()
                            + ":"
                            + new SerializableLocation(
                                    (Location) ((Entry) var38.getValue()).getKey())
                            + ":"
                            + ((Entry) var38.getValue()).getValue());
        }
        var1.put("blocks-broken", var34);
        ArrayList var37 = new ArrayList();
        for (Entry var14 : this.blocksPlaced.entrySet()) {
            for (Entry var16 : (Iterable<Entry>) (((Map) var14.getValue()).entrySet())) {
                String var17 =
                        var14.getKey()
                                + ":"
                                + ((SimpleItem) var16.getValue()).getMaterial()
                                + ":"
                                + ((SimpleItem) var16.getValue()).getDurability()
                                + ":"
                                + new SerializableLocation((Location) var16.getKey());
                var37.add(var17);
            }
        }
        var1.put("blocks-placed", var37);
        var1.put("swung", this.swung);
        ArrayList var40 = new ArrayList();
        for (Entry var42 : this.tookDamage.entrySet()) {
            var40.add(var42.getKey() + "-" + ((Damage) var42.getValue()).toString());
        }
        var1.put("took-damage", var40);
        var1.put("death", this.death);
        return var1;
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public void setUuid(UUID var1) {
        this.uuid = var1;
    }

    public List<Location> getLocations() {
        return this.locations;
    }

    public Map<Integer, SerializableProjectile> getProjectiles() {
        return this.projectiles;
    }

    public void setProjectiles(Map<Integer, SerializableProjectile> var1) {
        this.projectiles = var1;
    }

    public Map<Integer, Entry<Location, Integer>> getBlocksBroken() {
        return this.blocksBroken;
    }

    public void setBlocksBroken(Map<Integer, Entry<Location, Integer>> var1) {
        this.blocksBroken = var1;
    }

    public void setLocations(List<Location> var1) {
        this.locations = var1;
    }

    public List<Vector> getVelocities() {
        return this.velocities;
    }

    public int getDeath() {
        return this.death;
    }

    public void setDeath(int var1) {
        this.death = var1;
    }

    public void setVelocities(List<Vector> var1) {
        this.velocities = var1;
    }

    public Map<Integer, Damage> getTookDamage() {
        return this.tookDamage;
    }

    public void setTookDamage(Map<Integer, Damage> var1) {
        this.tookDamage = var1;
    }

    public List<Integer> getSwung() {
        return this.swung;
    }

    public void setSwung(List<Integer> var1) {
        this.swung = var1;
    }

    public Map<Integer, Map<Location, SimpleItem>> getBlocksPlaced() {
        return this.blocksPlaced;
    }

    public void setBlocksPlaced(Map<Integer, Map<Location, SimpleItem>> var1) {
        this.blocksPlaced = var1;
    }

    public Map<Integer, SimpleItem> getItemsInHand() {
        return this.itemsInHand;
    }

    public void setItemInHand(Map<Integer, SimpleItem> var1) {
        this.itemsInHand = var1;
    }

    public Map<Integer, SimpleItem> getHelmets() {
        return this.helmets;
    }

    public void setHelmets(Map<Integer, SimpleItem> var1) {
        this.helmets = var1;
    }

    public Map<Integer, SimpleItem> getChestplates() {
        return this.chestplates;
    }

    public void setChestplates(Map<Integer, SimpleItem> var1) {
        this.chestplates = var1;
    }

    public Map<Integer, Boolean> getSneaks() {
        return this.sneaks;
    }

    public void setSneaks(Map<Integer, Boolean> var1) {
        this.sneaks = var1;
    }

    public Map<Integer, Boolean> getSprints() {
        return this.sprints;
    }

    public void setSprints(Map<Integer, Boolean> var1) {
        this.sprints = var1;
    }

    public Map<Integer, SimpleItem> getLeggings() {
        return this.leggings;
    }

    public void setLeggings(Map<Integer, SimpleItem> var1) {
        this.leggings = var1;
    }

    public Map<Integer, SimpleItem> getBoots() {
        return this.boots;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String var1) {
        this.name = var1;
    }

    public void setBoots(Map<Integer, SimpleItem> var1) {
        this.boots = var1;
    }

    public static RecordedPlayer deserialize(Map<String, Object> var0) {
        return new RecordedPlayer(var0);
    }

    public static RecordedPlayer valueOf(Map<String, Object> var0) {
        return new RecordedPlayer(var0);
    }

    public enum RecordState {
        HELMET,
        CHESTPLATE,
        LEGGINGS,
        BOOTS,
        HAND
    }
}
