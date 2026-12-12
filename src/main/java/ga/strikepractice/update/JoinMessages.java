package ga.strikepractice.update;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;

import kotlin.collections.CollectionsKt;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.Map.Entry;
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
            Collection onlinePlayers = Bukkit.getOnlinePlayers();
            Iterable source = onlinePlayers;
            for (Object rawPlayer : source) {
                Player player = (Player) rawPlayer;
                JoinMessages.Companion companion = JoinMessages.Companion;
                companion.sendToPlayer(player);
            }
        }

        public final void sendToPlayer(Player p) {
            if (!(p.isOp() || PermissionsManager.hasPermission((CommandSender) p, Permission.UPDATE))) {
                return;
            }

            Map messages = this.getMessages();
            for (Entry entry : (Iterable<Entry>) (messages.entrySet())) {
                Entry otherEntry = entry;
                JoinMessages.MessageType[] messageTypes = new JoinMessages.MessageType[] {
                    JoinMessages.MessageType.UPDATE_AVAILABLE, JoinMessages.MessageType.CHANGELOG
                };
                if (CollectionsKt.listOf(messageTypes).contains(otherEntry.getValue())) {
                    Boolean notifyUpdates = StrikePractice.getInstance().getConfiguration()
                            .getBoolean("notify-updates");
                    if (!notifyUpdates) {
                        continue;
                    }
                }
                p.sendMessage((String) otherEntry.getKey());
                if (otherEntry.getValue() == JoinMessages.MessageType.ONE_TIME) {
                    JoinMessages.Companion.getMessages().remove(otherEntry.getKey());
                }
            }
        }
    }

    public enum MessageType {
        UPDATE_AVAILABLE, CHANGELOG, WARNING, ONE_TIME
    }
}
