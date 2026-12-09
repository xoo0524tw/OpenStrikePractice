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
import net.minecraft.server.v1_16_R3.Vec3D;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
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
    public int getPing(Player var1) {
        CraftPlayer var2 = (CraftPlayer) var1;
        return (int) (var2.getHandle().ping * NMSProvider.pingMultiplier);
    }

    @Override
    public Object getChannel(Player var1) {
        Field var2 = FieldUtils.getField(NetworkManager.class, "channel");
        CraftPlayer var3 = (CraftPlayer) var1;
        NetworkManager var4 = var3.getHandle().playerConnection.networkManager;
        return FieldUtils.getValue(var2, var4);
    }

    @Override
    public void sendJsonMessage(Player var1, String var2) {
        try {
            IChatMutableComponent var3 = ChatSerializer.a(var2);
            ((CraftPlayer) var1)
                    .getHandle()
                    .playerConnection
                    .sendPacket(
                            new PacketPlayOutChat(var3, ChatMessageType.CHAT, var1.getUniqueId()));
        } catch (Exception var4) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Failed to parse IChatBaseComponent: "
                                    + this.getClass().getName());
        }
    }

    @Override
    public void openSignEditor(Player var1, Location var2) {
        Location var3 = var1.getLocation();
        BlockPosition var4 = new BlockPosition(var3.getX(), var3.getY(), var3.getZ());
        PacketPlayOutOpenSignEditor var5 = new PacketPlayOutOpenSignEditor(var4);
        ((CraftPlayer) var1).getHandle().playerConnection.sendPacket(var5);
    }

    @Override
    public SignUpdate getSignUpdate(Object var1) {
        PacketPlayInUpdateSign var2 = (PacketPlayInUpdateSign) var1;
        BlockPosition var3 = var2.b();
        String[] var4 = var2.c();
        return new SignUpdate(
                new Location(
                        (World) Bukkit.getWorlds().get(0), var3.getX(), var3.getY(), var3.getZ()),
                var4);
    }

    @Override
    public void breakBlockWithAnimation(final Block var1, final int var2) {
        final ResourceKey var3 = ((CraftWorld) var1.getWorld()).getHandle().getDimensionKey();
        final DedicatedPlayerList var4 = ((CraftServer) Bukkit.getServer()).getHandle();
        if (var2 < 1) {
            for (int var5 = 0; var5 < 10; var5++) {
                var4.sendPacketNearby(
                        null,
                        var1.getLocation().getX(),
                        var1.getLocation().getY(),
                        var1.getLocation().getZ(),
                        120.0,
                        var3,
                        new PacketPlayOutBlockBreakAnimation(
                                1, new BlockPosition(var1.getX(), var1.getY(), var1.getZ()), var5));
            }
            var4.sendPacketNearby(
                    null,
                    var1.getLocation().getX(),
                    var1.getLocation().getY(),
                    var1.getLocation().getZ(),
                    120.0,
                    var3,
                    new PacketPlayOutWorldEvent(
                            2001,
                            new BlockPosition(var1.getX(), var1.getY(), var1.getZ()),
                            var1.getType().getId(),
                            false));
            var1.setType(Material.AIR);
        } else {
            (new BukkitRunnable() {

                        double stage = 0.0;

                        final double step = (double) (var2 / 10);

                        public void run() {
                            for (int var1x = 0; var1x < this.step; var1x++) {
                                var4.sendPacketNearby(
                                        null,
                                        var1.getLocation().getX(),
                                        var1.getLocation().getY(),
                                        var1.getLocation().getZ(),
                                        120.0,
                                        var3,
                                        new PacketPlayOutBlockBreakAnimation(
                                                1,
                                                new BlockPosition(
                                                        var1.getX(), var1.getY(), var1.getZ()),
                                                (int) this.stage));
                                this.stage = this.stage + this.step;
                            }
                            if (this.stage >= 10.0) {
                                var4.sendPacketNearby(
                                        null,
                                        var1.getLocation().getX(),
                                        var1.getLocation().getY(),
                                        var1.getLocation().getZ(),
                                        120.0,
                                        var3,
                                        new PacketPlayOutWorldEvent(
                                                2001,
                                                new BlockPosition(
                                                        var1.getX(), var1.getY(), var1.getZ()),
                                                var1.getType().getId(),
                                                false));
                                var1.setType(Material.AIR);
                                this.cancel();
                            }
                        }
                    })
                    .runTaskTimer(StrikePractice.getInstance(), 0L, 1L);
        }
    }

    @Override
    public int getVersion(Player var1) {
        return 0;
    }

    @Override
    public void strikeLightning(Player var1, Location var2) {
        EntityLightning var3 =
                new EntityLightning(
                        EntityTypes.LIGHTNING_BOLT, ((CraftWorld) var1.getWorld()).getHandle());
        Vec3D var4 = new Vec3D(0.0, 0.0, 0.0);
        PacketPlayOutSpawnEntity var5 =
                new PacketPlayOutSpawnEntity(
                        var3.getId(),
                        var3.getUniqueID(),
                        var2.getBlockX(),
                        var2.getBlockY(),
                        var2.getBlockZ(),
                        0.0F,
                        0.0F,
                        EntityTypes.LIGHTNING_BOLT,
                        0,
                        var4);
        ((CraftPlayer) var1).getHandle().playerConnection.sendPacket(var5);
    }

    @Override
    public String getLanguage(Player var1) {
        return ((CraftPlayer) var1).getHandle().locale;
    }

    @Override
    public void sendKnockback(Player var1, double var2, double var4, double var6) {
        PacketPlayOutEntityVelocity var8 =
                new PacketPlayOutEntityVelocity(var1.getEntityId(), new Vec3D(var2, var4, var6));
        CraftPlayer var9 = (CraftPlayer) var1;
        var9.getHandle().playerConnection.sendPacket(var8);
    }

    @Override
    public void clearArrows(Player var1) {
        ((CraftPlayer) var1)
                .getHandle()
                .getDataWatcher()
                .set(new DataWatcherObject(10, DataWatcherRegistry.i), true);
    }

    @Override
    public void moveEntity(Entity var1, float var2, float var3) {}

    @Override
    public void playDamageParticles(Damage var1, Location var2) {
        if (var1.isSharpness() || var1.isCritical()) {
            var2.getWorld().getNearbyEntities(var2, 16.0, 16.0, 16.0).stream()
                    .filter(Player.class::isInstance)
                    .map(Player.class::cast)
                    .forEach(
                            var2x -> {
                                if (var1.isCritical()) {
                                    var2x.spawnParticle(Particle.CRIT, var2, 12);
                                }
                                if (var1.isSharpness()) {
                                    var2x.spawnParticle(Particle.CRIT_MAGIC, var2, 12);
                                }
                            });
        }
    }
}
