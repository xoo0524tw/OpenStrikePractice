package ga.strikepractice.clients;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.CheckedFailure;
import ga.strikepractice.utils.SPDebugger;

import net.badlion.timers.api.Timer;
import net.badlion.timers.api.TimerApi;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class ClientManager {
    private final List<ClientManager.Client> clients = new ArrayList<>();

    public final void registerClients() {
        this.registerClient(new ClientManager.Client() {
            @Override
            public boolean isEnabled() {
                if (!this.isConfigEnabled()) {
                    return false;
                }
                if (Bukkit.getPluginManager().getPlugin("BadlionClientTimerAPI") == null) {
                    Bukkit.getLogger().warning(
                            "Download BadlionClientTimerAPI to support cooldowns for BAC. https://github.com/BadlionNetwork/BadlionClientTimerAPI/releases");
                    return false;
                }
                return true;
            }

            @Override
            public void sendCooldown(Player player, String cooldownName, Material material, long duration) {
                checkNotNullParameter(player, "p");
                checkNotNullParameter(material, "material");
                TimerApi timerApi = TimerApi.getInstance();
                Timer timer = timerApi.createTimeTimer(new ItemStack(material),
                        false, duration, TimeUnit.MILLISECONDS);
                timer.addReceiver(player);
            }

            @Override
            public String getName() {
                return "badlion";
            }

            @Override
            public void enable(StrikePractice plugin) {
                ClientManager.Client.DefaultImpls.enable(this, plugin);
            }

            @Override
            public boolean isConfigEnabled() {
                return ClientManager.Client.DefaultImpls.isConfigEnabled(this);
            }
        });
        this.registerClient(new ClientManager.Client() {
            private final String lunarChannel = "Lunar-Client";

            @Override
            public void enable(StrikePractice plugin) {
                checkNotNullParameter(plugin, "plugin");
                Messenger messenger = plugin.getServer().getMessenger();
                messenger.registerOutgoingPluginChannel((Plugin) plugin, this.lunarChannel);
                messenger.registerIncomingPluginChannel((Plugin) plugin, this.lunarChannel,
                        ClientManager.PluginMessageHandler.INSTANCE);
            }

            @Override
            public void sendCooldown(Player player, String cooldownName, Material material, long duration) {
                checkNotNullParameter(player, "p");
                checkNotNullParameter(material, "material");
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try {
                    byteArrayOutputStream.write(3);
                    byteArrayOutputStream.write(WriterUtil.writeString(cooldownName));
                    byteArrayOutputStream.write(WriterUtil.writeLong(duration));
                    byteArrayOutputStream.write(WriterUtil.writeInt(material.getId()));
                    byteArrayOutputStream.close();
                } catch (java.io.IOException ioException) {
                    throw CheckedFailure.propagate(ioException);
                }
                player.sendPluginMessage((Plugin) StrikePractice.getInstance(),
                        this.lunarChannel, byteArrayOutputStream.toByteArray());
            }

            @Override
            public String getName() {
                return "lunar";
            }

            @Override
            public boolean isEnabled() {
                return ClientManager.Client.DefaultImpls.isEnabled(this);
            }

            @Override
            public boolean isConfigEnabled() {
                return ClientManager.Client.DefaultImpls.isConfigEnabled(this);
            }
        });
    }

    private final void registerClient(ClientManager.Client client) {
        if (!client.isEnabled()) {
            return;
        }

        try {
            StrikePractice plugin = StrikePractice.getInstance();
            client.enable(plugin);
            this.clients.add(client);
            Bukkit.getLogger().info("Registered client cooldowns for " + client.getName() + "-client");
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to enable module for " + client.getName() + " client cooldowns. ");
            if (SPDebugger.Companion.getDEBUG()) {
                failure.printStackTrace();
            }
        }
    }

    public final void sendCooldown(Player player, String cooldownName, Material material, long duration) {
        checkNotNullParameter(player, "p");
        checkNotNullParameter(material, "material");
        for (ClientManager.Client client : this.clients) {
            try {
                client.sendCooldown(player, cooldownName, material, duration);
            } catch (Exception failure) {
                Bukkit.getLogger().warning("Failed to send cooldown with " + client.getName()
                        + " implementation. Disable it in the config if this continues.");
                failure.printStackTrace();
            }
        }
    }

    private interface Client {
        void enable(StrikePractice plugin);

        void sendCooldown(Player player, String cooldownName, Material material, long duration);

        String getName();

        boolean isEnabled();

        boolean isConfigEnabled();

        final class DefaultImpls {
            public static void enable(ClientManager.Client client, StrikePractice plugin) {
                checkNotNullParameter(plugin, "plugin");
            }

            public static boolean isEnabled(ClientManager.Client client) {
                return client.isConfigEnabled();
            }

            public static boolean isConfigEnabled(ClientManager.Client client) {
                Boolean clientCooldowns = StrikePractice.getInstance().getConfiguration()
                        .getBoolean("client-cooldowns." + client.getName());
                return clientCooldowns;
            }
        }
    }

    private static final class PluginMessageHandler implements PluginMessageListener {
        public static final ClientManager.PluginMessageHandler INSTANCE = new ClientManager.PluginMessageHandler();

        public void onPluginMessageReceived(String channel, Player player, byte[] bytes) {
            checkNotNullParameter(channel, "s");
            checkNotNullParameter(player, "player");
            checkNotNullParameter(bytes, "bytes");
        }
    }
}
