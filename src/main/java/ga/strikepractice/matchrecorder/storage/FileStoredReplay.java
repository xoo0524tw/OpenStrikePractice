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

    public FileStoredReplay(StrikePractice plugin, String name) {
        this.plugin = plugin;
        this.name = name;
        this.createFile();
    }

    public FileStoredReplay(StrikePractice plugin, File file) {
        this.plugin = plugin;
        this.file = file;
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    private void createFile() {
        File file = new File(this.plugin.getDataFolder(), "matches");
        file.mkdirs();
        this.file = new File(this.plugin.getDataFolder(), "matches" + File.separator + this.name + ".yml");
        if (!this.file.exists()) {
            try {
                this.file.createNewFile();
            } catch (IOException ignored) {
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
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }

    @Override
    public void reload() {
        File file = new File(this.plugin.getDataFolder(), "matches");
        file.mkdirs();
        this.file = new File(this.plugin.getDataFolder(), "matches" + File.separator + this.name + ".yml");
        this.config = YamlConfiguration.loadConfiguration(this.file);
    }
}
