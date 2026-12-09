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

    public static final FightStartEndCommands.CommandContext Companion =
            new FightStartEndCommands.CommandContext();

    private static final StrikePractice plugin = StrikePractice.getInstance();

    private static List<String> startCommands;

    private static List<String> endCommands;

    @EventHandler
    public final void onDuelStart(DuelStartEvent e) {
        FightStartEndCommands.CommandContext var10000 = Companion;
        Player var10001 = e.getPlayer1();
        var10000.executeStartCommands(var10001);
        var10000 = Companion;
        var10001 = e.getPlayer2();
        var10000.executeStartCommands(var10001);
    }

    @EventHandler
    public final void onPartyFFAStart(PartyFFAStartEvent e) {
        List var10000 = e.getParty().getPlayers();
        Iterable var2 = var10000;
        for (Object var5 : var2) {
            Player var6 = (Player) var5;
            FightStartEndCommands.CommandContext var8 = Companion;
            var8.executeStartCommands(var6);
        }
    }

    @EventHandler
    public final void onPartySplitStart(PartySplitStartEvent e) {
        List var10000 = e.getParty().getPlayers();
        Iterable var2 = var10000;
        for (Object var5 : var2) {
            Player var6 = (Player) var5;
            FightStartEndCommands.CommandContext var8 = Companion;
            var8.executeStartCommands(var6);
        }
    }

    @EventHandler
    public final void onPartyVsPartyStart(PartyVsPartyStartEvent e) {
        List var10000 = e.getChallangerParty().getPlayers();
        Iterable var2 = var10000;
        boolean var3 = false;
        for (Object var5 : var2) {
            Player var6 = (Player) var5;
            FightStartEndCommands.CommandContext var14 = Companion;
            var14.executeStartCommands(var6);
        }
        var10000 = e.getEnemyParty().getPlayers();
        var2 = var10000;
        var3 = false;
        for (Object var11 : var2) {
            Player var12 = (Player) var11;
            FightStartEndCommands.CommandContext var16 = Companion;
            var16.executeStartCommands(var12);
        }
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent e) {
        Player var10000 = PlayerUtil.getPlayer(e.getFight().getP1());
        if (var10000 != null) {
            Player var2 = var10000;
            Companion.executeEndCommands(var2);
        }
        var10000 = PlayerUtil.getPlayer(e.getFight().getP2());
        if (var10000 != null) {
            Player var4 = var10000;
            Companion.executeEndCommands(var4);
        }
    }

    @EventHandler
    public final void onPartyFFAEnd(PartyFFAEndEvent e) {
        List var10000 = e.getParty().getPlayers();
        Iterable var2 = var10000;
        for (Object var5 : var2) {
            Player var6 = (Player) var5;
            FightStartEndCommands.CommandContext var8 = Companion;
            var8.executeEndCommands(var6);
        }
    }

    @EventHandler
    public final void onPartySplitEnd(PartySplitEndEvent e) {
        List var10000 = e.getParty().getPlayers();
        Iterable var2 = var10000;
        for (Object var5 : var2) {
            Player var6 = (Player) var5;
            FightStartEndCommands.CommandContext var8 = Companion;
            var8.executeEndCommands(var6);
        }
    }

    @EventHandler
    public final void onPartyVsPartyEnd(PartyVsPartyEndEvent e) {
        List var10000 = e.getFight().p1.getPlayers();
        Iterable var2 = var10000;
        boolean var3 = false;
        for (Object var5 : var2) {
            Player var6 = (Player) var5;
            FightStartEndCommands.CommandContext var14 = Companion;
            var14.executeEndCommands(var6);
        }
        var10000 = e.getFight().p2.getPlayers();
        var2 = var10000;
        var3 = false;
        for (Object var11 : var2) {
            Player var12 = (Player) var11;
            FightStartEndCommands.CommandContext var16 = Companion;
            var16.executeEndCommands(var12);
        }
    }

    public static final void executeStartCommands(Player var0) {
        Companion.executeStartCommands(var0);
    }

    public static final void executeEndCommands(Player var0) {
        Companion.executeEndCommands(var0);
    }

    public static final class BotFightListener implements Listener {

        @EventHandler
        public final void onPartyVsBotsEnd(PartyVsBotsEndEvent e) {
            List var10000 = e.getParty().getPlayers();
            Iterable var2 = var10000;
            for (Object var5 : var2) {
                Player var6 = (Player) var5;
                FightStartEndCommands.CommandContext var8 = FightStartEndCommands.Companion;
                var8.executeEndCommands(var6);
            }
        }

        @EventHandler
        public final void onBotDuelEnd(BotDuelEndEvent e) {
            FightStartEndCommands.CommandContext var10000 = FightStartEndCommands.Companion;
            Player var10001 = e.getPlayer();
            var10000.executeEndCommands(var10001);
        }

        @EventHandler
        public final void onPartyVsBotsStart(PartyVsBotsStartEvent e) {
            List var10000 = e.getParty().getPlayers();
            Iterable var2 = var10000;
            for (Object var5 : var2) {
                Player var6 = (Player) var5;
                FightStartEndCommands.CommandContext var8 = FightStartEndCommands.Companion;
                var8.executeStartCommands(var6);
            }
        }

        @EventHandler
        public final void onBotDuelStart(BotDuelStartEvent e) {
            FightStartEndCommands.CommandContext var10000 = FightStartEndCommands.Companion;
            Player var10001 = e.getPlayer();
            var10000.executeStartCommands(var10001);
        }
    }

    public static final class CommandContext {

        private CommandContext() {}

        public final void executeStartCommands(final Player p) {
            (new BukkitRunnable() {

                        public void run() {
                            if (FightStartEndCommands.startCommands == null) {
                                FightStartEndCommands.startCommands =
                                        FightStartEndCommands.plugin
                                                .getConfiguration()
                                                .getStringList("fight-start-commands")
                                                .stream()
                                                .collect(Collectors.toList());
                            }
                            List var10000 = FightStartEndCommands.startCommands;
                            Intrinsics.checkNotNull(var10000);
                            for (String var2 : (Iterable<String>) (var10000)) {
                                FightStartEndCommands.Companion.executeCommand(var2, p);
                            }
                        }
                    })
                    .runTaskLater((Plugin) FightStartEndCommands.plugin, 4L);
        }

        public final void executeEndCommands(Player p) {
            if (FightStartEndCommands.endCommands == null) {
                FightStartEndCommands.endCommands =
                        FightStartEndCommands.plugin
                                .getConfiguration()
                                .getStringList("fight-end-commands")
                                .stream()
                                .collect(Collectors.toList());
            }
            List var10000 = FightStartEndCommands.endCommands;
            Intrinsics.checkNotNull(var10000);
            for (String var3 : (Iterable<String>) (var10000)) {
                this.executeCommand(var3, p);
            }
        }

        private final void executeCommand(String var1, Player var2) {
            String var3;
            boolean var10000;
            label55:
            {
                var3 = var1;
                String[] var5 = new String[] {"console command:", "console cmd:"};
                if (!this.containsAnyPrefix(var3, var5)) {
                    var5 = new String[] {"player command:", "player cmd:"};
                    if (this.containsAnyPrefix(var3, var5)) {
                        var10000 = false;
                        break label55;
                    }
                }
                var10000 = true;
            }
            boolean var4 = var10000;
            String[] var18 =
                    new String[] {
                        "console command:", "console cmd:", "player command:", "player cmd:"
                    };
            var3 = this.stripPrefixes(var3, var18);
            String var21 =
                    FightStartEndCommands.plugin
                            .getPlaceholders()
                            .replacePlaceholders(var2, var3, "", true);
            String var19 = var21;
            CharSequence var7 = var19;
            int var9 = 0;
            int var10 = var7.length() - 1;
            boolean var11 = false;
            while (var9 <= var10) {
                int var12 = !var11 ? var9 : var10;
                int var13 = var7.charAt(var12);
                boolean var20 = Intrinsics.compare(var13, 32) <= 0;
                if (!var11) {
                    if (!var20) {
                        var11 = true;
                    } else {
                        var9++;
                    }
                } else {
                    if (!var20) {
                        break;
                    }
                    var10--;
                }
            }
            var3 = var7.subSequence(var9, var10 + 1).toString();
            if (var4) {
                if (StringsKt.startsWith(var3, "/", false)) {
                    String var22 = var3.substring(1);
                    var3 = var22;
                }
                Bukkit.dispatchCommand((CommandSender) Bukkit.getConsoleSender(), var3);
            } else {
                if (!StringsKt.startsWith(var3, "/", false)) {
                    var3 = 47 + var3;
                }
                var2.chat(var3);
            }
        }

        private final boolean containsAnyPrefix(String var1, String[] var2) {
            int var3 = 0;
            for (int var4 = var2.length; var3 < var4; var3++) {
                String var5 = var2[var3];
                if (StringsKt.contains(var1, var5, false)) {
                    return true;
                }
            }
            return false;
        }

        private final String stripPrefixes(String var1, String[] var2) {
            String var3 = var1;
            int var4 = 0;
            for (int var5 = var2.length; var4 < var5; var4++) {
                String var6 = var2[var4];
                StringBuilder var10001 = new StringBuilder().append("(?i)");
                String var10002 = Pattern.quote(var6);
                String var7 = var10002;
                var3 =
                        StringsKt.replace(
                                var3, var10001.append(new Regex(var7)).toString(), "", false);
            }
            return var3;
        }
    }
}
