package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class KitFile {

    private final StrikePractice plugin;

    private YamlConfiguration config;

    private File file;

    public KitFile(StrikePractice var1) {
        this.plugin = var1;
        this.create();
    }

    private void create() {
        this.file = new File(this.plugin.getDataFolder(), "kits.yml");
        if (!this.file.exists()) {
            this.plugin.saveResource("kits.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(this.file);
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
