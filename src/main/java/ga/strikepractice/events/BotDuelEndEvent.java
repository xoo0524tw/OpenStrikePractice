package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.fights.botduel.BotDuel;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.entity.Player;

@APIClass
public class BotDuelEndEvent extends FightEndEvent {
    private final Player player;
    private final PracticeBot bot;
    private final String winner;
    private final BotDuelEndEvent.WinnerType winnerType;

    public BotDuelEndEvent(BotDuel botDuel, Player player, PracticeBot bot,
            String winner, BotDuelEndEvent.WinnerType winnerType) {
        super(botDuel);
        this.winnerType = winnerType;
        this.player = player;
        this.bot = bot;
        this.winner = winner;
    }

    public NPC getBot() {
        return this.bot.getNPC();
    }

    public Player getPlayer() {
        return this.player;
    }

    public String getWinner() {
        return this.winner;
    }

    public String getLoser() {
        return this.winnerType == BotDuelEndEvent.WinnerType.BOT ? this.player.getName() : this.getBot().getName();
    }

    public BotDuelEndEvent.WinnerType getWinnerType() {
        return this.winnerType;
    }

    public BotDuel getFight() {
        return (BotDuel) super.getFight();
    }

    @APIClass
    public enum WinnerType {
        BOT, PLAYER
    }
}
