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

    public WinnerCommands(StrikePractice instance) {
        plugin = instance;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        if (!(event.getWinner() != null && event.getLoser() != null)) {
            return;
        }

        runWinnerCommands(event.getFight().getKit().isElo() ? "ranked" : "unranked",
                event.getWinner(), event.getFight(), event.getLoser().getName());
    }

    @EventHandler
    public void onPartyFFAEnd(PartyFFAEndEvent event) {
        runWinnerCommands("party-ffa", event.getWinner(), event.getFight(), "");
    }

    @EventHandler
    public void onPartyVsPartyEnd(PartyVsPartyEndEvent event) {
        if (event.getWinner() == null) {
            return;
        }

        for (Player player : event.getWinner().getPlayers()) {
            runWinnerCommands("party-vs-party", player, event.getFight(), "");
        }
    }

    @EventHandler
    public void onPartySplitEnd(PartySplitEndEvent event) {
        for (String playerName : event.getWinners()) {
            Player player = Bukkit.getPlayer(playerName);
            if (player != null) {
                runWinnerCommands("party-split", player, event.getFight(), "");
            }
        }
    }

    private static void runWinnerCommands(String eventName, Player player, Fight fight, String prefix) {
        for (String command : plugin.getConfiguration().getStringList("winner-commands." + eventName)) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), plugin.getPlaceholders()
                    .replacePlaceholders(player, command, "", true).replace("<player>", player.getName())
                    .replace("<winner>", player.getName()).replace("<opponent>", prefix)
                    .replace("<loser>", prefix).replace("<kit>", fight.getKit().getFancyName())
                    .replace("<raw_kit>", fight.getKit().getName()));
        }
    }

    public static class BotFightListener implements Listener {
        @EventHandler
        public void onBotDuelEnd(BotDuelEndEvent event) {
            if (event.getWinnerType() != BotDuelEndEvent.WinnerType.PLAYER) {
                return;
            }

            WinnerCommands.runWinnerCommands("bot-duel", event.getPlayer(),
                    event.getFight(), event.getBot() != null ? event.getBot().getName() : "");
        }

        @EventHandler
        public void onPartyVsBotsEnd(PartyVsBotsEndEvent event) {
            if (event.getWinners() != PartyVsBotsEndEvent.Winners.PLAYERS) {
                return;
            }

            for (Player player : event.getParty().getPlayers()) {
                WinnerCommands.runWinnerCommands("party-bots", player, event.getFight(), "");
            }
        }
    }
}
