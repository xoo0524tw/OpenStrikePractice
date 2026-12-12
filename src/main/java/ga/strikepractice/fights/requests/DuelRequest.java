package ga.strikepractice.fights.requests;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.duel.Duel;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

@APIClass
public class DuelRequest implements FightRequest {
    private final long startTime = System.currentTimeMillis();
    private static final int seconds = 30;
    private final String dueler;
    private final String dueled;
    private final Duel duel;

    public DuelRequest(Player challenger, Player opponent, Duel duel) {
        this.dueler = challenger.getName();
        this.dueled = opponent.getName();
        this.duel = duel;
    }

    @Override
    public boolean hasExpired() {
        return this.startTime / 1000L + 30L < System.currentTimeMillis() / 1000L;
    }

    @Override
    public Fight getFight() {
        return this.duel;
    }

    public String getDueled() {
        return this.dueled;
    }

    public String getDueler() {
        return this.dueler;
    }

    public Player getPlayerDueled() {
        return Bukkit.getPlayer(this.getDueled());
    }

    public Player getPlayerDueler() {
        return Bukkit.getPlayer(this.getDueler());
    }
}
