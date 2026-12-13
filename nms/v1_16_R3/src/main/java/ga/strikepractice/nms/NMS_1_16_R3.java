package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.Damage;
import ga.strikepractice.utils.reflect.FieldUtils;
import ga.strikepractice.utils.signgui.SignUpdate;

import net.minecraft.server.v1_16_R3.BlockPosition;
import net.minecraft.server.v1_16_R3.ChatMessageType;
import net.minecraft.server.v1_16_R3.DataWatcherObject;
import net.minecraft.server.v1_16_R3.DataWatcherRegistry;
import net.minecraft.server.v1_16_R3.DedicatedPlayerList;
import net.minecraft.server.v1_16_R3.EntityLightning;
import net.minecraft.server.v1_16_R3.EntityTypes;
import net.minecraft.server.v1_16_R3.IChatBaseComponent.ChatSerializer;
import net.minecraft.server.v1_16_R3.IChatMutableComponent;
import net.minecraft.server.v1_16_R3.NetworkManager;
import net.minecraft.server.v1_16_R3.PacketPlayInUpdateSign;
import net.minecraft.server.v1_16_R3.PacketPlayOutBlockBreakAnimation;
import net.minecraft.server.v1_16_R3.PacketPlayOutChat;
import net.minecraft.server.v1_16_R3.PacketPlayOutEntityVelocity;
import net.minecraft.server.v1_16_R3.PacketPlayOutOpenSignEditor;
import net.minecraft.server.v1_16_R3.PacketPlayOutSpawnEntity;
import net.minecraft.server.v1_16_R3.PacketPlayOutWorldEvent;
import net.minecraft.server.v1_16_R3.ResourceKey;
import net.minecraft.server.v1_16_R3.World;
import net.minecraft.server.v1_16_R3.Vec3D;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_16_R3.CraftServer;
import org.bukkit.craftbukkit.v1_16_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_16_R3.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Field;

public class NMS_1_16_R3 implements NMSAccess {
    @Override
    public int getPing(Player player) {
        CraftPlayer craftPlayer = (CraftPlayer) player;
        return (int) (craftPlayer.getHandle().ping * NMSProvider.pingMultiplier);
    }

    @Override
    public Object getChannel(Player player) {
        Field field = FieldUtils.getField(NetworkManager.class, "channel");
        CraftPlayer craftPlayer = (CraftPlayer) player;
        NetworkManager networkManager = craftPlayer.getHandle().playerConnection.networkManager;
        return FieldUtils.getValue(field, networkManager);
    }

    @Override
    public void sendJsonMessage(Player player, String json) {
        try {
            IChatMutableComponent iChatMutableComponent = ChatSerializer.a(json);
            ((CraftPlayer) player).getHandle().playerConnection.sendPacket(
                    new PacketPlayOutChat(iChatMutableComponent, ChatMessageType.CHAT, player.getUniqueId()));
        } catch (Exception ignored) {
            Bukkit.getLogger().warning("StrikePractice >> Failed to parse IChatBaseComponent: "
                    + this.getClass().getName());
        }
    }

