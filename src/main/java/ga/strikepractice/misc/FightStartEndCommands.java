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

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class FightStartEndCommands implements Listener {
    public static final FightStartEndCommands.CommandContext Companion = new FightStartEndCommands.CommandContext();

    private static final StrikePractice plugin = StrikePractice.getInstance();

    private static List<String> startCommands;
    private static List<String> endCommands;

    @EventHandler
    public final void onDuelStart(DuelStartEvent event) {
        checkNotNullParameter(event, "e");
        Companion.executeStartCommands(event.getPlayer1());
        Companion.executeStartCommands(event.getPlayer2());
    }

    @EventHandler
    public final void onPartyFFAStart(PartyFFAStartEvent event) {
        checkNotNullParameter(event, "e");
        for (Player player : event.getParty().getPlayers()) {
            Companion.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onPartySplitStart(PartySplitStartEvent event) {
        checkNotNullParameter(event, "e");
        for (Player player : event.getParty().getPlayers()) {
            Companion.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onPartyVsPartyStart(PartyVsPartyStartEvent event) {
        checkNotNullParameter(event, "e");
        for (Player player : event.getChallangerParty().getPlayers()) {
            Companion.executeStartCommands(player);
        }
        for (Player player : event.getEnemyParty().getPlayers()) {
            Companion.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent event) {
        checkNotNullParameter(event, "e");
        Player player = PlayerUtil.getPlayer(event.getFight().getP1());
        if (player != null) {
            Companion.executeEndCommands(player);
        }
        player = PlayerUtil.getPlayer(event.getFight().getP2());
        if (player != null) {
            Companion.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartyFFAEnd(PartyFFAEndEvent event) {
        checkNotNullParameter(event, "e");
        for (Player player : event.getParty().getPlayers()) {
            Companion.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartySplitEnd(PartySplitEndEvent event) {
        checkNotNullParameter(event, "e");
        for (Player player : event.getParty().getPlayers()) {
            Companion.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartyVsPartyEnd(PartyVsPartyEndEvent event) {
        checkNotNullParameter(event, "e");
        for (Player player : event.getFight().p1.getPlayers()) {
            Companion.executeEndCommands(player);
        }
        for (Player player : event.getFight().p2.getPlayers()) {
            Companion.executeEndCommands(player);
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
            checkNotNullParameter(event, "e");
            for (Player player : event.getParty().getPlayers()) {
                FightStartEndCommands.Companion.executeEndCommands(player);
            }
        }

        @EventHandler
        public final void onBotDuelEnd(BotDuelEndEvent event) {
            checkNotNullParameter(event, "e");
            FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
            Player player = event.getPlayer();
            companion.executeEndCommands(player);
        }

        @EventHandler
        public final void onPartyVsBotsStart(PartyVsBotsStartEvent event) {
            checkNotNullParameter(event, "e");
            for (Player player : event.getParty().getPlayers()) {
                FightStartEndCommands.Companion.executeStartCommands(player);
            }
        }

        @EventHandler
        public final void onBotDuelStart(BotDuelStartEvent event) {
            checkNotNullParameter(event, "e");
            FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
            Player player = event.getPlayer();
            companion.executeStartCommands(player);
        }
    }

    public static final class CommandContext {
        private CommandContext() {}

        public final void executeStartCommands(final Player player) {
            checkNotNullParameter(player, "p");
            (new BukkitRunnable() {
                public void run() {
                    if (FightStartEndCommands.startCommands == null) {
                        FightStartEndCommands.startCommands = FightStartEndCommands.plugin.getConfiguration()
                                .getStringList("fight-start-commands").stream().collect(Collectors.toList());
                    }
                    List<String> startCommands = FightStartEndCommands.startCommands;
                    Objects.requireNonNull(startCommands);
                    for (String command : startCommands) {
                        FightStartEndCommands.Companion.executeCommand(command, player);
                    }
                }
            }).runTaskLater((Plugin) FightStartEndCommands.plugin, 4L);
        }

        public final void executeEndCommands(Player player) {
            checkNotNullParameter(player, "p");
            if (FightStartEndCommands.endCommands == null) {
                FightStartEndCommands.endCommands = FightStartEndCommands.plugin.getConfiguration()
                        .getStringList("fight-end-commands").stream().collect(Collectors.toList());
            }
            List<String> endCommands = FightStartEndCommands.endCommands;
            Objects.requireNonNull(endCommands);
            for (String command : endCommands) {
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
                    registeredCommand = registeredCommand.substring(1);
                }
                Bukkit.dispatchCommand((CommandSender) Bukkit.getConsoleSender(), registeredCommand);
            } else {
                if (!registeredCommand.startsWith("/")) {
                    registeredCommand = '/' + registeredCommand;
                }
                player.chat(registeredCommand);
            }
        }

        private final boolean containsAnyPrefix(String text, String[] prefixes) {
            for (String prefix : prefixes) {
                if (text.contains(prefix)) {
                    return true;
                }
            }
            return false;
        }

        private final String stripPrefixes(String text, String[] prefixes) {
            String result = text;
            for (String prefix : prefixes) {
                StringBuilder builder = new StringBuilder().append("(?i)");
                String pattern = Pattern.quote(prefix);
                result = result.replace(builder.append(new Regex(pattern)).toString(), "");
            }
            return result;
        }
    }
}
