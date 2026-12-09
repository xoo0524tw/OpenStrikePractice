package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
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

    public SerializableProjectile(final Projectile var1, int var2) {
        this.velocity = var1.getVelocity();
        this.type = var1.getType();
        this.tick = var2;
        if (var1 instanceof ThrownPotion) {
            ThrownPotion var3 = (ThrownPotion) var1;
            this.effects.addAll(var3.getEffects());
            this.item = var3.getItem();
            if (this.item.getAmount() <= 0) {
                this.item.setAmount(1);
            }
            (new BukkitRunnable() {
                        public void run() {
                            if (!var1.isValid()) {
                                this.cancel();
                            }
                            SerializableProjectile.this.ticksLived++;
                        }
                    })
                    .runTaskTimerAsynchronously(StrikePractice.getInstance(), 1L, 1L);
        }
    }

    public SerializableProjectile(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                if (var1.containsKey("velocity") && var1.get("velocity") instanceof String) {
                    String var2 = (String) var1.get("velocity");
                    SerializableLocation var3 = SerializableLocation.fromString(var2);
                    this.velocity = new Vector(var3.getX(), var3.getY(), var3.getZ());
                }
                if (var1.containsKey("effects") && var1.get("effects") instanceof List) {
                    for (Object var5 : (List) var1.get("effects")) {
                        if (var5 instanceof PotionEffect) {
                            this.effects.add((PotionEffect) var5);
                        }
                    }
                }
                if (var1.containsKey("item") && var1.get("item") instanceof ItemStack) {
                    this.item = (ItemStack) var1.get("item");
                }
                if (var1.containsKey("type") && var1.get("type") instanceof String) {
                    this.type = EntityType.valueOf((String) var1.get("type"));
                }
                if (var1.containsKey("tick")) {
                    this.tick = (Integer) var1.get("tick");
                }
                if (var1.containsKey("ticksLived")) {
                    this.ticksLived = (Integer) var1.get("ticksLived");
                    this.ticksLived = Math.max(7, this.ticksLived);
                }
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        SerializableLocation var2 =
                new SerializableLocation(
                        this.velocity.toLocation((World) Bukkit.getWorlds().get(0)));
        var2.setWorld(null);
        var1.put("velocity", var2.toString());
        if (this.item != null) {
            var1.put("item", this.item);
        }
        var1.put("type", this.type.toString());
        var1.put("effects", this.effects);
        var1.put("tick", this.tick);
        var1.put("ticksLived", this.ticksLived);
        return var1;
    }

    public void launch(LivingEntity var1) {
        try {
            if (this.type == EntityType.SPLASH_POTION) {
                try {
                    ItemStack var2 = this.item;
                    if (!var2.getType().toString().equals("POTION")) {
                        var2.setType(Material.POTION);
                    }
                    Potion var8 = new Potion(Potion.fromItemStack(var2).getType());
                    if (var2.getDurability() == 16389
                            || var2.getDurability() == 16421
                            || var2.getDurability() == 2586) {
                        var8.setType(PotionType.INSTANT_HEAL);
                    }
                    var8.setSplash(true);
                    var8.apply(var2);
                    ThrownPotion var4 = (ThrownPotion) var1.launchProjectile(ThrownPotion.class);
                    var4.setItem(var8.toItemStack(1));
                    var4.setVelocity(this.velocity);
                } catch (Error var5) {
                    ThrownPotion var3 = (ThrownPotion) var1.launchProjectile(ThrownPotion.class);
                    var3.setItem(new ItemStack(Material.matchMaterial("SPLASH_POTION")));
                    var3.setVelocity(this.velocity);
                    if (StrikePractice.getInstance().getConfiguration().getBoolean("debug")) {
                        var5.printStackTrace();
                    }
                }
            } else {
                Class var7 = this.type.getEntityClass();
                Projectile var9 = var1.launchProjectile(var7, this.velocity);
                Scheduler.runLater(
                        () -> {
                            if (!var9.isDead()) {
                                var9.remove();
                            }
                        },
                        this.ticksLived);
            }
        } catch (Exception var6) {
            Bukkit.getLogger().info("Failed to launch projectile: " + this);
            var6.printStackTrace();
        }
    }

    public Vector getVelocity() {
        return this.velocity;
    }

    public void setVelocity(Vector var1) {
        this.velocity = var1;
    }

    public EntityType getType() {
        return this.type;
    }

    public void setType(EntityType var1) {
        this.type = var1;
    }

    public List<PotionEffect> getEffects() {
        return this.effects;
    }

    public void setEffects(List<PotionEffect> var1) {
        this.effects = var1;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public void setItem(ItemStack var1) {
        this.item = var1;
    }

    public int getTick() {
        return this.tick;
    }

    public int getTicksLived() {
        return this.ticksLived;
    }

    public void setTick(int var1) {
        this.tick = var1;
    }

    @Override
    public String toString() {
        return "SerializableProjectile{velocity="
                + this.velocity
                + ", type="
                + this.type
                + ", effects="
                + this.effects
                + ", item="
                + this.item
                + ", tick="
                + this.tick
                + 125;
    }
}
