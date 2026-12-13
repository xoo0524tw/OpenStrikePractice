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

import kotlin.jvm.internal.Ref.ObjectRef;
import kotlin.text.Charsets;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class FightWebhook implements Listener {
    private final StrikePractice plugin;

    public FightWebhook(StrikePractice plugin) {
        checkNotNullParameter(plugin, "plugin");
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
                            checkNotNullParameter(event, "e");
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
        if (!file.exists()) {
            this.plugin.saveResource("discord-webhooks.json", false);
            SPDebugger.debug("initialized webhook file " + file.getAbsolutePath());
        } else {
            SPDebugger.debug("loaded webhook file from " + file.getAbsolutePath());
        }
        return file;
    }

    private final String loadWebhookTemplate(String templateName) {
        File file = this.ensureWebhookFile();
        Map<?, ?> templates;
        try {
            Gson gson = new Gson();
            Charset charset = Charsets.UTF_8;
            int bufferSize = 8192;
            Reader reader = new InputStreamReader(new FileInputStream(file), charset);
            templates = gson.fromJson(reader instanceof BufferedReader ? (BufferedReader) reader
                    : new BufferedReader(reader, bufferSize), CommonUtilKt.getMAP_TYPE());
        } catch (Exception failure) {
            Bukkit.getLogger().severe("Failed to parse discord-webhooks.json: " + failure.getMessage());
            return null;
        }
        if (templates != null) {
            Object template = templates.get(templateName);
            if (template != null) {
                return new GsonBuilder().disableHtmlEscaping().create().toJson(template);
            }
        }
        return null;
    }

    private final String getWebhookUrl() {
        return this.plugin.getConfiguration().getString("discord.fight-webhook-url");
    }

    @EventHandler
    public final void onDuelEnd(DuelEndEvent event) {
        checkNotNullParameter(event, "e");
        if (!(event.getWinner() != null && event.getLoser() != null)) {
            return;
        }

        String messageType = event.getFight().getKit().isElo() ? "ranked"
                : (event.getFight().isQueue() ? "unranked" : "duel");
        Scheduler.runLater(() -> FightWebhook.sendDuelWebhook(this, event, messageType), 10L);
    }

    public final void sendWebhook(Player placeholderPlayer, String messageType,
            String winner, String loser, Integer eloChange, Fight fight) {
        checkNotNullParameter(placeholderPlayer, "placeholderPlayer");
        checkNotNullParameter(messageType, "messageType");
        checkNotNullParameter(winner, "winner");
        checkNotNullParameter(loser, "loser");
        checkNotNullParameter(fight, "fight");
        try {
            if (!this.plugin.getConfiguration().getBoolean("discord.enable-webhooks")) {
                SPDebugger.debug("discord.enable-webhooks is disabled");
            } else if (!this.plugin.getConfiguration().getStringList("discord.webhook-types")
                    .contains(messageType)) {
                SPDebugger.Companion companion = SPDebugger.Companion;
                if (companion.getDEBUG()) {
                    Logger logger = Bukkit.getLogger();
                    StringBuilder builder = new StringBuilder().append("[SP DEBUG] ");
                    StringBuilder logBuilder = new StringBuilder().append("discord.webhook-types does not contain ")
                            .append(messageType).append(" but contains:");
                    List<String> discordWebhookTypes =
                            this.plugin.getConfiguration().getStringList("discord.webhook-types");
                    String message = logBuilder.append(String.join(", ", discordWebhookTypes)).toString();
                    logger.info(builder.append(message).toString());
                }
            } else {
                String webhookUrl = this.getWebhookUrl();
                if (webhookUrl != null && webhookUrl.startsWith("https://")) {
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

    private static final void sendDuelWebhook(FightWebhook webhook, DuelEndEvent event, String messageType) {
        checkNotNullParameter(webhook, "this$0");
        checkNotNullParameter(event, "$e");
        checkNotNullParameter(messageType, "$messageType");
        Player winner = event.getWinner();
        String name = event.getWinner().getName();
        String displayName = event.getLoser().getName();
        Integer eloChange = event.getFight().winnerEloChange;
        Duel duel = event.getFight();
        webhook.sendWebhook(winner, messageType, name, displayName, eloChange, duel);
    }

    private static final void postWebhook(String webhookUrl, ObjectRef<String> messageRef) {
        checkNotNullParameter(messageRef, "$message");
        Object webhookBody = messageRef.element;
        Objects.requireNonNull(messageRef.element);
        HttpUtil.postJson(webhookUrl, (String) webhookBody);
    }

    private static final void resolveAndPostWebhook(ObjectRef<String> messageRef, FightWebhook webhook, String winner,
            String loser, Integer eloChange, Fight fight, Player placeholderPlayer, String webhookUrl) {
        checkNotNullParameter(messageRef, "$message");
        checkNotNullParameter(webhook, "this$0");
        checkNotNullParameter(winner, "$winner");
        checkNotNullParameter(loser, "$loser");
        checkNotNullParameter(fight, "$fight");
        checkNotNullParameter(placeholderPlayer, "$placeholderPlayer");
        if (messageRef.element == null) {
            SPDebugger.debug("invalid webhook message " + messageRef.element);
        } else {
            StrikePractice plugin = webhook.plugin;
            String message = messageRef.element;
            Map<String, Object> tokens = new LinkedHashMap<>();
            tokens.put("<winner>", winner);
            tokens.put("<loser>", loser);
            tokens.put("<elo_changes>", eloChange != null ? eloChange : 0);
            tokens.put("<fight_id>", fight.getStarted());
            messageRef.element = plugin.replaceTokens(message, tokens);
            messageRef.element = webhook.plugin.placeholders.replacePlaceholders(
                    placeholderPlayer, messageRef.element, "", true);
            if (!webhook.plugin.getConfiguration().getBoolean("keep-webhook-colors")) {
                messageRef.element = ChatColor.stripColor(messageRef.element);
            }
            Scheduler.runAsync(() -> FightWebhook.postWebhook(webhookUrl, messageRef));
        }
    }

    private static final void loadAndSendWebhook(FightWebhook webhook, String messageType, String winner,
            String loser, Integer eloChange, Fight fight, Player placeholderPlayer, String webhookUrl) {
        checkNotNullParameter(webhook, "this$0");
        checkNotNullParameter(messageType, "$messageType");
        checkNotNullParameter(winner, "$winner");
        checkNotNullParameter(loser, "$loser");
        checkNotNullParameter(fight, "$fight");
        checkNotNullParameter(placeholderPlayer, "$placeholderPlayer");
        ObjectRef<String> messageRef = new ObjectRef<>();
        messageRef.element = webhook.loadWebhookTemplate(messageType);
        Scheduler.runSync(() -> FightWebhook.resolveAndPostWebhook(messageRef,
                webhook, winner, loser, eloChange, fight, placeholderPlayer, webhookUrl));
    }
}
