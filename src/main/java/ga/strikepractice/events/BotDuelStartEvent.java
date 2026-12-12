package ga.strikepractice.events;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.fights.botduel.BotDuel;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.entity.Player;

@APIClass
public class BotDuelStartEvent extends FightStartEvent {
    private final Player player;
    private final PracticeBot bot;

    public BotDuelStartEvent(BotDuel botDuel, Player player, PracticeBot bot) {
        super(botDuel);
        this.player = player;
        this.bot = bot;
    }

    public NPC getBot() {
        return this.bot.getNPC();
    }

    public Player getPlayer() {
        return this.player;
    }

    public BotDuel getFight() {
        return (BotDuel) super.getFight();
    }
}
