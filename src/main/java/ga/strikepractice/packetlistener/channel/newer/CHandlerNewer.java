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

    public CHandlerNewer(Player player) {
        this.player = player;
    }

    public void write(ChannelHandlerContext channelHandlerContext, Object packet,
            ChannelPromise channelPromise) throws Exception {
        PacketEvent event = new PacketEvent(this.player, packet);
        try {
            for (PacketListener packetListener : PacketListenerManager.listeners) {
                packetListener.onPacketOut(event);
            }
        } catch (Exception failure) {
            failure.printStackTrace();
        }
        if (packet != null && !event.isCancelled()) {
            super.write(channelHandlerContext, packet, channelPromise);
        }
    }

    public void channelRead(ChannelHandlerContext channelHandlerContext, Object packet) throws Exception {
        PacketEvent event = new PacketEvent(this.player, packet);
        try {
            for (PacketListener packetListener : PacketListenerManager.listeners) {
                packetListener.onPacketIn(event);
            }
        } catch (Exception failure) {
            failure.printStackTrace();
        }
        if (packet != null && !event.isCancelled()) {
            super.channelRead(channelHandlerContext, packet);
        }
    }
}
