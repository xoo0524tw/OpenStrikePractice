package ga.strikepractice.fights;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.npc.CitizensNPC;

import org.bukkit.metadata.Metadatable;

import java.util.Collection;
import java.util.Locale;

@APIClass
public interface BotFight extends Fight {

    String difficulty();

    void setDifficulty(String var1);

    @Deprecated
    CitizensNPC.Difficulty getDifficulty();

    @Deprecated
    default void setDifficulty(CitizensNPC.Difficulty var1) {
        this.setDifficulty(var1.name().toLowerCase(Locale.ENGLISH));
    }

    void handleBotDeath(Metadatable var1);

    Collection<PracticeBot> getBots();
}
