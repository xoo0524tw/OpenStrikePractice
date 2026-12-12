package ga.strikepractice.fights;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.ref.WeakReference;
import java.util.UUID;

public final class WrappedPlayer {
    private String name;
    private final UUID uuid;
    private transient WeakReference<Player> playerRef;

    public WrappedPlayer(Player player) {
        this.name = player.getName();
        this.uuid = player.getUniqueId();
        this.playerRef = new WeakReference<>(player);
    }

    public WrappedPlayer(String name, UUID uuid) {
        this.name = name;
        this.uuid = uuid;
        this.playerRef = new WeakReference<>(Bukkit.getPlayer(uuid));
    }

    public String getName() {
        Player player = this.getPlayer();
        return player != null ? (this.name = player.getName()) : this.name;
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public Player getPlayer() {
        Player player = this.playerRef.get();
        if (player == null) {
            player = Bukkit.getPlayer(this.uuid);
            this.playerRef = new WeakReference<>(player);
        }
        return player;
    }

    public Player getPlayerOrThrow() {
        Player player = this.getPlayer();
        if (player == null) {
            throw new IllegalStateException("Player is not online: " + this.uuid);
        }
        return player;
    }

    public boolean isOnline() {
        return this.getPlayer() != null && this.getPlayer().isOnline();
    }
}
