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

    public FightWebhook(StrikePractice plugin) {
        this.plugin = plugin;
        this.ensureWebhookFile();
        PluginManager pluginManager = Bukkit.getPluginManager();
        pluginManager.registerEvents(new ReportedFight(), (Plugin) this.plugin);
        if (pluginManager.getPlugin("Citizens") != null) {
            Plugin practicePlugin = pluginManager.getPlugin("Citizens");
            if (practicePlugin != null ? practicePlugin.isEnabled() : false) {
                try {
                    pluginManager.registerEvents(new Listener() {
                                @EventHandler
                        public final void onBotDuelEnd(BotDuelEndEvent event) {
                            if (!(event.getWinner() != null && event.getPlayer() != null)) {
                                return;
                            }

                            FightWebhook webhook = FightWebhook.this;
                            Player player = event.getPlayer();
                            String winner = event.getWinner();
                            String loser = event.getLoser();
                            BotDuel botDuel = event.getFight();
                            webhook.sendWebhook(player, "botduel", winner, loser, null, botDuel);
                        }
                    },
                    (Plugin) this.plugin);
                } catch (Exception failure) {
                    Bukkit.getLogger().warning("Failed to enable discord webhooks for bot duels.");
                    if (SPDebugger.Companion.getDEBUG()) {
                        failure.printStackTrace();
                    }
                }
            }
        }
    }

    public final StrikePractice getPlugin() {
        return this.plugin;
    }

    private final File ensureWebhookFile() {
        File file = new File(this.plugin.getDataFolder(), "discord-webhooks.json");
        File templateFile = file;
        if (!templateFile.exists()) {
            this.plugin.saveResource("discord-webhooks.json", false);
            SPDebugger.debug("initialized webhook file " + templateFile.getAbsolutePath());
        } else {
            SPDebugger.debug("loaded webhook file from " + templateFile.getAbsolutePath());
        }
        return file;
    }

    private final String loadWebhookTemplate(String templateName) {
        File file = this.ensureWebhookFile();
        Map mapping;
        try {
            Gson gson = new Gson();
            File inputFile = file;
            Charset charset = Charsets.UTF_8;
            int bufferSize = 8192;
            File templateSource = inputFile;
            Reader reader = new InputStreamReader(new FileInputStream(templateSource), charset);
            mapping = (Map) gson.fromJson(reader instanceof BufferedReader ? (BufferedReader) reader
                    : new BufferedReader(reader, bufferSize), CommonUtilKt.getMAP_TYPE());
        } catch (Exception failure) {
            Bukkit.getLogger().severe("Failed to parse discord-webhooks.json: " + failure.getMessage());
            return null;
        }
        Map templates = mapping;
        if (templates != null) {
            Object template = templates.get(templateName);
            if (template != null) {
                Object messageTemplate = template;
                return new GsonBuilder().disableHtmlEscaping().create().toJson(messageTemplate);
            }
        }
        return null;
    }

    private final String getWebhookUrl() {
        return this.plugin.getConfiguration().getString("discord.fight-webhook-url");
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent e) {
        if (!(e.getWinner() != null && e.getLoser() != null)) {
            return;
        }

        String messageType = e.getFight().getKit().isElo() ? "ranked"
                : (e.getFight().isQueue() ? "unranked" : "duel");
        Scheduler.runLater(() -> FightWebhook.sendDuelWebhook(this, e, messageType), 10L);
    }

    public final void sendWebhook(Player placeholderPlayer, String messageType,
            String winner, String loser, Integer eloChange, Fight fight) {
        try {
            if (!this.plugin.getConfiguration().getBoolean("discord.enable-webhooks")) {
                SPDebugger.debug("discord.enable-webhooks is disabled");
            } else if (!this.plugin.getConfiguration().getStringList("discord.webhook-types")
                    .contains(messageType)) {
                SPDebugger.Companion companion = SPDebugger.Companion;
                if (companion.getDEBUG()) {
                    Logger logger = Bukkit.getLogger();
                    StringBuilder builder = new StringBuilder().append("[SP DEBUG] ");
                    Logger serverLogger = logger;
                    StringBuilder logBuilder = new StringBuilder().append("discord.webhook-types does not contain ")
                            .append(messageType).append(" but contains:");
                    List discordWebhookTypes =
                            this.plugin.getConfiguration().getStringList("discord.webhook-types");
                    String message = logBuilder.append(CollectionsKt.joinToString(discordWebhookTypes,
                            ", ", "", "", -1, "...", null)).toString();
                    serverLogger.info(builder.append(message).toString());
                }
            } else {
                String webhookUrl = this.getWebhookUrl();
                if (webhookUrl != null && StringsKt.startsWith(webhookUrl, "https://", false)) {
                    SPDebugger.debug("posting " + messageType + " fight (discord webhook)");
                    Scheduler.runAsync(() -> FightWebhook.loadAndSendWebhook(this,
                            messageType, winner, loser, eloChange, fight, placeholderPlayer, webhookUrl));
                } else {
                    SPDebugger.debug("invalid webhook url: " + webhookUrl);
                }
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to send discord webhook message (fight=" + failure + ".fight)");
            failure.printStackTrace();
        }
    }

    private static final void sendDuelWebhook(FightWebhook this$0, DuelEndEvent $e, String $messageType) {
        Player winner = $e.getWinner();
        String name = $e.getWinner().getName();
        String displayName = $e.getLoser().getName();
        Integer eloChange = $e.getFight().winnerEloChange;
        Duel duel = $e.getFight();
        this$0.sendWebhook(winner, $messageType, name, displayName, eloChange, duel);
    }

    private static final void postWebhook(String webhookUrl, ObjectRef $message) {
        Object rawString = $message.element;
        Intrinsics.checkNotNull($message.element);
        HttpUtil.postJson(webhookUrl, (String) rawString);
    }

    private static final void resolveAndPostWebhook(ObjectRef $message, FightWebhook this$0, String $winner,
            String $loser, Integer eloChange, Fight $fight, Player $placeholderPlayer, String webhookUrl) {
        if ($message.element == null) {
            SPDebugger.debug("invalid webhook message " + (String) $message.element);
        } else {
            StrikePractice plugin = this$0.plugin;
            String message = (String) $message.element;
            Pair[] pairs = new Pair[] {
                TuplesKt.to("<winner>", $winner), TuplesKt.to("<loser>", $loser),
                        TuplesKt.to("<elo_changes>", eloChange != null ? eloChange : 0),
                        TuplesKt.to("<fight_id>", $fight.getStarted())
            };
            $message.element = plugin.replaceTokens(message, MapsKt.mapOf(pairs));
            $message.element = this$0.plugin.placeholders.replacePlaceholders(
                    $placeholderPlayer, (String) $message.element, "", true);
            if (!this$0.plugin.getConfiguration().getBoolean("keep-webhook-colors")) {
                $message.element = ChatColor.stripColor((String) $message.element);
            }
            Scheduler.runAsync(() -> FightWebhook.postWebhook(webhookUrl, $message));
        }
    }

    private static final void loadAndSendWebhook(FightWebhook this$0, String $messageType, String $winner,
            String $loser, Integer eloChange, Fight $fight, Player $placeholderPlayer, String webhookUrl) {
        ObjectRef objectRef = new ObjectRef();
        objectRef.element = this$0.loadWebhookTemplate($messageType);
        Scheduler.runSync(() -> FightWebhook.resolveAndPostWebhook(objectRef,
                this$0, $winner, $loser, eloChange, $fight, $placeholderPlayer, webhookUrl));
    }
}
