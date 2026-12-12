package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.BotDuelStartEvent;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.DuelStartEvent;
import ga.strikepractice.events.PartyFFAEndEvent;
import ga.strikepractice.events.PartyFFAStartEvent;
import ga.strikepractice.events.PartySplitEndEvent;
import ga.strikepractice.events.PartySplitStartEvent;
import ga.strikepractice.events.PartyVsBotsEndEvent;
import ga.strikepractice.events.PartyVsBotsStartEvent;
import ga.strikepractice.events.PartyVsPartyEndEvent;
import ga.strikepractice.events.PartyVsPartyStartEvent;
import ga.strikepractice.utils.PlayerUtil;

import kotlin.text.Regex;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class FightStartEndCommands implements Listener {
    public static final FightStartEndCommands.CommandContext Companion = new FightStartEndCommands.CommandContext();

    private static final StrikePractice plugin = StrikePractice.getInstance();

    private static List<String> startCommands;
    private static List<String> endCommands;

    @EventHandler
    public final void onDuelStart(DuelStartEvent event) {
        FightStartEndCommands.CommandContext commandContext = Companion;
        Player player1 = event.getPlayer1();
        commandContext.executeStartCommands(player1);
        commandContext = Companion;
        player1 = event.getPlayer2();
        commandContext.executeStartCommands(player1);
    }

    @EventHandler
    public final void onPartyFFAStart(PartyFFAStartEvent event) {
        List<Player> partyPlayers = event.getParty().getPlayers();
        Iterable<Player> commandTargets = partyPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onPartySplitStart(PartySplitStartEvent event) {
        List<Player> partyPlayers = event.getParty().getPlayers();
        Iterable<Player> commandTargets = partyPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onPartyVsPartyStart(PartyVsPartyStartEvent event) {
        List<Player> challengerPlayers = event.getChallangerParty().getPlayers();
        Iterable<Player> commandTargets = challengerPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
        challengerPlayers = event.getEnemyParty().getPlayers();
        commandTargets = challengerPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent event) {
        Player player = PlayerUtil.getPlayer(event.getFight().getP1());
        if (player != null) {
            Player targetPlayer = player;
            Companion.executeEndCommands(targetPlayer);
        }
        player = PlayerUtil.getPlayer(event.getFight().getP2());
        if (player != null) {
            Player targetPlayer = player;
            Companion.executeEndCommands(targetPlayer);
        }
    }

    @EventHandler
    public final void onPartyFFAEnd(PartyFFAEndEvent event) {
        List<Player> partyPlayers = event.getParty().getPlayers();
        Iterable<Player> commandTargets = partyPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartySplitEnd(PartySplitEndEvent event) {
        List<Player> partyPlayers = event.getParty().getPlayers();
        Iterable<Player> commandTargets = partyPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartyVsPartyEnd(PartyVsPartyEndEvent event) {
        List<Player> firstPartyPlayers = event.getFight().p1.getPlayers();
        Iterable<Player> commandTargets = firstPartyPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
        firstPartyPlayers = event.getFight().p2.getPlayers();
        commandTargets = firstPartyPlayers;
        for (Object participant : commandTargets) {
            Player player = (Player) participant;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
    }

    public static final void executeStartCommands(Player player) {
        Companion.executeStartCommands(player);
    }

    public static final void executeEndCommands(Player player) {
        Companion.executeEndCommands(player);
    }

    public static final class BotFightListener implements Listener {
        @EventHandler
        public final void onPartyVsBotsEnd(PartyVsBotsEndEvent event) {
            List<Player> partyPlayers = event.getParty().getPlayers();
            Iterable<Player> commandTargets = partyPlayers;
            for (Object participant : commandTargets) {
                Player player = (Player) participant;
                FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
                companion.executeEndCommands(player);
            }
        }

        @EventHandler
        public final void onBotDuelEnd(BotDuelEndEvent event) {
            FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
            Player player = event.getPlayer();
            companion.executeEndCommands(player);
        }

        @EventHandler
        public final void onPartyVsBotsStart(PartyVsBotsStartEvent event) {
            List<Player> partyPlayers = event.getParty().getPlayers();
            Iterable<Player> commandTargets = partyPlayers;
            for (Object participant : commandTargets) {
                Player player = (Player) participant;
                FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
                companion.executeStartCommands(player);
            }
        }

        @EventHandler
        public final void onBotDuelStart(BotDuelStartEvent event) {
            FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
            Player player = event.getPlayer();
            companion.executeStartCommands(player);
        }
    }

    public static final class CommandContext {
        private CommandContext() {}

        public final void executeStartCommands(final Player player) {
            (new BukkitRunnable() {
                public void run() {
                    if (FightStartEndCommands.startCommands == null) {
                        FightStartEndCommands.startCommands = FightStartEndCommands.plugin.getConfiguration()
                                .getStringList("fight-start-commands").stream().collect(Collectors.toList());
                    }
                    List<String> startCommands = FightStartEndCommands.startCommands;
                    Objects.requireNonNull(startCommands);
                    for (String command : (Iterable<String>) (startCommands)) {
                        FightStartEndCommands.Companion.executeCommand(command, player);
                    }
                }
            }).runTaskLater((Plugin) FightStartEndCommands.plugin, 4L);
        }

        public final void executeEndCommands(Player player) {
            if (FightStartEndCommands.endCommands == null) {
                FightStartEndCommands.endCommands = FightStartEndCommands.plugin.getConfiguration()
                        .getStringList("fight-end-commands").stream().collect(Collectors.toList());
            }
            List<String> endCommands = FightStartEndCommands.endCommands;
            Objects.requireNonNull(endCommands);
            for (String command : (Iterable<String>) (endCommands)) {
                this.executeCommand(command, player);
            }
        }

        private final void executeCommand(String command, Player player) {
            String registeredCommand = command;
            boolean prefixed = this.containsAnyPrefix(command, new String[] {"console command:", "console cmd:"})
                    || !this.containsAnyPrefix(command, new String[] {"player command:", "player cmd:"});
            String[] parts = new String[] {
                "console command:", "console cmd:", "player command:", "player cmd:"
            };
            registeredCommand = this.stripPrefixes(registeredCommand, parts);
            String placeholders = FightStartEndCommands.plugin.getPlaceholders()
                    .replacePlaceholders(player, registeredCommand, "", true);
            registeredCommand = placeholders.trim();
            if (prefixed) {
                if (registeredCommand.startsWith("/")) {
                    String commandBody = registeredCommand.substring(1);
                    registeredCommand = commandBody;
                }
                Bukkit.dispatchCommand((CommandSender) Bukkit.getConsoleSender(), registeredCommand);
            } else {
                if (!registeredCommand.startsWith("/")) {
                    registeredCommand = 47 + registeredCommand;
                }
                player.chat(registeredCommand);
            }
        }

        private final boolean containsAnyPrefix(String text, String[] prefixes) {
            int index = 0;
            for (int i = prefixes.length; index < i; index++) {
                String prefix = prefixes[index];
                if (text.contains(prefix)) {
                    return true;
                }
            }
            return false;
        }

        private final String stripPrefixes(String text, String[] prefixes) {
            String result = text;
            int index = 0;
            for (int i = prefixes.length; index < i; index++) {
                String prefix = prefixes[index];
                StringBuilder builder = new StringBuilder().append("(?i)");
                String pattern = Pattern.quote(prefix);
                result = result.replace(builder.append(new Regex(pattern)).toString(), "");
            }
            return result;
        }
    }
}
