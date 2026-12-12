package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ArenaFile {
    private final StrikePractice plugin;
    private File file;
    private YamlConfiguration config;

    public ArenaFile(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public void create() {
        this.file = new File(this.plugin.getDataFolder(), File.separator + "arenas.yml");
        if (!this.file.exists()) {
            try {
                this.file.createNewFile();
            } catch (IOException ioException) {
                ioException.printStackTrace();
                return;
            }
        }
        this.config = YamlConfiguration.loadConfiguration(this.file);
    }

    public YamlConfiguration getConfig() {
        return this.config;
    }

    public File getFile() {
        return this.file;
    }

    public void save() {
        try {
            this.getConfig().save(this.getFile());
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }
}
