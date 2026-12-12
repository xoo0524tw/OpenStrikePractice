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
    public Map<RecordedPlayer.RecordState, SimpleItem> quickCache = new EnumMap<>(RecordedPlayer.RecordState.class);

    public RecordedPlayer(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        for (RecordedPlayer.RecordState recordState : RecordedPlayer.RecordState.values()) {
            this.quickCache.put(recordState, new SimpleItem(new ItemStack(Material.AIR)));
        }
    }

    public RecordedPlayer(Map<String, Object> playerData) {
        if ((playerData != null) && (!playerData.isEmpty())) {
            if (playerData.containsKey("name") && playerData.get("name") instanceof String) {
                this.name = (String) playerData.get("name");
            }
            if (playerData.containsKey("uuid") && playerData.get("uuid") instanceof String) {
                this.uuid = UUID.fromString((String) playerData.get("uuid"));
            }
            World world = Bukkit.getWorlds().get(0);
            if (playerData.containsKey("locations") && playerData.get("locations") instanceof List) {
                for (Object locationRecord : (List) playerData.get("locations")) {
                    if (locationRecord instanceof String) {
                        SerializableLocation serializableLocation =
                                SerializableLocation.fromString((String) locationRecord);
                        serializableLocation.setWorld(world.getName());
                        this.locations.add(serializableLocation.toLocation());
                    }
                }
            }
            if (playerData.containsKey("velocities") && playerData.get("velocities") instanceof List) {
                for (Object velocityRecord : (List) playerData.get("velocities")) {
                    if (velocityRecord instanceof String) {
                        SerializableLocation serializableLocation =
                                SerializableLocation.fromString((String) velocityRecord);
                        this.velocities.add(new Vector(serializableLocation.getX(),
                                serializableLocation.getY(), serializableLocation.getZ()));
                    }
                }
            }
            if (playerData.containsKey("swung") && playerData.get("swung") instanceof List) {
                for (Object swingTick : (List) playerData.get("swung")) {
                    if (swingTick instanceof Integer) {
                        this.swung.add((Integer) swingTick);
                    }
                }
            }
            if (playerData.containsKey("took-damage") && playerData.get("took-damage") instanceof List) {
                for (Object damageRecord : (List) playerData.get("took-damage")) {
                    if (damageRecord instanceof String) {
                        String[] parts = ((String) damageRecord).split("-");
                        if (parts.length == 2) {
                            this.tookDamage.put(Integer.parseInt(parts[0]), Damage.fromString(parts[1]));
                        } else {
                            this.tookDamage.put(Integer.parseInt((String) damageRecord),
                                    new Damage(false, false, false));
                        }
                    }
                }
            }
            if (playerData.containsKey("blocks-placed") && playerData.get("blocks-placed") instanceof List) {
                for (Object placementRecord : (List) playerData.get("blocks-placed")) {
                    if (placementRecord instanceof String) {
                        String entry = (String) placementRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        Material material = Material.getMaterial(parts[1]);
                        short durability = Short.parseShort(parts[2]);
                        if (!this.blocksPlaced.containsKey(tick)) {
                            HashMap<Location, SimpleItem> placementsAtTick = new HashMap<>(1);
                            placementsAtTick.put(SerializableLocation.fromString(parts[3]).toLocation(),
                                    new SimpleItem(material, durability));
                            this.blocksPlaced.put(tick, placementsAtTick);
                        } else {
                            Map<Location, SimpleItem> placementsAtTick = this.blocksPlaced.get(tick);
                            placementsAtTick.put(SerializableLocation.fromString(parts[3]).toLocation(),
                                    new SimpleItem(material, durability));
                            this.blocksPlaced.put(tick, placementsAtTick);
                        }
                    }
                }
            }
            if (playerData.containsKey("blocks-broken") && playerData.get("blocks-broken") instanceof List) {
                for (Object breakRecord : (List) playerData.get("blocks-broken")) {
                    if (breakRecord instanceof String) {
                        String entry = (String) breakRecord;
                        String[] parts = entry.split(":");
                        this.blocksBroken.put(Integer.parseInt(parts[0]),
                                new SimpleEntry<>(SerializableLocation.fromString(parts[1]).toLocation(),
                                Integer.parseInt(parts[2])));
                    }
                }
            }
            if (playerData.containsKey("hands") && playerData.get("hands") instanceof List) {
                for (Object heldItemRecord : (List) playerData.get("hands")) {
                    if (heldItemRecord instanceof String) {
                        String entry = (String) heldItemRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        Material material = Material.getMaterial(parts[1]);
                        boolean enabled = Boolean.parseBoolean(parts[2]);
                        this.itemsInHand.put(tick, new SimpleItem(material, enabled, Short.parseShort(parts[3])));
                    }
                }
            }
            if (playerData.containsKey("helmets") && playerData.get("helmets") instanceof List) {
                for (Object helmetRecord : (List) playerData.get("helmets")) {
                    if (helmetRecord instanceof String) {
                        String entry = (String) helmetRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        Material material = Material.getMaterial(parts[1]);
                        boolean enabled = Boolean.parseBoolean(parts[2]);
                        this.helmets.put(tick, new SimpleItem(material, enabled, Short.parseShort(parts[3])));
                    }
                }
            }
            if (playerData.containsKey("chestplates") && playerData.get("chestplates") instanceof List) {
                for (Object chestplateRecord : (List) playerData.get("chestplates")) {
                    if (chestplateRecord instanceof String) {
                        String entry = (String) chestplateRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        Material material = Material.getMaterial(parts[1]);
                        boolean enabled = Boolean.parseBoolean(parts[2]);
                        this.chestplates.put(tick, new SimpleItem(material, enabled, Short.parseShort(parts[3])));
                    }
                }
            }
            if (playerData.containsKey("leggings") && playerData.get("leggings") instanceof List) {
                for (Object leggingsRecord : (List) playerData.get("leggings")) {
                    if (leggingsRecord instanceof String) {
                        String entry = (String) leggingsRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        Material material = Material.getMaterial(parts[1]);
                        boolean enabled = Boolean.parseBoolean(parts[2]);
                        this.leggings.put(tick, new SimpleItem(material, enabled, Short.parseShort(parts[3])));
                    }
                }
            }
            if (playerData.containsKey("boots") && playerData.get("boots") instanceof List) {
                for (Object bootsRecord : (List) playerData.get("boots")) {
                    if (bootsRecord instanceof String) {
                        String entry = (String) bootsRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        Material material = Material.getMaterial(parts[1]);
                        boolean enabled = Boolean.parseBoolean(parts[2]);
                        this.boots.put(tick, new SimpleItem(material, enabled, Short.parseShort(parts[3])));
                    }
                }
            }
            if (playerData.containsKey("sneaks") && playerData.get("sneaks") instanceof List) {
                for (Object sneakRecord : (List) playerData.get("sneaks")) {
                    if (sneakRecord instanceof String) {
                        String entry = (String) sneakRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        boolean enabled = Boolean.parseBoolean(parts[1]);
                        this.sneaks.put(tick, enabled);
                    }
                }
            }
            if (playerData.containsKey("sprints") && playerData.get("sprints") instanceof List) {
                for (Object sprintRecord : (List) playerData.get("sprints")) {
                    if (sprintRecord instanceof String) {
                        String entry = (String) sprintRecord;
                        String[] parts = entry.split(":");
                        int tick = Integer.parseInt(parts[0]);
                        boolean enabled = Boolean.parseBoolean(parts[1]);
                        this.sprints.put(tick, enabled);
                    }
                }
            }
            if (playerData.containsKey("projectiles") && playerData.get("projectiles") instanceof List) {
                for (Object projectileData : (List) playerData.get("projectiles")) {
                    if (projectileData instanceof SerializableProjectile) {
                        SerializableProjectile serializableProjectile =
                                (SerializableProjectile) projectileData;
                        this.projectiles.put(serializableProjectile.getTick(), serializableProjectile);
                    }
                }
            }
            if (playerData.containsKey("death") && playerData.get("death") instanceof Integer) {
                this.death = (Integer) playerData.get("death");
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("name", this.name);
        serialized.put("uuid", this.uuid.toString());
        ArrayList<String> hands = new ArrayList<>();
        for (Entry<Integer, SimpleItem> entry : this.itemsInHand.entrySet()) {
            hands.add(entry.getKey() + ":" + entry.getValue().getMaterial()
                    + ":" + entry.getValue().isEnchanted()
                    + ":" + entry.getValue().getDurability());
        }
        serialized.put("hands", hands);
        ArrayList<String> helmets = new ArrayList<>();
        for (Entry<Integer, SimpleItem> entry : this.helmets.entrySet()) {
            helmets.add(entry.getKey() + ":" + entry.getValue().getMaterial()
                    + ":" + entry.getValue().isEnchanted()
                    + ":" + entry.getValue().getDurability());
        }
        serialized.put("helmets", helmets);
        ArrayList<String> chestplates = new ArrayList<>();
        for (Entry<Integer, SimpleItem> entry : this.chestplates.entrySet()) {
            chestplates.add(entry.getKey() + ":" + entry.getValue().getMaterial()
                    + ":" + entry.getValue().isEnchanted()
                    + ":" + entry.getValue().getDurability());
        }
        serialized.put("chestplates", chestplates);
        ArrayList<String> leggings = new ArrayList<>();
        for (Entry<Integer, SimpleItem> entry : this.leggings.entrySet()) {
            leggings.add(entry.getKey() + ":" + entry.getValue().getMaterial()
                    + ":" + entry.getValue().isEnchanted()
                    + ":" + entry.getValue().getDurability());
        }
        serialized.put("leggings", leggings);
        ArrayList<String> boots = new ArrayList<>();
        for (Entry<Integer, SimpleItem> entry : this.boots.entrySet()) {
            boots.add(entry.getKey() + ":" + entry.getValue().getMaterial()
                    + ":" + entry.getValue().isEnchanted()
                    + ":" + entry.getValue().getDurability());
        }
        serialized.put("boots", boots);
        ArrayList<String> locations = new ArrayList<>();
        ArrayList<String> sneaks = new ArrayList<>();
        for (Entry<Integer, Boolean> entry : this.sneaks.entrySet()) {
            sneaks.add(entry.getKey() + ":" + entry.getValue());
        }
        serialized.put("sneaks", sneaks);
        ArrayList<String> sprints = new ArrayList<>();
        for (Entry<Integer, Boolean> entry : this.sprints.entrySet()) {
            sprints.add(entry.getKey() + ":" + entry.getValue());
        }
        serialized.put("sprints", sprints);
        for (Location location : new ArrayList<>(this.locations)) {
            SerializableLocation serializableLocation = new SerializableLocation(location);
            serializableLocation.setWorld(null);
            locations.add(serializableLocation.toString());
        }
        serialized.put("locations", locations);
        serialized.put("projectiles", this.projectiles.values().toArray());
        ArrayList<String> velocities = new ArrayList<>();
        for (Vector vector : this.velocities) {
            SerializableLocation serializableLocation =
                    new SerializableLocation(vector.toLocation(this.locations.get(0).getWorld()));
            serializableLocation.setWorld(null);
            velocities.add(serializableLocation.toString());
        }
        serialized.put("velocities", velocities);
        ArrayList<String> blocksBroken = new ArrayList<>();
        for (Entry<Integer, Entry<Location, Integer>> entry : this.blocksBroken.entrySet()) {
            blocksBroken.add(entry.getKey() + ":" + new SerializableLocation(
                    (Location) ((Entry) entry.getValue()).getKey()) + ":" + ((Entry) entry.getValue()).getValue());
        }
        serialized.put("blocks-broken", blocksBroken);
        ArrayList<String> blocksPlaced = new ArrayList<>();
        for (Entry<Integer, Map<Location, SimpleItem>> entry : this.blocksPlaced.entrySet()) {
            for (Entry<Location, SimpleItem> currentEntry : entry.getValue().entrySet()) {
                String key = entry.getKey() + ":" + currentEntry.getValue().getMaterial()
                        + ":" + currentEntry.getValue().getDurability()
                        + ":" + new SerializableLocation(currentEntry.getKey());
                blocksPlaced.add(key);
            }
        }
        serialized.put("blocks-placed", blocksPlaced);
        serialized.put("swung", this.swung);
        ArrayList<String> tookDamage = new ArrayList<>();
        for (Entry<Integer, Damage> entry : this.tookDamage.entrySet()) {
            tookDamage.add(entry.getKey() + "-" + entry.getValue().toString());
        }
        serialized.put("took-damage", tookDamage);
        serialized.put("death", this.death);
        return serialized;
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public List<Location> getLocations() {
        return this.locations;
    }

    public Map<Integer, SerializableProjectile> getProjectiles() {
        return this.projectiles;
    }

    public void setProjectiles(Map<Integer, SerializableProjectile> projectiles) {
        this.projectiles = projectiles;
    }

    public Map<Integer, Entry<Location, Integer>> getBlocksBroken() {
        return this.blocksBroken;
    }

    public void setBlocksBroken(Map<Integer, Entry<Location, Integer>> blocksBroken) {
        this.blocksBroken = blocksBroken;
    }

    public void setLocations(List<Location> locations) {
        this.locations = locations;
    }

    public List<Vector> getVelocities() {
        return this.velocities;
    }

    public int getDeath() {
        return this.death;
    }

    public void setDeath(int death) {
        this.death = death;
    }

    public void setVelocities(List<Vector> velocities) {
        this.velocities = velocities;
    }

    public Map<Integer, Damage> getTookDamage() {
        return this.tookDamage;
    }

    public void setTookDamage(Map<Integer, Damage> tookDamage) {
        this.tookDamage = tookDamage;
    }

    public List<Integer> getSwung() {
        return this.swung;
    }

    public void setSwung(List<Integer> swung) {
        this.swung = swung;
    }

    public Map<Integer, Map<Location, SimpleItem>> getBlocksPlaced() {
        return this.blocksPlaced;
    }

    public void setBlocksPlaced(Map<Integer, Map<Location, SimpleItem>> blocksPlaced) {
        this.blocksPlaced = blocksPlaced;
    }

    public Map<Integer, SimpleItem> getItemsInHand() {
        return this.itemsInHand;
    }

    public void setItemInHand(Map<Integer, SimpleItem> itemsInHand) {
        this.itemsInHand = itemsInHand;
    }

    public Map<Integer, SimpleItem> getHelmets() {
        return this.helmets;
    }

    public void setHelmets(Map<Integer, SimpleItem> helmets) {
        this.helmets = helmets;
    }

    public Map<Integer, SimpleItem> getChestplates() {
        return this.chestplates;
    }

    public void setChestplates(Map<Integer, SimpleItem> chestplates) {
        this.chestplates = chestplates;
    }

    public Map<Integer, Boolean> getSneaks() {
        return this.sneaks;
    }

    public void setSneaks(Map<Integer, Boolean> sneaks) {
        this.sneaks = sneaks;
    }

    public Map<Integer, Boolean> getSprints() {
        return this.sprints;
    }

    public void setSprints(Map<Integer, Boolean> sprints) {
        this.sprints = sprints;
    }

    public Map<Integer, SimpleItem> getLeggings() {
        return this.leggings;
    }

    public void setLeggings(Map<Integer, SimpleItem> leggings) {
        this.leggings = leggings;
    }

    public Map<Integer, SimpleItem> getBoots() {
        return this.boots;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setBoots(Map<Integer, SimpleItem> boots) {
        this.boots = boots;
    }

    public static RecordedPlayer deserialize(Map<String, Object> playerData) {
        return new RecordedPlayer(playerData);
    }

    public static RecordedPlayer valueOf(Map<String, Object> playerData) {
        return new RecordedPlayer(playerData);
    }

    public enum RecordState {
        HELMET, CHESTPLATE, LEGGINGS, BOOTS, HAND
    }
}
