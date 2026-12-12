package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.matchrecorder.Damage;
import ga.strikepractice.utils.reflect.FieldUtils;
import ga.strikepractice.utils.signgui.SignUpdate;

import net.minecraft.server.v1_13_R2.BlockPosition;
import net.minecraft.server.v1_13_R2.DataWatcherObject;
import net.minecraft.server.v1_13_R2.DataWatcherRegistry;
import net.minecraft.server.v1_13_R2.EntityLightning;
import net.minecraft.server.v1_13_R2.IChatBaseComponent;
import net.minecraft.server.v1_13_R2.IChatBaseComponent.ChatSerializer;
import net.minecraft.server.v1_13_R2.NetworkManager;
import net.minecraft.server.v1_13_R2.PacketPlayInUpdateSign;
import net.minecraft.server.v1_13_R2.PacketPlayOutBlockBreakAnimation;
import net.minecraft.server.v1_13_R2.PacketPlayOutChat;
import net.minecraft.server.v1_13_R2.PacketPlayOutEntityVelocity;
import net.minecraft.server.v1_13_R2.PacketPlayOutOpenSignEditor;
import net.minecraft.server.v1_13_R2.PacketPlayOutSpawnEntityWeather;
import net.minecraft.server.v1_13_R2.PacketPlayOutWorldEvent;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_13_R2.CraftServer;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Field;

public class NMS_1_13_R2 implements NMSAccess {
    @Override
    public void moveEntity(Entity entity, float yaw, float pitch) {}

    @Override
    public void clearArrows(Player player) {
        ((CraftPlayer) player).getHandle().getDataWatcher()
                .set(new DataWatcherObject(10, DataWatcherRegistry.b), 0);
    }

    @Override
    public int getPing(Player player) {
        CraftPlayer craftPlayer = (CraftPlayer) player;
        return (int) (craftPlayer.getHandle().ping * NMSProvider.pingMultiplier);
    }

    @Override
    public void sendJsonMessage(Player player, String json) {
        try {
            IChatBaseComponent iChatBaseComponent = ChatSerializer.a(json);
            ((CraftPlayer) player).getHandle().playerConnection
                    .sendPacket(new PacketPlayOutChat(iChatBaseComponent));
        } catch (Exception ignored) {
            Bukkit.getLogger().warning("StrikePractice >> Failed to parse IChatBaseComponent: "
                    + this.getClass().getName());
        }
    }

    @Override
    public Object getChannel(Player player) {
        Field field = FieldUtils.getField(NetworkManager.class, "channel");
        CraftPlayer craftPlayer = (CraftPlayer) player;
        NetworkManager networkManager = craftPlayer.getHandle().playerConnection.networkManager;
        return FieldUtils.getValue(field, networkManager);
    }

    @Override
    public void openSignEditor(Player player, Location location) {
        BlockPosition blockPosition = new BlockPosition(((CraftPlayer) player).getHandle());
        PacketPlayOutOpenSignEditor packetPlayOutOpenSignEditor = new PacketPlayOutOpenSignEditor(blockPosition);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packetPlayOutOpenSignEditor);
    }

    @Override
    public SignUpdate getSignUpdate(Object packet) {
        PacketPlayInUpdateSign packetPlayInUpdateSign = (PacketPlayInUpdateSign) packet;
        BlockPosition blockPosition = packetPlayInUpdateSign.b();
        String[] parts = packetPlayInUpdateSign.c();
        return new SignUpdate(new Location((World) Bukkit.getWorlds().get(0),
                blockPosition.getX(), blockPosition.getY(), blockPosition.getZ()), parts);
    }

    @Override
    public void breakBlockWithAnimation(final Block block, final int progress) {
        if (progress < 1) {
            for (int index = 0; index < 10; index++) {
                ((CraftServer) Bukkit.getServer()).getHandle().sendPacketNearby(null, block.getLocation().getX(),
                        block.getLocation().getY(), block.getLocation().getZ(), 120.0,
                        ((CraftWorld) block.getWorld()).getHandle().dimension, new PacketPlayOutBlockBreakAnimation(
                        1, new BlockPosition(block.getX(), block.getY(), block.getZ()), index));
            }
            ((CraftServer) Bukkit.getServer()).getHandle().sendPacketNearby(null,
                    block.getLocation().getX(), block.getLocation().getY(), block.getLocation().getZ(), 120.0,
                    ((CraftWorld) block.getWorld()).getHandle().dimension, new PacketPlayOutWorldEvent(2001,
                    new BlockPosition(block.getX(), block.getY(), block.getZ()), block.getType().getId(),
            false));
            block.setType(Material.AIR);
        } else {
            (new BukkitRunnable() {
                final double step = progress / 10.0;

                double stage = 0.0;

                public void run() {
                    for (int index = 0; index < this.step; index++) {
                        ((CraftServer) Bukkit.getServer()).getHandle().sendPacketNearby(null,
                                block.getLocation().getX(), block.getLocation().getY(),
                                block.getLocation().getZ(), 120.0, ((CraftWorld) block.getWorld())
                                .getHandle().dimension, new PacketPlayOutBlockBreakAnimation(1,
                        new BlockPosition(block.getX(), block.getY(), block.getZ()), (int) this.stage));
                        this.stage = this.stage + this.step;
                    }
                    if (!(this.stage >= 10.0)) {
                        return;
                    }

                    ((CraftServer) Bukkit.getServer()).getHandle().sendPacketNearby(null,
                            block.getLocation().getX(), block.getLocation().getY(), block.getLocation().getZ(),
                            120.0, ((CraftWorld) block.getWorld()).getHandle().dimension,
                            new PacketPlayOutWorldEvent(2001, new BlockPosition(block.getX(),
                    block.getY(), block.getZ()), block.getType().getId(), false));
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
        PacketPlayOutSpawnEntityWeather packetPlayOutSpawnEntityWeather = new PacketPlayOutSpawnEntityWeather(
                new EntityLightning(((CraftPlayer) player).getHandle().getWorld(),
                location.getBlockX(), location.getBlockY(), location.getBlockZ(), true, true));
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packetPlayOutSpawnEntityWeather);
    }

    @Override
    public String getLanguage(Player player) {
        return ((CraftPlayer) player).getHandle().locale;
    }

    @Override
    public void sendKnockback(Player player, double x, double y, double z) {
        PacketPlayOutEntityVelocity packetPlayOutEntityVelocity =
                new PacketPlayOutEntityVelocity(player.getEntityId(), x, y, z);
        CraftPlayer craftPlayer = (CraftPlayer) player;
        craftPlayer.getHandle().playerConnection.sendPacket(packetPlayOutEntityVelocity);
    }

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
