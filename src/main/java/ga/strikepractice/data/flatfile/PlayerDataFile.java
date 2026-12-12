package ga.strikepractice.data.flatfile;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public class PlayerDataFile {
    private final StrikePractice plugin;
    private YamlConfiguration config;
    private File file;
    private final UUID uuid;

    @Deprecated
    public PlayerDataFile(StrikePractice plugin, String uuidString) {
        this(plugin, UUID.fromString(uuidString), true);
    }

    public PlayerDataFile(StrikePractice plugin, UUID playerId) {
        this(plugin, playerId, true);
    }

    public PlayerDataFile(StrikePractice plugin, UUID uuid, boolean createIfMissing) {
        this.plugin = plugin;
        this.uuid = uuid;
        this.load(createIfMissing);
    }

    @Deprecated
    public PlayerDataFile(StrikePractice plugin, String uuidString, boolean createIfMissing) {
        this(plugin, UUID.fromString(uuidString), createIfMissing);
    }

    public void load(boolean createIfMissing) {
        boolean loaded = false;
        File file = new File(this.plugin.getDataFolder(), "playerdata");
        file.mkdirs();
        this.file = new File(this.plugin.getDataFolder(), "playerdata" + File.separator + this.uuid + ".yml");
        if (!this.file.exists() && createIfMissing) {
            if (Bukkit.getPlayer(this.uuid) == null) {
                SPDebugger.debug(
                        "StrikePractice >> PlayerDataFile.load() - Player seems to be a bot (not online). UUID: "
                        + this.uuid);
                return;
            }
            Bukkit.getLogger().info("StrikePractice >> Creating a new playerdata file. UUID: " + this.uuid);
            try {
                this.file.createNewFile();
                loaded = true;
            } catch (IOException ioException) {
                ioException.printStackTrace();
            }
        }
        if (!this.file.exists()) {
            return;
        }

        this.config = YamlConfiguration.loadConfiguration(this.file);
        Player player = Bukkit.getPlayer(this.uuid);
        if (player != null && !player.getName().equals(this.config.get("username"))) {
            this.config.set("username", player.getName());
            if (!loaded) {
                this.save();
            }
        }
        if (!loaded) {
            return;
        }

        this.config.set("scoreboard-disabled", this.plugin.getConfiguration()
                .getBoolean("player-settings.default-values.scoreboard-disabled"));
        this.config.set("duel-requests-disabled", this.plugin.getConfiguration()
                .getBoolean("player-settings.default-values.duel-requests-disabled"));
        boolean playerSettingsDefaultValuesAdminScoreboard =
                this.plugin.getConfiguration().getBoolean("player-settings.default-values.admin-scoreboard");
        if (playerSettingsDefaultValuesAdminScoreboard) {
            this.config.set("admin-scoreboard", playerSettingsDefaultValuesAdminScoreboard);
        }
        this.config.set("hide-other-players", this.plugin.getConfiguration()
                .getBoolean("player-settings.default-values.hide-players"));
        this.save();
    }

    public File getFile() {
        return this.file;
    }

    public YamlConfiguration getConfig() {
        return this.config;
    }

    public void save() {
        try {
            this.getConfig().save(this.getFile());
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }
}
