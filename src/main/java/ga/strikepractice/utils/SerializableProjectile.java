package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.Potion;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SerializableAs("Projectile")
public class SerializableProjectile implements ConfigurationSerializable {
    private Vector velocity;
    private EntityType type;
    private List<PotionEffect> effects = new ArrayList<>();
    private ItemStack item;
    private int tick;
    private int ticksLived;

    public SerializableProjectile(final Projectile projectile, int tick) {
        this.velocity = projectile.getVelocity();
        this.type = projectile.getType();
        this.tick = tick;
        if (projectile instanceof ThrownPotion) {
            ThrownPotion thrownPotion = (ThrownPotion) projectile;
            this.effects.addAll(thrownPotion.getEffects());
            this.item = thrownPotion.getItem();
            if (this.item.getAmount() <= 0) {
                this.item.setAmount(1);
            }
            (new BukkitRunnable() {
                public void run() {
                    if (!projectile.isValid()) {
                        this.cancel();
                    }
                    SerializableProjectile.this.ticksLived++;
                }
            }).runTaskTimerAsynchronously(StrikePractice.getInstance(), 1L, 1L);
        }
    }

    public SerializableProjectile(Map<String, Object> projectileData) {
        if ((projectileData != null) && (!projectileData.isEmpty())) {
            if (projectileData.containsKey("velocity") && projectileData.get("velocity") instanceof String) {
                String velocity = (String) projectileData.get("velocity");
                SerializableLocation serializableLocation = SerializableLocation.fromString(velocity);
                this.velocity = new Vector(serializableLocation.getX(), serializableLocation.getY(),
                        serializableLocation.getZ());
            }
            if (projectileData.containsKey("effects") && projectileData.get("effects") instanceof List) {
                for (Object effectData : (List) projectileData.get("effects")) {
                    if (effectData instanceof PotionEffect) {
                        this.effects.add((PotionEffect) effectData);
                    }
                }
            }
            if (projectileData.containsKey("item") && projectileData.get("item") instanceof ItemStack) {
                this.item = (ItemStack) projectileData.get("item");
            }
            if (projectileData.containsKey("type") && projectileData.get("type") instanceof String) {
                this.type = EntityType.valueOf((String) projectileData.get("type"));
            }
            if (projectileData.containsKey("tick")) {
                this.tick = (Integer) projectileData.get("tick");
            }
            if (projectileData.containsKey("ticksLived")) {
                this.ticksLived = (Integer) projectileData.get("ticksLived");
                this.ticksLived = Math.max(7, this.ticksLived);
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        SerializableLocation serializableLocation =
                new SerializableLocation(this.velocity.toLocation(Bukkit.getWorlds().get(0)));
        serializableLocation.setWorld(null);
        serialized.put("velocity", serializableLocation.toString());
        if (this.item != null) {
            serialized.put("item", this.item);
        }
        serialized.put("type", this.type.toString());
        serialized.put("effects", this.effects);
        serialized.put("tick", this.tick);
        serialized.put("ticksLived", this.ticksLived);
        return serialized;
    }

    public void launch(LivingEntity livingEntity) {
        try {
            if (this.type == EntityType.SPLASH_POTION) {
                try {
                    ItemStack item = this.item;
                    if (!item.getType().toString().equals("POTION")) {
                        item.setType(Material.POTION);
                    }
                    Potion potion = new Potion(Potion.fromItemStack(item).getType());
                    if (item.getDurability() == 16389 || item.getDurability() == 16421
                            || item.getDurability() == 2586) {
                        potion.setType(PotionType.INSTANT_HEAL);
                    }
                    potion.setSplash(true);
                    potion.apply(item);
                    ThrownPotion thrownPotion = livingEntity.launchProjectile(ThrownPotion.class);
                    thrownPotion.setItem(potion.toItemStack(1));
                    thrownPotion.setVelocity(this.velocity);
                } catch (Error error) {
                    ThrownPotion thrownPotion = livingEntity.launchProjectile(ThrownPotion.class);
                    thrownPotion.setItem(new ItemStack(Material.matchMaterial("SPLASH_POTION")));
                    thrownPotion.setVelocity(this.velocity);
                    if (StrikePractice.getInstance().getConfiguration().getBoolean("debug")) {
                        error.printStackTrace();
                    }
                }
            } else {
                Class<? extends Projectile> type = (Class<? extends Projectile>) this.type.getEntityClass();
                Projectile projectile = livingEntity.launchProjectile(type, this.velocity);
                Scheduler.runLater(() -> {
                    if (!projectile.isDead()) {
                        projectile.remove();
                    }
                },
                this.ticksLived);
            }
        } catch (Exception failure) {
            Bukkit.getLogger().info("Failed to launch projectile: " + this);
            failure.printStackTrace();
        }
    }

    public Vector getVelocity() {
        return this.velocity;
    }

    public void setVelocity(Vector velocity) {
        this.velocity = velocity;
    }

    public EntityType getType() {
        return this.type;
    }

    public void setType(EntityType type) {
        this.type = type;
    }

    public List<PotionEffect> getEffects() {
        return this.effects;
    }

    public void setEffects(List<PotionEffect> effects) {
        this.effects = effects;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public int getTick() {
        return this.tick;
    }

    public int getTicksLived() {
        return this.ticksLived;
    }

    public void setTick(int tick) {
        this.tick = tick;
    }

    @Override
    public String toString() {
        return "SerializableProjectile{velocity=" + this.velocity + ", type=" + this.type
                + ", effects=" + this.effects + ", item=" + this.item + ", tick=" + this.tick + 125;
    }
}
