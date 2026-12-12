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

import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class FightStartEndCommands implements Listener {
    public static final FightStartEndCommands.CommandContext Companion = new FightStartEndCommands.CommandContext();

    private static final StrikePractice plugin = StrikePractice.getInstance();

    private static List<String> startCommands;
    private static List<String> endCommands;

    @EventHandler
    public final void onDuelStart(DuelStartEvent e) {
        FightStartEndCommands.CommandContext commandContext = Companion;
        Player player1 = e.getPlayer1();
        commandContext.executeStartCommands(player1);
        commandContext = Companion;
        player1 = e.getPlayer2();
        commandContext.executeStartCommands(player1);
    }

    @EventHandler
    public final void onPartyFFAStart(PartyFFAStartEvent e) {
        List partyPlayers = e.getParty().getPlayers();
        Iterable source = partyPlayers;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onPartySplitStart(PartySplitStartEvent e) {
        List partyPlayers = e.getParty().getPlayers();
        Iterable source = partyPlayers;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onPartyVsPartyStart(PartyVsPartyStartEvent e) {
        List challengerPlayers = e.getChallangerParty().getPlayers();
        Iterable source = challengerPlayers;
        boolean loopFlag = false;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
        challengerPlayers = e.getEnemyParty().getPlayers();
        source = challengerPlayers;
        loopFlag = false;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeStartCommands(player);
        }
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent e) {
        Player player = PlayerUtil.getPlayer(e.getFight().getP1());
        if (player != null) {
            Player targetPlayer = player;
            Companion.executeEndCommands(targetPlayer);
        }
        player = PlayerUtil.getPlayer(e.getFight().getP2());
        if (player != null) {
            Player targetPlayer = player;
            Companion.executeEndCommands(targetPlayer);
        }
    }

    @EventHandler
    public final void onPartyFFAEnd(PartyFFAEndEvent e) {
        List partyPlayers = e.getParty().getPlayers();
        Iterable source = partyPlayers;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartySplitEnd(PartySplitEndEvent e) {
        List partyPlayers = e.getParty().getPlayers();
        Iterable source = partyPlayers;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
    }

    @EventHandler
    public final void onPartyVsPartyEnd(PartyVsPartyEndEvent e) {
        List firstPartyPlayers = e.getFight().p1.getPlayers();
        Iterable source = firstPartyPlayers;
        boolean loopFlag = false;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
            FightStartEndCommands.CommandContext commandContext = Companion;
            commandContext.executeEndCommands(player);
        }
        firstPartyPlayers = e.getFight().p2.getPlayers();
        source = firstPartyPlayers;
        loopFlag = false;
        for (Object rawPlayer : source) {
            Player player = (Player) rawPlayer;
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
        public final void onPartyVsBotsEnd(PartyVsBotsEndEvent e) {
            List partyPlayers = e.getParty().getPlayers();
            Iterable source = partyPlayers;
            for (Object rawPlayer : source) {
                Player player = (Player) rawPlayer;
                FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
                companion.executeEndCommands(player);
            }
        }

        @EventHandler
        public final void onBotDuelEnd(BotDuelEndEvent e) {
            FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
            Player player = e.getPlayer();
            companion.executeEndCommands(player);
        }

        @EventHandler
        public final void onPartyVsBotsStart(PartyVsBotsStartEvent e) {
            List partyPlayers = e.getParty().getPlayers();
            Iterable source = partyPlayers;
            for (Object rawPlayer : source) {
                Player player = (Player) rawPlayer;
                FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
                companion.executeStartCommands(player);
            }
        }

        @EventHandler
        public final void onBotDuelStart(BotDuelStartEvent e) {
            FightStartEndCommands.CommandContext companion = FightStartEndCommands.Companion;
            Player player = e.getPlayer();
            companion.executeStartCommands(player);
        }
    }

    public static final class CommandContext {
        private CommandContext() {}

        public final void executeStartCommands(final Player p) {
            (new BukkitRunnable() {
                public void run() {
                    if (FightStartEndCommands.startCommands == null) {
                        FightStartEndCommands.startCommands = FightStartEndCommands.plugin.getConfiguration()
                                .getStringList("fight-start-commands").stream().collect(Collectors.toList());
                    }
                    List startCommands = FightStartEndCommands.startCommands;
                    Intrinsics.checkNotNull(startCommands);
                    for (String command : (Iterable<String>) (startCommands)) {
                        FightStartEndCommands.Companion.executeCommand(command, p);
                    }
                }
            }).runTaskLater((Plugin) FightStartEndCommands.plugin, 4L);
        }

        public final void executeEndCommands(Player p) {
            if (FightStartEndCommands.endCommands == null) {
                FightStartEndCommands.endCommands = FightStartEndCommands.plugin.getConfiguration()
                        .getStringList("fight-end-commands").stream().collect(Collectors.toList());
            }
            List endCommands = FightStartEndCommands.endCommands;
            Intrinsics.checkNotNull(endCommands);
            for (String command : (Iterable<String>) (endCommands)) {
                this.executeCommand(command, p);
            }
        }

        private final void executeCommand(String command, Player player) {
            String registeredCommand;
            boolean hasPrefix;
            label55: {
                registeredCommand = command;
                String[] parts = new String[] {"console command:", "console cmd:"};
                if (!this.containsAnyPrefix(registeredCommand, parts)) {
                    parts = new String[] {"player command:", "player cmd:"};
                    if (this.containsAnyPrefix(registeredCommand, parts)) {
                        hasPrefix = false;
                        break label55;
                    }
                }
                hasPrefix = true;
            }
            boolean prefixed = hasPrefix;
            String[] parts = new String[] {
                "console command:", "console cmd:", "player command:", "player cmd:"
            };
            registeredCommand = this.stripPrefixes(registeredCommand, parts);
            String placeholders = FightStartEndCommands.plugin.getPlaceholders()
                    .replacePlaceholders(player, registeredCommand, "", true);
            String text = placeholders;
            CharSequence charSequence = text;
            int count = 0;
            int endIndex = charSequence.length() - 1;
            boolean trimmingEnd = false;
            while (count <= endIndex) {
                int index = !trimmingEnd ? count : endIndex;
                int character = charSequence.charAt(index);
                boolean whitespace = Intrinsics.compare(character, 32) <= 0;
                if (!trimmingEnd) {
                    if (!whitespace) {
                        trimmingEnd = true;
                    } else {
                        count++;
                    }
                } else {
                    if (!whitespace) {
                        break;
                    }
                    endIndex--;
                }
            }
            registeredCommand = charSequence.subSequence(count, endIndex + 1).toString();
            if (prefixed) {
                if (StringsKt.startsWith(registeredCommand, "/", false)) {
                    String commandBody = registeredCommand.substring(1);
                    registeredCommand = commandBody;
                }
                Bukkit.dispatchCommand((CommandSender) Bukkit.getConsoleSender(), registeredCommand);
            } else {
                if (!StringsKt.startsWith(registeredCommand, "/", false)) {
                    registeredCommand = 47 + registeredCommand;
                }
                player.chat(registeredCommand);
            }
        }

        private final boolean containsAnyPrefix(String text, String[] prefixes) {
            int index = 0;
            for (int i = prefixes.length; index < i; index++) {
                String prefix = prefixes[index];
                if (StringsKt.contains(text, prefix, false)) {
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
                String regex = pattern;
                result = StringsKt.replace(result, builder.append(new Regex(regex)).toString(), "", false);
            }
            return result;
        }
    }
}
