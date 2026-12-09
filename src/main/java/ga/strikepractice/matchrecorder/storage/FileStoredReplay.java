package ga.strikepractice.matchrecorder.storage;

import ga.strikepractice.StrikePractice;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class FileStoredReplay implements StoredReplay {

    private final StrikePractice plugin;

    private File file;

    private YamlConfiguration config;

    private String name;

    public FileStoredReplay(StrikePractice var1, String var2) {
        this.plugin = var1;
        this.name = var2;
        this.createFile();
    }

    public FileStoredReplay(StrikePractice var1, File var2) {
        this.plugin = var1;
        this.file = var2;
        this.config = YamlConfiguration.loadConfiguration(var2);
    }

    private void createFile() {
        File var1 = new File(this.plugin.getDataFolder(), "matches");
        var1.mkdirs();
        this.file =
                new File(
                        this.plugin.getDataFolder(),
                        "matches" + File.separator + this.name + ".yml");
        if (!this.file.exists()) {
            try {
                this.file.createNewFile();
            } catch (IOException var3) {
            }
        }
        this.config = YamlConfiguration.loadConfiguration(this.file);
    }

    @Override
    public YamlConfiguration getConfig() {
        return this.config;
    }

    @Override
    public void save() {
        try {
            this.getConfig().save(this.file);
        } catch (IOException var2) {
            var2.printStackTrace();
        }
    }

    @Override
    public void reload() {
        File var1 = new File(this.plugin.getDataFolder(), "matches");
        var1.mkdirs();
        this.file =
                new File(
                        this.plugin.getDataFolder(),
                        "matches" + File.separator + this.name + ".yml");
        this.config = YamlConfiguration.loadConfiguration(this.file);
    }
}
