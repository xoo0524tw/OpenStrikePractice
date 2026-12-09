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

    public PlayerSettings(UUID var1) {
        this.uuid = var1;
        settings.put(var1, this);
        this.load();
    }

    private void load() {
        PlayerDataFile var1 = new PlayerDataFile(StrikePractice.getInstance(), this.uuid);
        YamlConfiguration var2 = var1.getConfig();
        String var3 = var2.getString("language");
        this.setLanguage(var3, StrikePractice.getInstance(), false);
        this.scoreboardDisabled = var2.getBoolean("scoreboard-disabled");
        this.duelRequestsDisabled = var2.getBoolean("duel-requests-disabled");
        this.adminScoreboard = var2.getBoolean("admin-scoreboard");
        this.hideOtherPlayers = var2.getBoolean("hide-other-players");
    }

    public void save() {
        PlayerDataFile var1 = new PlayerDataFile(StrikePractice.getInstance(), this.uuid);
        YamlConfiguration var2 = var1.getConfig();
        var2.set("language", this.language);
        var2.set("scoreboard-disabled", this.scoreboardDisabled);
        var2.set("duel-requests-disabled", this.duelRequestsDisabled);
        if (this.adminScoreboard || var2.getBoolean("admin-scoreboard")) {
            var2.set("admin-scoreboard", this.adminScoreboard);
        }
        var2.set("hide-other-players", this.hideOtherPlayers);
        var1.save();
    }

    public String getLanguage() {
        return this.language;
    }

    public void setLanguage(String var1, StrikePractice var2, boolean var3) {
        Player var4 = Bukkit.getPlayer(this.uuid);
        if (var1 == null || var1.equals("null")) {
            var1 = LanguageManager.getDefaultLanguage(var4);
        }
        String var5 = var1;
        Scheduler.runSync(
                () -> {
                    LanguageSelectEvent var5x = new LanguageSelectEvent(var4, var5);
                    Bukkit.getPluginManager().callEvent(var5x);
                    if (!var5x.isCancelled()) {
                        this.language = var5x.getLanguage();
                        if (var3 && var4 != null) {
                            var2.sendMessage(
                                    var4, "language-set", MapUtil.mapOf("<language>", var5));
                        }
                    }
                });
    }

    public boolean isScoreboardDisabled() {
        return this.scoreboardDisabled;
    }

    public void setScoreboardDisabled(boolean var1) {
        this.scoreboardDisabled = var1;
    }

    public boolean isDuelRequestsDisabled() {
        return this.duelRequestsDisabled;
    }

    public boolean isHideOtherPlayers() {
        return this.hideOtherPlayers;
    }

    public void setHideOtherPlayers(boolean var1) {
        this.hideOtherPlayers = var1;
    }

    public void setDuelRequestsDisabled(boolean var1) {
        this.duelRequestsDisabled = var1;
    }

    public static Map<UUID, PlayerSettings> getSettings() {
        return settings;
    }

    public boolean isAdminScoreboard() {
        return this.adminScoreboard;
    }

    public void setAdminScoreboard(boolean var1) {
        this.adminScoreboard = var1;
    }

    public UUID getUUID() {
        return this.uuid;
    }

    public static PlayerSettings getPlayerSettings(UUID var0) {
        PlayerSettings var1 = settings.get(var0);
        if (var1 != null) {
            return var1;
        }
        PlayerSettings var2 = new PlayerSettings(var0);
        settings.put(var0, var2);
        return var2;
    }

    public static PlayerSettings getPlayerSettings(Player var0) {
        return getPlayerSettings(var0.getUniqueId());
    }

    public static boolean isStatsLoaded(Player var0) {
        return settings.containsKey(var0.getUniqueId());
    }
}
