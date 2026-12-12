package ga.strikepractice;

import dev.dejvokep.boostedyaml.block.implementation.Section;

import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.DefaultBattleKit;
import ga.strikepractice.battlekit.KitFile;
import ga.strikepractice.config.StrikeConfig;
import ga.strikepractice.language.LanguageItem;
import ga.strikepractice.spawnitems.SpawnItem;
import ga.strikepractice.utils.SPDebugger;

import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class FileManager {
    private final StrikePractice plugin;
    private KitFile kitFile;
    private StrikeConfig messagesConfig;
    private File languageItemsFile;
    private YamlConfiguration langItems;
    private File fightsFile;
    private YamlConfiguration fightsConfig;
    private File spawnItemsFile;
    private YamlConfiguration spawnItemsConfig;
    private File dataFile;
    private YamlConfiguration dataConfig;
    private File miscFile;
    private YamlConfiguration miscConfig;
    private File ranksFile;
    private YamlConfiguration ranksConfig;
    private final Lazy scoreboardConfigDelegate;

    public FileManager(StrikePractice plugin) {
        this.plugin = plugin;
        this.scoreboardConfigDelegate = LazyKt.lazy((Function0) (new Function0<YamlConfiguration>() {
            public final YamlConfiguration invoke() {
                return FileManager.this.initScoreboardConfig();
            }
        }));
    }

    public final KitFile getKitFile() {
        return this.kitFile;
    }

    public final StrikeConfig getMessagesConfig() {
        return this.messagesConfig;
    }

    public final File getLanguageItemsFile() {
        return this.languageItemsFile;
    }

    public final YamlConfiguration getLangItems() {
        return this.langItems;
    }

    public final File getFightsFile() {
        return this.fightsFile;
    }

    public final YamlConfiguration getFightsConfig() {
        return this.fightsConfig;
    }

    public final File getSpawnItemsFile() {
        return this.spawnItemsFile;
    }

    public final YamlConfiguration getSpawnItemsConfig() {
        return this.spawnItemsConfig;
    }

    public final File getDataFile() {
        return this.dataFile;
    }

    public final YamlConfiguration getDataConfig() {
        return this.dataConfig;
    }

    public final File getMiscFile() {
        return this.miscFile;
    }

    public final YamlConfiguration getMiscConfig() {
        return this.miscConfig;
    }

    public final File getRanksFile() {
        return this.ranksFile;
    }

    public final YamlConfiguration getRanksConfig() {
        return this.ranksConfig;
    }

    public final YamlConfiguration getScoreboardConfig() {
        Lazy scoreboardConfigDelegate = this.scoreboardConfigDelegate;
        return (YamlConfiguration) scoreboardConfigDelegate.getValue();
    }

    public final void reloadMessages() {
        if (this.messagesConfig != null) {
            this.messagesConfig.reload();
        }
    }

    public final void reloadScoreboard() {
        File file = new File(this.plugin.getDataFolder(), "scoreboard.yml");
        if (!file.exists()) {
            this.plugin.saveResource("scoreboard.yml", false);
        }
        try {
            this.getScoreboardConfig().load(file);
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Could not reload scoreboard.yml, keeping old values.");
            failure.printStackTrace();
        }
    }

    public final void createMessagesFile() {
        SPDebugger.debug("Creating messages.yml");
        File file = new File(this.plugin.getDataFolder(), "messages.yml");
        try {
            this.messagesConfig = new StrikeConfig(file, this.plugin.getResource("messages.yml"));
        } catch (IOException ioException) {
            throw new RuntimeException(ioException);
        }
    }

    public final void createMiscFile() {
        SPDebugger.debug("Creating misc.yml");
        this.miscFile = new File(this.plugin.getDataFolder(), "misc.yml");
        File miscFile = this.miscFile;
        Intrinsics.checkNotNull(this.miscFile);
        if (!miscFile.exists()) {
            this.plugin.saveResource("misc.yml", false);
        }
        this.miscConfig = YamlConfiguration.loadConfiguration(this.miscFile);
    }

    public final void reloadMisc() {
        if (this.miscFile != null) {
            File miscFile = this.miscFile;
            Intrinsics.checkNotNull(this.miscFile);
            if (miscFile.exists()) {
                this.miscConfig = YamlConfiguration.loadConfiguration(this.miscFile);
                return;
            }
        }
        this.createMiscFile();
    }

    public final void createRanksFile() {
        SPDebugger.debug("Creating ranks.yml");
        this.ranksFile = new File(this.plugin.getDataFolder(), "ranks.yml");
        File ranksFile = this.ranksFile;
        Intrinsics.checkNotNull(this.ranksFile);
        if (!ranksFile.exists()) {
            this.plugin.saveResource("ranks.yml", false);
        }
        this.ranksConfig = YamlConfiguration.loadConfiguration(this.ranksFile);
    }

    public final void createDataFile() {
        SPDebugger.debug("Creating dataFile");
        this.dataFile = new File(this.plugin.getDataFolder(), "data.dat");
        File dataFile = this.dataFile;
        Intrinsics.checkNotNull(this.dataFile);
        if (!dataFile.exists()) {
            this.plugin.saveResource("data.dat", false);
        }
        this.dataConfig = YamlConfiguration.loadConfiguration(this.dataFile);
    }

    public final void createFightFile() {
        SPDebugger.debug("Creating fights.yml");
        this.fightsFile = new File(this.plugin.getDataFolder(), "fights.yml");
        File fightsFile = this.fightsFile;
        Intrinsics.checkNotNull(this.fightsFile);
        if (!fightsFile.exists()) {
            this.plugin.saveResource("fights.yml", false);
        }
        this.fightsConfig = YamlConfiguration.loadConfiguration(this.fightsFile);
    }

    public final void saveKits() {
        SPDebugger.debug("Saving kits");
        List kits = this.plugin.kits;
        if (!(!kits.isEmpty() || StrikePractice.hasArenasAndKits)) {
            return;
        }

        KitFile kitFile = this.kitFile;
        Intrinsics.checkNotNull(this.kitFile);
        kitFile.getConfig().set("kits", this.plugin.kits);
        KitFile configFile = this.kitFile;
        Intrinsics.checkNotNull(this.kitFile);
        configFile.save();
    }

    public final void loadSpawnItems() {
        SPDebugger.debug("Loading spawnitems.yml");
        this.plugin.spawnItems.clear();
        this.spawnItemsFile = new File(this.plugin.getDataFolder(), "spawnitems.yml");
        File spawnItemsFile = this.spawnItemsFile;
        Intrinsics.checkNotNull(this.spawnItemsFile);
        if (!spawnItemsFile.exists()) {
            this.plugin.saveResource("spawnitems.yml", false);
        }
        this.spawnItemsConfig = YamlConfiguration.loadConfiguration(this.spawnItemsFile);
        if (this.spawnItemsConfig == null) {
            return;
        }

        List list = this.spawnItemsConfig.getList("spawn-items");
        if (list == null) {
            return;
        }

        Iterable source = list;
        for (Object element : source) {
            Object rawSpawnItem = element;
            if (rawSpawnItem instanceof SpawnItem && !this.plugin.spawnItems.contains(rawSpawnItem)) {
                this.plugin.spawnItems.add((SpawnItem) rawSpawnItem);
            }
        }
    }

    public final void saveSpawnItems() {
        SPDebugger.debug("Saving spawnitems.yml");
        YamlConfiguration spawnItemsConfig = this.spawnItemsConfig;
        Intrinsics.checkNotNull(this.spawnItemsConfig);
        spawnItemsConfig.set("spawn-items", this.plugin.spawnItems);
        try {
            spawnItemsConfig = this.spawnItemsConfig;
            Intrinsics.checkNotNull(this.spawnItemsConfig);
            spawnItemsConfig.save(this.spawnItemsFile);
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }

    public final void makeKitsFileIfDoesNotExist() {
        SPDebugger.debug("Make KitFile");
        this.kitFile = new KitFile(this.plugin);
    }

    public final void loadLanguageItems() {
        SPDebugger.debug("Loading languageitems.yml");
        this.languageItemsFile = new File(this.plugin.getDataFolder(), "languageitems.yml");
        File languageItemsFile = this.languageItemsFile;
        Intrinsics.checkNotNull(this.languageItemsFile);
        if (!languageItemsFile.exists()) {
            this.plugin.saveResource("languageitems.yml", false);
        }
        this.langItems = YamlConfiguration.loadConfiguration(this.languageItemsFile);
        this.plugin.languageItems.clear();
        if (this.langItems == null) {
            return;
        }

        List list = this.langItems.getList("language-items");
        if (list == null) {
            return;
        }

        Iterable source = list;
        for (Object element : source) {
            Object rawLanguageItem = element;
            if (rawLanguageItem instanceof LanguageItem) {
                boolean found = false;
                for (LanguageItem languageItem : this.plugin.languageItems) {
                    if (languageItem.getItem() != null && ((LanguageItem) rawLanguageItem).getItem() != null
                            && Intrinsics.areEqual(languageItem.getItem(),
                            ((LanguageItem) rawLanguageItem).getItem()) && languageItem.getLanguage() != null
                            && ((LanguageItem) rawLanguageItem).getLanguage() != null && Intrinsics.areEqual(
                            ((LanguageItem) rawLanguageItem).getLanguage(), languageItem.getLanguage())
                            && languageItem.getSlot() == ((LanguageItem) rawLanguageItem).getSlot()) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    this.plugin.languageItems.add((LanguageItem) rawLanguageItem);
                }
            }
        }
    }

    public final void saveLanguageItems() {
        SPDebugger.debug("Saving languageitems.yml");
        YamlConfiguration langItems = this.langItems;
        Intrinsics.checkNotNull(this.langItems);
        Set languageItems = this.plugin.languageItems;
        langItems.set("language-items", CollectionsKt.toList(languageItems));
        try {
            langItems = this.langItems;
            Intrinsics.checkNotNull(this.langItems);
            langItems.save(this.languageItemsFile);
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }

    public final void addFight(BattleKit kit) {
        try {
            CompletableFuture.runAsync(() -> FileManager.saveKit(kit, this));
        } catch (Exception ignored) {
            Bukkit.getLogger().info("Failed to add fight to fights.yml. This is harmless but please report it.");
        }
    }

    public final void loadKits() {
        SPDebugger.debug("Loading kits.yml");
        this.makeKitsFileIfDoesNotExist();
        this.plugin.kits.clear();
        KitFile kitFile = this.kitFile;
        Intrinsics.checkNotNull(this.kitFile);
        if (kitFile.getConfig().getList("kits") == null) {
            return;
        }

        kitFile = this.kitFile;
        Intrinsics.checkNotNull(this.kitFile);
        for (Object rawDefaultBattleKit : kitFile.getConfig().getList("kits")) {
            if (rawDefaultBattleKit instanceof BattleKit) {
                this.plugin.kits.add((DefaultBattleKit) rawDefaultBattleKit);
            }
        }
    }

    public final void saveDataFile() {
        SPDebugger.debug("Saving data file");
        try {
            YamlConfiguration dataConfig = this.dataConfig;
            Intrinsics.checkNotNull(this.dataConfig);
            dataConfig.save(this.dataFile);
        } catch (IOException ioException) {
            ioException.printStackTrace();
        }
    }

    private final YamlConfiguration initScoreboardConfig() {
        SPDebugger.debug("Init scoreboard.yml");
        Section section = this.plugin.getConfiguration().getSection("scoreboard");
        File file = new File(this.plugin.getDataFolder(), "scoreboard.yml");
        boolean created;
        try {
            created = file.createNewFile();
        } catch (IOException ioException) {
            throw new RuntimeException(ioException);
        }
        if (created) {
            this.plugin.saveResource("scoreboard.yml", true);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        if (section != null) {
            if (config.getConfigurationSection("scoreboard") != null && !created) {
                Bukkit.getLogger().warning(
                        "scoreboard section exists in scoreboard.yml but also still exists in config.yml. Assuming scoreboard.yml is correct and not copying.Copy the entire 'scoreboard:' (including that 'scoreboard:') section from the config.yml manually to scoreboard.yml if you want to use the one found in config.yml");
            } else {
                Bukkit.getLogger().info("Copying old scoreboard config from config.yml to scoreboard.yml");
                config.set("scoreboard", section);
                try {
                    config.save(file);
                } catch (IOException ioException) {
                    throw new RuntimeException(ioException);
                }
                Bukkit.getLogger().info("Scoreboard config copied! Deleting old section");
                this.plugin.getConfiguration().set("scoreboard", null);
                this.plugin.saveConfig();
            }
        }
        return config;
    }

    private static final void saveKit(BattleKit $kit, FileManager this$0) {
        if (!StrikePractice.getInstance().kits.contains($kit)) {
            return;
        }

        YamlConfiguration config = this$0.fightsConfig;
        Intrinsics.checkNotNull(this$0.fightsConfig);
        if (config.get($kit.getName()) == null) {
            config = this$0.fightsConfig;
            Intrinsics.checkNotNull(this$0.fightsConfig);
            config.set($kit.getName(), 1);
        } else {
            config = this$0.fightsConfig;
            Intrinsics.checkNotNull(this$0.fightsConfig);
            int slot = config.getInt($kit.getName());
            config = this$0.fightsConfig;
            Intrinsics.checkNotNull(this$0.fightsConfig);
            config.set($kit.getName(), slot + 1);
        }
        try {
            config = this$0.fightsConfig;
            Intrinsics.checkNotNull(this$0.fightsConfig);
            config.save(this$0.fightsFile);
        } catch (IOException ignored) {
            Bukkit.getLogger().warning("Failed to save fight statistics (fights.yml). This is harmless.");
        }
    }
}