    @Override
    public void openSignEditor(Player player, Location location) {
        Location targetLocation = player.getLocation();
        BlockPosition blockPosition =
                new BlockPosition(targetLocation.getX(), targetLocation.getY(), targetLocation.getZ());
        PacketPlayOutOpenSignEditor packetPlayOutOpenSignEditor = new PacketPlayOutOpenSignEditor(blockPosition);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packetPlayOutOpenSignEditor);
    }

    @Override
    public SignUpdate getSignUpdate(Object packet) {
        PacketPlayInUpdateSign packetPlayInUpdateSign = (PacketPlayInUpdateSign) packet;
        BlockPosition blockPosition = packetPlayInUpdateSign.b();
        String[] parts = packetPlayInUpdateSign.c();
        return new SignUpdate(new Location(Bukkit.getWorlds().get(0),
                blockPosition.getX(), blockPosition.getY(), blockPosition.getZ()), parts);
    }

    @Override
    public void breakBlockWithAnimation(final Block block, final int progress) {
        final ResourceKey<World> resourceKey = ((CraftWorld) block.getWorld()).getHandle().getDimensionKey();
        final DedicatedPlayerList dedicatedPlayerList = ((CraftServer) Bukkit.getServer()).getHandle();
        if (progress < 1) {
            for (int index = 0; index < 10; index++) {
                dedicatedPlayerList.sendPacketNearby(null, block.getLocation().getX(), block.getLocation().getY(),
                        block.getLocation().getZ(), 120.0, resourceKey, new PacketPlayOutBlockBreakAnimation(1,
                        new BlockPosition(block.getX(), block.getY(), block.getZ()), index));
            }
            dedicatedPlayerList.sendPacketNearby(null, block.getLocation().getX(), block.getLocation().getY(),
                    block.getLocation().getZ(), 120.0, resourceKey, new PacketPlayOutWorldEvent(2001,
                    new BlockPosition(block.getX(), block.getY(), block.getZ()), block.getType().getId(), false));
            block.setType(Material.AIR);
        } else {
            (new BukkitRunnable() {
                double stage = 0.0;

                final double step = (double) (progress / 10);

                public void run() {
                    for (int index = 0; index < this.step; index++) {
                        dedicatedPlayerList.sendPacketNearby(null, block.getLocation().getX(),
                                block.getLocation().getY(), block.getLocation().getZ(),
                                120.0, resourceKey, new PacketPlayOutBlockBreakAnimation(1,
                                new BlockPosition(block.getX(), block.getY(), block.getZ()), (int) this.stage));
                        this.stage = this.stage + this.step;
                    }
                    if (!(this.stage >= 10.0)) {
                        return;
                    }

                    dedicatedPlayerList.sendPacketNearby(null, block.getLocation().getX(),
                            block.getLocation().getY(), block.getLocation().getZ(),
                            120.0, resourceKey, new PacketPlayOutWorldEvent(2001, new BlockPosition(
                            block.getX(), block.getY(), block.getZ()), block.getType().getId(), false));
                    block.setType(Material.AIR);
                    this.cancel();
                }
            }).runTaskTimer(StrikePractice.getInstance(), 0L, 1L);
        }
    }

    @Override
    public int getVersion(Player player) {
        return 0;
    }

    @Override
    public void strikeLightning(Player player, Location location) {
        EntityLightning entityLightning =
                new EntityLightning(EntityTypes.LIGHTNING_BOLT, ((CraftWorld) player.getWorld()).getHandle());
        Vec3D vec3D = new Vec3D(0.0, 0.0, 0.0);
        PacketPlayOutSpawnEntity packetPlayOutSpawnEntity = new PacketPlayOutSpawnEntity(entityLightning.getId(),
                entityLightning.getUniqueID(), location.getBlockX(), location.getBlockY(),
                location.getBlockZ(), 0.0F, 0.0F, EntityTypes.LIGHTNING_BOLT, 0, vec3D);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packetPlayOutSpawnEntity);
    }

    @Override
    public String getLanguage(Player player) {
        return ((CraftPlayer) player).getHandle().locale;
    }

    @Override
    public void sendKnockback(Player player, double x, double y, double z) {
        PacketPlayOutEntityVelocity packetPlayOutEntityVelocity =
                new PacketPlayOutEntityVelocity(player.getEntityId(), new Vec3D(x, y, z));
        CraftPlayer craftPlayer = (CraftPlayer) player;
        craftPlayer.getHandle().playerConnection.sendPacket(packetPlayOutEntityVelocity);
    }

    @Override
    public void clearArrows(Player player) {
        ((CraftPlayer) player).getHandle().getDataWatcher()
                .set(new DataWatcherObject(10, DataWatcherRegistry.i), true);
    }

    @Override
    public void moveEntity(Entity entity, float yaw, float pitch) {}

    @Override
    public void playDamageParticles(Damage damage, Location location) {
        if (!(damage.isSharpness() || damage.isCritical())) {
            return;
        }

        location.getWorld().getNearbyEntities(location, 16.0, 16.0, 16.0).stream()
                .filter(Player.class::isInstance).map(Player.class::cast).forEach(player -> {
            if (damage.isCritical()) {
                player.spawnParticle(Particle.CRIT, location, 12);
            }
            if (damage.isSharpness()) {
                player.spawnParticle(Particle.CRIT_MAGIC, location, 12);
            }
        });
    }
}
