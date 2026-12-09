package ga.strikepractice.packetlistener.channel.newer;

import ga.strikepractice.packetlistener.PacketEvent;
import ga.strikepractice.packetlistener.listener.PacketListener;
import ga.strikepractice.packetlistener.listener.PacketListenerManager;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;

import org.bukkit.entity.Player;

public class CHandlerNewer extends ChannelDuplexHandler {

    private final Player player;

    public CHandlerNewer(Player var1) {
        this.player = var1;
    }

    public void write(ChannelHandlerContext var1, Object var2, ChannelPromise var3)
            throws Exception {
        PacketEvent var4 = new PacketEvent(this.player, var2);
        try {
            for (PacketListener var6 : PacketListenerManager.listeners) {
                var6.onPacketOut(var4);
            }
        } catch (Exception var7) {
            var7.printStackTrace();
        }
        if (var2 != null && !var4.isCancelled()) {
            super.write(var1, var2, var3);
        }
    }

    public void channelRead(ChannelHandlerContext var1, Object var2) throws Exception {
        PacketEvent var3 = new PacketEvent(this.player, var2);
        try {
            for (PacketListener var5 : PacketListenerManager.listeners) {
                var5.onPacketIn(var3);
            }
        } catch (Exception var6) {
            var6.printStackTrace();
        }
        if (var2 != null && !var3.isCancelled()) {
            super.channelRead(var1, var2);
        }
    }
}
