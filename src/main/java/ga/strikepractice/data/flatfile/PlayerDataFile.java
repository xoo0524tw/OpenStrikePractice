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
    public PlayerDataFile(StrikePractice var1, String var2) {
        this(var1, UUID.fromString(var2), true);
    }

    public PlayerDataFile(StrikePractice var1, UUID var2) {
        this(var1, var2, true);
    }

    public PlayerDataFile(StrikePractice var1, UUID var2, boolean var3) {
        this.plugin = var1;
        this.uuid = var2;
        this.load(var3);
    }

    @Deprecated
    public PlayerDataFile(StrikePractice var1, String var2, boolean var3) {
        this(var1, UUID.fromString(var2), var3);
    }

    public void load(boolean var1) {
        boolean var2 = false;
        File var3 = new File(this.plugin.getDataFolder(), "playerdata");
        var3.mkdirs();
        this.file =
                new File(
                        this.plugin.getDataFolder(),
                        "playerdata" + File.separator + this.uuid + ".yml");
        if (!this.file.exists() && var1) {
            if (Bukkit.getPlayer(this.uuid) == null) {
                SPDebugger.debug(
                        "StrikePractice >> PlayerDataFile.load() - Player seems to be a bot (not online). UUID: "
                                + this.uuid);
                return;
            }
            Bukkit.getLogger()
                    .info("StrikePractice >> Creating a new playerdata file. UUID: " + this.uuid);
            try {
                this.file.createNewFile();
                var2 = true;
            } catch (IOException var6) {
                var6.printStackTrace();
            }
        }
        if (this.file.exists()) {
            this.config = YamlConfiguration.loadConfiguration(this.file);
            Player var4 = Bukkit.getPlayer(this.uuid);
            if (var4 != null && !var4.getName().equals(this.config.get("username"))) {
                this.config.set("username", var4.getName());
                if (!var2) {
                    this.save();
                }
            }
            if (var2) {
                this.config.set(
                        "scoreboard-disabled",
                        this.plugin
                                .getConfiguration()
                                .getBoolean("player-settings.default-values.scoreboard-disabled"));
                this.config.set(
                        "duel-requests-disabled",
                        this.plugin
                                .getConfiguration()
                                .getBoolean(
                                        "player-settings.default-values.duel-requests-disabled"));
                boolean var5 =
                        this.plugin
                                .getConfiguration()
                                .getBoolean("player-settings.default-values.admin-scoreboard");
                if (var5) {
                    this.config.set("admin-scoreboard", var5);
                }
                this.config.set(
                        "hide-other-players",
                        this.plugin
                                .getConfiguration()
                                .getBoolean("player-settings.default-values.hide-players"));
                this.save();
            }
        }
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
        } catch (IOException var2) {
            var2.printStackTrace();
        }
    }
}
