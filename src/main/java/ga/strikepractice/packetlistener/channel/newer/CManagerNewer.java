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

    public CManagerNewer(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public static void register(StrikePractice plugin) {
        channelManager = new CManagerNewer(plugin);
        Bukkit.getPluginManager().registerEvents(channelManager.new JoinListener(), plugin);
    }

    public void injectPlayer(Player player) {
        try {
            Channel channel = this.getChannel(player);
            ChannelHandler channelHandler = channel.pipeline().get("STRIKEPRACTICE_PACKET_HANDLER");
            if (channelHandler == null) {
                channel.pipeline().addBefore("packet_handler", "STRIKEPRACTICE_PACKET_HANDLER",
                        new CHandlerNewer(player));
            }
        } catch (Exception ignored) {
            if (!viaVersionLogged && Bukkit.getPluginManager().getPlugin("ViaVersion") != null) {
                SPDebugger.debug("Some StrikePractice features might not work due to ViaVersion!");
                viaVersionLogged = true;
            }
        }
    }

    public void unregisterPlayer(Player player, boolean skipRemoval) {
        if (skipRemoval) {
            return;
        }

        Channel channel = this.getChannel(player);
        if (channel == null) {
            return;
        }

        ChannelHandler channelHandler = channel.pipeline().get("STRIKEPRACTICE_PACKET_HANDLER");
        if (channelHandler == null) {
            return;
        }

        channel.eventLoop().execute(() -> channel.pipeline().remove("STRIKEPRACTICE_PACKET_HANDLER"));
    }

    public Channel getChannel(Object connection) {
        return (Channel) this.plugin.getNMSProvider().getAccess().getChannel((Player) connection);
    }

    public void injectAll() {
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.injectPlayer(onlinePlayer);
        }
    }

    public void unregisterAll() {
        try {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                this.unregisterPlayer(onlinePlayer, false);
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("StrikePractice >> Failed to unregister players. Probably safe to ignore.");
            failure.printStackTrace();
        }
    }

    public static CManagerNewer getChannelManager() {
        return channelManager;
    }

    class JoinListener implements Listener {
        @EventHandler
        public void onPlayerJoin(PlayerJoinEvent event) {
            CManagerNewer.getChannelManager().injectPlayer(event.getPlayer());
        }
    }
}
