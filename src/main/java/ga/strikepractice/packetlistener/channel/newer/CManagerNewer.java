package ga.strikepractice.packetlistener.channel.newer;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class CManagerNewer {

    private static boolean viaVersionLogged;

    private static CManagerNewer channelManager;

    private final StrikePractice plugin;

    public CManagerNewer(StrikePractice var1) {
        this.plugin = var1;
    }

    public static void register(StrikePractice var0) {
        channelManager = new CManagerNewer(var0);
        Bukkit.getPluginManager().registerEvents(channelManager.new JoinListener(), var0);
    }

    public void injectPlayer(Player var1) {
        try {
            Channel var2 = this.getChannel(var1);
            ChannelHandler var3 = var2.pipeline().get("STRIKEPRACTICE_PACKET_HANDLER");
            if (var3 == null) {
                var2.pipeline()
                        .addBefore(
                                "packet_handler",
                                "STRIKEPRACTICE_PACKET_HANDLER",
                                new CHandlerNewer(var1));
            }
        } catch (Exception var4) {
            if (!viaVersionLogged && Bukkit.getPluginManager().getPlugin("ViaVersion") != null) {
                SPDebugger.debug("Some StrikePractice features might not work due to ViaVersion!");
                viaVersionLogged = true;
            }
        }
    }

    public void unregisterPlayer(Player var1, boolean var2) {
        if (!var2) {
            Channel var3 = this.getChannel(var1);
            if (var3 != null) {
                ChannelHandler var4 = var3.pipeline().get("STRIKEPRACTICE_PACKET_HANDLER");
                if (var4 != null) {
                    var3.eventLoop()
                            .execute(() -> var3.pipeline().remove("STRIKEPRACTICE_PACKET_HANDLER"));
                }
            }
        }
    }

    public Channel getChannel(Object var1) {
        return (Channel) this.plugin.getNMSProvider().getAccess().getChannel((Player) var1);
    }

    public void injectAll() {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            this.injectPlayer(var2);
        }
    }

    public void unregisterAll() {
        try {
            for (Player var2 : Bukkit.getOnlinePlayers()) {
                this.unregisterPlayer(var2, false);
            }
        } catch (Exception var3) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Failed to unregister players. Probably safe to ignore.");
            var3.printStackTrace();
        }
    }

    public static CManagerNewer getChannelManager() {
        return channelManager;
    }

    class JoinListener implements Listener {

        @EventHandler
        public void onPlayerJoin(PlayerJoinEvent var1) {
            CManagerNewer.getChannelManager().injectPlayer(var1.getPlayer());
        }
    }
}
