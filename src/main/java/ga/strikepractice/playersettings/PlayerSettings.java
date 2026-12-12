package ga.strikepractice.playersettings;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.data.flatfile.PlayerDataFile;
import ga.strikepractice.events.LanguageSelectEvent;
import ga.strikepractice.language.LanguageManager;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@APIClass
public class PlayerSettings {
    private static final Map<UUID, PlayerSettings> settings = new ConcurrentHashMap<>();
    private final UUID uuid;
    private String language;
    private boolean scoreboardDisabled;
    private boolean duelRequestsDisabled;
    private boolean adminScoreboard;
    private boolean hideOtherPlayers;

    public PlayerSettings(UUID uuid) {
        this.uuid = uuid;
        settings.put(uuid, this);
        this.load();
    }

    private void load() {
        PlayerDataFile playerDataFile = new PlayerDataFile(StrikePractice.getInstance(), this.uuid);
        YamlConfiguration config = playerDataFile.getConfig();
        String language = config.getString("language");
        this.setLanguage(language, StrikePractice.getInstance(), false);
        this.scoreboardDisabled = config.getBoolean("scoreboard-disabled");
        this.duelRequestsDisabled = config.getBoolean("duel-requests-disabled");
        this.adminScoreboard = config.getBoolean("admin-scoreboard");
        this.hideOtherPlayers = config.getBoolean("hide-other-players");
    }

    public void save() {
        PlayerDataFile playerDataFile = new PlayerDataFile(StrikePractice.getInstance(), this.uuid);
        YamlConfiguration config = playerDataFile.getConfig();
        config.set("language", this.language);
        config.set("scoreboard-disabled", this.scoreboardDisabled);
        config.set("duel-requests-disabled", this.duelRequestsDisabled);
        if (this.adminScoreboard || config.getBoolean("admin-scoreboard")) {
            config.set("admin-scoreboard", this.adminScoreboard);
        }
        config.set("hide-other-players", this.hideOtherPlayers);
        playerDataFile.save();
    }

    public String getLanguage() {
        return this.language;
    }

    public void setLanguage(String language, StrikePractice plugin, boolean notifyPlayer) {
        Player player = Bukkit.getPlayer(this.uuid);
        if (language == null || language.equals("null")) {
            language = LanguageManager.getDefaultLanguage(player);
        }
        String selectedLanguage = language;
        Scheduler.runSync(() -> {
            LanguageSelectEvent event = new LanguageSelectEvent(player, selectedLanguage);
            Bukkit.getPluginManager().callEvent(event);
            if (!event.isCancelled()) {
                this.language = event.getLanguage();
                if (notifyPlayer && player != null) {
                    plugin.sendMessage(player, "language-set", MapUtil.mapOf("<language>", selectedLanguage));
                }
            }
        });
    }

    public boolean isScoreboardDisabled() {
        return this.scoreboardDisabled;
    }

    public void setScoreboardDisabled(boolean scoreboardDisabled) {
        this.scoreboardDisabled = scoreboardDisabled;
    }

    public boolean isDuelRequestsDisabled() {
        return this.duelRequestsDisabled;
    }

    public boolean isHideOtherPlayers() {
        return this.hideOtherPlayers;
    }

    public void setHideOtherPlayers(boolean hideOtherPlayers) {
        this.hideOtherPlayers = hideOtherPlayers;
    }

    public void setDuelRequestsDisabled(boolean duelRequestsDisabled) {
        this.duelRequestsDisabled = duelRequestsDisabled;
    }

    public static Map<UUID, PlayerSettings> getSettings() {
        return settings;
    }

    public boolean isAdminScoreboard() {
        return this.adminScoreboard;
    }

    public void setAdminScoreboard(boolean adminScoreboard) {
        this.adminScoreboard = adminScoreboard;
    }

    public UUID getUUID() {
        return this.uuid;
    }

    public static PlayerSettings getPlayerSettings(UUID playerId) {
        PlayerSettings existingSettings = settings.get(playerId);
        if (existingSettings != null) {
            return existingSettings;
        }
        PlayerSettings createdSettings = new PlayerSettings(playerId);
        settings.put(playerId, createdSettings);
        return createdSettings;
    }

    public static PlayerSettings getPlayerSettings(Player player) {
        return getPlayerSettings(player.getUniqueId());
    }

    public static boolean isStatsLoaded(Player player) {
        return settings.containsKey(player.getUniqueId());
    }
}
