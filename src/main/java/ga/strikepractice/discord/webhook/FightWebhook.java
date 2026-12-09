package ga.strikepractice.discord.webhook;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.BotDuelEndEvent;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.misc.ReportedFight;
import ga.strikepractice.utils.CommonUtilKt;
import ga.strikepractice.utils.HttpUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.Ref.ObjectRef;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public final class FightWebhook implements Listener {
    private final StrikePractice plugin;

    public FightWebhook(StrikePractice var1) {
        this.plugin = var1;
        this.ensureWebhookFile();
        PluginManager var2 = Bukkit.getPluginManager();
        var2.registerEvents(new ReportedFight(), (Plugin) this.plugin);
        if (var2.getPlugin("Citizens") != null) {
            Plugin var10000 = var2.getPlugin("Citizens");
            if (var10000 != null ? var10000.isEnabled() : false) {
                try {
                    var2.registerEvents(
                            new Listener() {
                                @EventHandler
                                public final void onBotDuelEnd(BotDuelEndEvent var1) {
                                    if (var1.getWinner() != null && var1.getPlayer() != null) {
                                        FightWebhook var10000x = FightWebhook.this;
                                        Player var10001 = var1.getPlayer();
                                        String var10003 = var1.getWinner();
                                        String var10004 = var1.getLoser();
                                        BotDuel var10006 = var1.getFight();
                                        var10000x.sendWebhook(
                                                var10001, "botduel", var10003, var10004, null,
                                                var10006);
                                    }
                                }
                            },
                            (Plugin) this.plugin);
                } catch (Exception var4) {
                    Bukkit.getLogger().warning("Failed to enable discord webhooks for bot duels.");
                    if (SPDebugger.Companion.getDEBUG()) {
                        var4.printStackTrace();
                    }
                }
            }
        }
    }

    public final StrikePractice getPlugin() {
        return this.plugin;
    }

    private final File ensureWebhookFile() {
        File var1 = new File(this.plugin.getDataFolder(), "discord-webhooks.json");
        File var2 = var1;
        if (!var2.exists()) {
            this.plugin.saveResource("discord-webhooks.json", false);
            SPDebugger.debug("initialized webhook file " + var2.getAbsolutePath());
        } else {
            SPDebugger.debug("loaded webhook file from " + var2.getAbsolutePath());
        }
        return var1;
    }

    private final String loadWebhookTemplate(String var1) {
        File var2 = this.ensureWebhookFile();
        Map var9;
        try {
            Gson var10000 = new Gson();
            File var4 = var2;
            Charset var5 = Charsets.UTF_8;
            int var6 = 8192;
            File var7 = var4;
            Reader var11 = new InputStreamReader(new FileInputStream(var7), var5);
            var9 =
                    (Map)
                            var10000.fromJson(
                                    var11 instanceof BufferedReader
                                            ? (BufferedReader) var11
                                            : new BufferedReader(var11, var6),
                                    CommonUtilKt.getMAP_TYPE());
        } catch (Exception var8) {
            Bukkit.getLogger()
                    .severe("Failed to parse discord-webhooks.json: " + var8.getMessage());
            return null;
        }
        Map var3 = var9;
        if (var3 != null) {
            Object var12 = var3.get(var1);
            if (var12 != null) {
                Object var10 = var12;
                return new GsonBuilder().disableHtmlEscaping().create().toJson(var10);
            }
        }
        return null;
    }

    private final String getWebhookUrl() {
        return this.plugin.getConfiguration().getString("discord.fight-webhook-url");
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent e) {
        if (e.getWinner() != null && e.getLoser() != null) {
            String var2 =
                    e.getFight().getKit().isElo()
                            ? "ranked"
                            : (e.getFight().isQueue() ? "unranked" : "duel");
            Scheduler.runLater(() -> FightWebhook.sendDuelWebhook(this, e, var2), 10L);
        }
    }

    public final void sendWebhook(
            Player placeholderPlayer,
            String messageType,
            String winner,
            String loser,
            Integer var5,
            Fight fight) {
        try {
            if (!this.plugin.getConfiguration().getBoolean("discord.enable-webhooks")) {
                SPDebugger.debug("discord.enable-webhooks is disabled");
            } else if (!this.plugin
                    .getConfiguration()
                    .getStringList("discord.webhook-types")
                    .contains(messageType)) {
                SPDebugger.Companion var15 = SPDebugger.Companion;
                if (var15.getDEBUG()) {
                    Logger var33 = Bukkit.getLogger();
                    StringBuilder var27 = new StringBuilder().append("[SP DEBUG] ");
                    Logger var24 = var33;
                    StringBuilder var34 =
                            new StringBuilder()
                                    .append("discord.webhook-types does not contain ")
                                    .append(messageType)
                                    .append(" but contains:");
                    List var10001 =
                            this.plugin.getConfiguration().getStringList("discord.webhook-types");
                    String var30 =
                            var34.append(
                                            CollectionsKt.joinToString(
                                                    var10001, ", ", "", "", -1, "...", null))
                                    .toString();
                    var24.info(var27.append(var30).toString());
                }
            } else {
                String var16 = this.getWebhookUrl();
                if (var16 != null && StringsKt.startsWith(var16, "https://", false)) {
                    SPDebugger.debug("posting " + messageType + " fight (discord webhook)");
                    Scheduler.runAsync(
                            () ->
                                    FightWebhook.loadAndSendWebhook(
                                            this,
                                            messageType,
                                            winner,
                                            loser,
                                            var5,
                                            fight,
                                            placeholderPlayer,
                                            var16));
                } else {
                    SPDebugger.debug("invalid webhook url: " + var16);
                }
            }
        } catch (Exception var14) {
            Bukkit.getLogger()
                    .warning("Failed to send discord webhook message (fight=" + var14 + ".fight)");
            var14.printStackTrace();
        }
    }

    private static final void sendDuelWebhook(
            FightWebhook this$0, DuelEndEvent $e, String $messageType) {
        Player var10001 = $e.getWinner();
        String var10003 = $e.getWinner().getName();
        String var10004 = $e.getLoser().getName();
        Integer var10005 = $e.getFight().winnerEloChange;
        Duel var10006 = $e.getFight();
        this$0.sendWebhook(var10001, $messageType, var10003, var10004, var10005, var10006);
    }

    private static final void postWebhook(String var0, ObjectRef $message) {
        Object var10001 = $message.element;
        Intrinsics.checkNotNull($message.element);
        HttpUtil.postJson(var0, (String) var10001);
    }

    private static final void resolveAndPostWebhook(
            ObjectRef $message,
            FightWebhook this$0,
            String $winner,
            String $loser,
            Integer var4,
            Fight $fight,
            Player $placeholderPlayer,
            String var7) {
        if ($message.element == null) {
            SPDebugger.debug("invalid webhook message " + (String) $message.element);
        } else {
            StrikePractice var10001 = this$0.plugin;
            String var10002 = (String) $message.element;
            Pair[] var14 =
                    new Pair[] {
                        TuplesKt.to("<winner>", $winner),
                        TuplesKt.to("<loser>", $loser),
                        TuplesKt.to("<elo_changes>", var4 != null ? var4 : 0),
                        TuplesKt.to("<fight_id>", $fight.getStarted())
                    };
            $message.element = var10001.replaceTokens(var10002, MapsKt.mapOf(var14));
            $message.element =
                    this$0.plugin.placeholders.replacePlaceholders(
                            $placeholderPlayer, (String) $message.element, "", true);
            if (!this$0.plugin.getConfiguration().getBoolean("keep-webhook-colors")) {
                $message.element = ChatColor.stripColor((String) $message.element);
            }
            Scheduler.runAsync(() -> FightWebhook.postWebhook(var7, $message));
        }
    }

    private static final void loadAndSendWebhook(
            FightWebhook this$0,
            String $messageType,
            String $winner,
            String $loser,
            Integer var4,
            Fight $fight,
            Player $placeholderPlayer,
            String var7) {
        ObjectRef var8 = new ObjectRef();
        var8.element = this$0.loadWebhookTemplate($messageType);
        Scheduler.runSync(
                () ->
                        FightWebhook.resolveAndPostWebhook(
                                var8,
                                this$0,
                                $winner,
                                $loser,
                                var4,
                                $fight,
                                $placeholderPlayer,
                                var7));
    }
}
