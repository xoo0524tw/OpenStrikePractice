package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.PartyFFAEndEvent;
import ga.strikepractice.events.PartySplitEndEvent;
import ga.strikepractice.events.PartyVsBotsEndEvent;
import ga.strikepractice.events.PartyVsPartyEndEvent;
import ga.strikepractice.fights.Fight;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class WinnerCommands implements Listener {

    private static StrikePractice plugin;

    public WinnerCommands(StrikePractice var1) {
        plugin = var1;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent var1) {
        if (var1.getWinner() != null && var1.getLoser() != null) {
            runWinnerCommands(
                    var1.getFight().getKit().isElo() ? "ranked" : "unranked",
                    var1.getWinner(),
                    var1.getFight(),
                    var1.getLoser().getName());
        }
    }

    @EventHandler
    public void onPartyFFAEnd(PartyFFAEndEvent var1) {
        runWinnerCommands("party-ffa", var1.getWinner(), var1.getFight(), "");
    }

    @EventHandler
    public void onPartyVsPartyEnd(PartyVsPartyEndEvent var1) {
        if (var1.getWinner() != null) {
            for (Player var3 : var1.getWinner().getPlayers()) {
                runWinnerCommands("party-vs-party", var3, var1.getFight(), "");
            }
        }
    }

    @EventHandler
    public void onPartySplitEnd(PartySplitEndEvent var1) {
        for (String var3 : var1.getWinners()) {
            Player var4 = Bukkit.getPlayer(var3);
            if (var4 != null) {
                runWinnerCommands("party-split", var4, var1.getFight(), "");
            }
        }
    }

    private static void runWinnerCommands(String var0, Player var1, Fight var2, String var3) {
        for (String var5 : plugin.getConfiguration().getStringList("winner-commands." + var0)) {
            Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(),
                    plugin.getPlaceholders()
                            .replacePlaceholders(var1, var5, "", true)
                            .replace("<player>", var1.getName())
                            .replace("<winner>", var1.getName())
                            .replace("<opponent>", var3)
                            .replace("<loser>", var3)
                            .replace("<kit>", var2.getKit().getFancyName())
                            .replace("<raw_kit>", var2.getKit().getName()));
        }
    }

    public static class BotFightListener implements Listener {

        @EventHandler
        public void onBotDuelEnd(BotDuelEndEvent var1) {
            if (var1.getWinnerType() == BotDuelEndEvent.WinnerType.PLAYER) {
                WinnerCommands.runWinnerCommands(
                        "bot-duel",
                        var1.getPlayer(),
                        var1.getFight(),
                        var1.getBot() != null ? var1.getBot().getName() : "");
            }
        }

        @EventHandler
        public void onPartyVsBotsEnd(PartyVsBotsEndEvent var1) {
            if (var1.getWinners() == PartyVsBotsEndEvent.Winners.tY) {
                for (Player var3 : var1.getParty().getPlayers()) {
                    WinnerCommands.runWinnerCommands("party-bots", var3, var1.getFight(), "");
                }
            }
        }
    }
}
