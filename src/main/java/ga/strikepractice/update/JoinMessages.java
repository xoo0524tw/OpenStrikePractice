package ga.strikepractice.update;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map.Entry;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class JoinMessages {
    public static final JoinMessages.Companion Companion = new JoinMessages.Companion();
    private static final Map<String, JoinMessages.MessageType> messages = new ConcurrentHashMap<>();

    public static final Map<String, JoinMessages.MessageType> getMessages() {
        return Companion.getMessages();
    }

    public static final void broadcastToOnlineAdmins() {
        Companion.broadcastToOnlineAdmins();
    }

    public static final class Companion {
        private Companion() {}

        public final Map<String, JoinMessages.MessageType> getMessages() {
            return JoinMessages.messages;
        }

        public final void broadcastToOnlineAdmins() {
            Collection<? extends Player> onlinePlayers = Bukkit.getOnlinePlayers();
            Iterable<? extends Player> recipients = onlinePlayers;
            for (Object recipient : recipients) {
                Player player = (Player) recipient;
                JoinMessages.Companion companion = JoinMessages.Companion;
                companion.sendToPlayer(player);
            }
        }

        public final void sendToPlayer(Player player) {
            if (!(player.isOp() || PermissionsManager.hasPermission((CommandSender) player, Permission.UPDATE))) {
                return;
            }

            Map<String, JoinMessages.MessageType> messages = this.getMessages();
            for (Entry<String, JoinMessages.MessageType> entry : messages.entrySet()) {
                JoinMessages.MessageType[] messageTypes = new JoinMessages.MessageType[] {
                    JoinMessages.MessageType.UPDATE_AVAILABLE, JoinMessages.MessageType.CHANGELOG
                };
                if (Arrays.asList(messageTypes).contains(entry.getValue())) {
                    Boolean notifyUpdates = StrikePractice.getInstance().getConfiguration()
                            .getBoolean("notify-updates");
                    if (!notifyUpdates) {
                        continue;
                    }
                }
                player.sendMessage(entry.getKey());
                if (entry.getValue() == JoinMessages.MessageType.ONE_TIME) {
                    JoinMessages.Companion.getMessages().remove(entry.getKey());
                }
            }
        }
    }

    public enum MessageType {
        UPDATE_AVAILABLE, CHANGELOG, WARNING, ONE_TIME
    }
}
