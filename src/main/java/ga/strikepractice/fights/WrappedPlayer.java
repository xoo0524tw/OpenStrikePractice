package ga.strikepractice.fights;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.ref.WeakReference;
import java.util.UUID;

public final class WrappedPlayer {
    private String name;
    private final UUID uuid;
    private transient WeakReference<Player> playerRef;

    public WrappedPlayer(Player var1) {
        this.name = var1.getName();
        this.uuid = var1.getUniqueId();
        this.playerRef = new WeakReference<>(var1);
    }

    public WrappedPlayer(String var1, UUID var2) {
        this.name = var1;
        this.uuid = var2;
        this.playerRef = new WeakReference<>(Bukkit.getPlayer(var2));
    }

    public String getName() {
        Player var1 = this.getPlayer();
        return var1 != null ? (this.name = var1.getName()) : this.name;
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public Player getPlayer() {
        Player var1 = this.playerRef.get();
        if (var1 == null) {
            var1 = Bukkit.getPlayer(this.uuid);
            this.playerRef = new WeakReference<>(var1);
        }
        return var1;
    }

    public Player getPlayerOrThrow() {
        Player var1 = this.getPlayer();
        if (var1 == null) {
            throw new IllegalStateException("Player is not online: " + this.uuid);
        } else {
            return var1;
        }
    }

    public boolean isOnline() {
        return this.getPlayer() != null && this.getPlayer().isOnline();
    }
}
