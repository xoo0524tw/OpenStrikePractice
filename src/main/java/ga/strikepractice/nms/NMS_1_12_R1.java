package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.reflect.FieldUtils;
import ga.strikepractice.utils.signgui.SignUpdate;

import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.DataWatcherObject;
import net.minecraft.server.v1_12_R1.DataWatcherRegistry;
import net.minecraft.server.v1_12_R1.EntityLightning;
import net.minecraft.server.v1_12_R1.IChatBaseComponent;
import net.minecraft.server.v1_12_R1.IChatBaseComponent.ChatSerializer;
import net.minecraft.server.v1_12_R1.NetworkManager;
import net.minecraft.server.v1_12_R1.PacketPlayInUpdateSign;
import net.minecraft.server.v1_12_R1.PacketPlayOutBlockBreakAnimation;
import net.minecraft.server.v1_12_R1.PacketPlayOutChat;
import net.minecraft.server.v1_12_R1.PacketPlayOutEntityVelocity;
import net.minecraft.server.v1_12_R1.PacketPlayOutOpenSignEditor;
import net.minecraft.server.v1_12_R1.PacketPlayOutSpawnEntityWeather;
import net.minecraft.server.v1_12_R1.PacketPlayOutWorldEvent;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_12_R1.CraftServer;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Field;

public class NMS_1_12_R1 implements NMSAccess {
    @Override
    public void moveEntity(Entity var1, float var2, float var3) {}

    @Override
    public void clearArrows(Player var1) {
        ((CraftPlayer) var1)
                .getHandle()
                .getDataWatcher()
                .set(new DataWatcherObject(10, DataWatcherRegistry.b), 0);
    }

    @Override
    public int getPing(Player var1) {
        CraftPlayer var2 = (CraftPlayer) var1;
        return (int) (var2.getHandle().ping * NMSProvider.pingMultiplier);
    }

    @Override
    public void sendJsonMessage(Player var1, String var2) {
        try {
            IChatBaseComponent var3 = ChatSerializer.a(var2);
            ((CraftPlayer) var1)
                    .getHandle()
                    .playerConnection
                    .sendPacket(new PacketPlayOutChat(var3));
        } catch (Exception var4) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Failed to parse IChatBaseComponent: "
                                    + this.getClass().getName());
        }
    }

    @Override
    public Object getChannel(Player var1) {
        Field var2 = FieldUtils.getField(NetworkManager.class, "channel");
        CraftPlayer var3 = (CraftPlayer) var1;
        NetworkManager var4 = var3.getHandle().playerConnection.networkManager;
        return FieldUtils.getValue(var2, var4);
    }

    @Override
    public void openSignEditor(Player var1, Location var2) {
        BlockPosition var3 = new BlockPosition(((CraftPlayer) var1).getHandle());
        PacketPlayOutOpenSignEditor var4 = new PacketPlayOutOpenSignEditor(var3);
        ((CraftPlayer) var1).getHandle().playerConnection.sendPacket(var4);
    }

    @Override
    public SignUpdate getSignUpdate(Object var1) {
        PacketPlayInUpdateSign var2 = (PacketPlayInUpdateSign) var1;
        BlockPosition var3 = var2.a();
        String[] var4 = var2.b();
        return new SignUpdate(
                new Location(
                        (World) Bukkit.getWorlds().get(0), var3.getX(), var3.getY(), var3.getZ()),
                var4);
    }

    @Override
    public void breakBlockWithAnimation(final Block var1, final int var2) {
        if (var2 < 1) {
            for (int var3 = 0; var3 < 10; var3++) {
                ((CraftServer) Bukkit.getServer())
                        .getHandle()
                        .sendPacketNearby(
                                null,
                                var1.getLocation().getX(),
                                var1.getLocation().getY(),
                                var1.getLocation().getZ(),
                                120.0,
                                ((CraftWorld) var1.getWorld()).getHandle().dimension,
                                new PacketPlayOutBlockBreakAnimation(
                                        1,
                                        new BlockPosition(var1.getX(), var1.getY(), var1.getZ()),
                                        var3));
            }
            ((CraftServer) Bukkit.getServer())
                    .getHandle()
                    .sendPacketNearby(
                            null,
                            var1.getLocation().getX(),
                            var1.getLocation().getY(),
                            var1.getLocation().getZ(),
                            120.0,
                            ((CraftWorld) var1.getWorld()).getHandle().dimension,
                            new PacketPlayOutWorldEvent(
                                    2001,
                                    new BlockPosition(var1.getX(), var1.getY(), var1.getZ()),
                                    var1.getTypeId(),
                                    false));
            var1.setType(Material.AIR);
        } else {
            (new BukkitRunnable() {

                        double stage = 0.0;

                        final double step = (double) (var2 / 10);

                        public void run() {
                            for (int var1x = 0; var1x < this.step; var1x++) {
                                ((CraftServer) Bukkit.getServer())
                                        .getHandle()
                                        .sendPacketNearby(
                                                null,
                                                var1.getLocation().getX(),
                                                var1.getLocation().getY(),
                                                var1.getLocation().getZ(),
                                                120.0,
                                                ((CraftWorld) var1.getWorld())
                                                        .getHandle()
                                                        .dimension,
                                                new PacketPlayOutBlockBreakAnimation(
                                                        1,
                                                        new BlockPosition(
                                                                var1.getX(),
                                                                var1.getY(),
                                                                var1.getZ()),
                                                        (int) this.stage));
                                this.stage = this.stage + this.step;
                            }
                            if (this.stage >= 10.0) {
                                ((CraftServer) Bukkit.getServer())
                                        .getHandle()
                                        .sendPacketNearby(
                                                null,
                                                var1.getLocation().getX(),
                                                var1.getLocation().getY(),
                                                var1.getLocation().getZ(),
                                                120.0,
                                                ((CraftWorld) var1.getWorld())
                                                        .getHandle()
                                                        .dimension,
                                                new PacketPlayOutWorldEvent(
                                                        2001,
                                                        new BlockPosition(
                                                                var1.getX(),
                                                                var1.getY(),
                                                                var1.getZ()),
                                                        var1.getTypeId(),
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
        PacketPlayOutSpawnEntityWeather var3 =
                new PacketPlayOutSpawnEntityWeather(
                        new EntityLightning(
                                ((CraftPlayer) var1).getHandle().getWorld(),
                                var2.getBlockX(),
                                var2.getBlockY(),
                                var2.getBlockZ(),
                                true,
                                true));
        ((CraftPlayer) var1).getHandle().playerConnection.sendPacket(var3);
    }

    @Override
    public String getLanguage(Player var1) {
        return ((CraftPlayer) var1).getHandle().locale;
    }

    @Override
    public void sendKnockback(Player var1, double var2, double var4, double var6) {
        PacketPlayOutEntityVelocity var8 =
                new PacketPlayOutEntityVelocity(var1.getEntityId(), var2, var4, var6);
        CraftPlayer var9 = (CraftPlayer) var1;
        var9.getHandle().playerConnection.sendPacket(var8);
    }
}
