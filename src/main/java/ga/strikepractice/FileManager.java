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

    public FileManager(StrikePractice var1) {
        this.plugin = var1;
        this.scoreboardConfigDelegate =
                LazyKt.lazy(
                        (Function0)
                                (new Function0<YamlConfiguration>() {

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
        Lazy var1 = this.scoreboardConfigDelegate;
        return (YamlConfiguration) var1.getValue();
    }

    public final void reloadMessages() {
        if (this.messagesConfig != null) {
            this.messagesConfig.reload();
        }
    }

    public final void reloadScoreboard() {
        File var1 = new File(this.plugin.getDataFolder(), "scoreboard.yml");
        if (!var1.exists()) {
            this.plugin.saveResource("scoreboard.yml", false);
        }
        try {
            this.getScoreboardConfig().load(var1);
        } catch (Exception var3) {
            Bukkit.getLogger().warning("Could not reload scoreboard.yml, keeping old values.");
            var3.printStackTrace();
        }
    }

    public final void createMessagesFile() {
        SPDebugger.debug("Creating messages.yml");
        File var7 = new File(this.plugin.getDataFolder(), "messages.yml");
        try {
            this.messagesConfig = new StrikeConfig(var7, this.plugin.getResource("messages.yml"));
        } catch (IOException var8) {
            throw new RuntimeException(var8);
        }
    }

    public final void createMiscFile() {
        SPDebugger.debug("Creating misc.yml");
        this.miscFile = new File(this.plugin.getDataFolder(), "misc.yml");
        File var7 = this.miscFile;
        Intrinsics.checkNotNull(this.miscFile);
        if (!var7.exists()) {
            this.plugin.saveResource("misc.yml", false);
        }
        this.miscConfig = YamlConfiguration.loadConfiguration(this.miscFile);
    }

    public final void reloadMisc() {
        if (this.miscFile != null) {
            File var10000 = this.miscFile;
            Intrinsics.checkNotNull(this.miscFile);
            if (var10000.exists()) {
                this.miscConfig = YamlConfiguration.loadConfiguration(this.miscFile);
                return;
            }
        }
        this.createMiscFile();
    }

    public final void createRanksFile() {
        SPDebugger.debug("Creating ranks.yml");
        this.ranksFile = new File(this.plugin.getDataFolder(), "ranks.yml");
        File var7 = this.ranksFile;
        Intrinsics.checkNotNull(this.ranksFile);
        if (!var7.exists()) {
            this.plugin.saveResource("ranks.yml", false);
        }
        this.ranksConfig = YamlConfiguration.loadConfiguration(this.ranksFile);
    }

    public final void createDataFile() {
        SPDebugger.debug("Creating dataFile");
        this.dataFile = new File(this.plugin.getDataFolder(), "data.dat");
        File var7 = this.dataFile;
        Intrinsics.checkNotNull(this.dataFile);
        if (!var7.exists()) {
            this.plugin.saveResource("data.dat", false);
        }
        this.dataConfig = YamlConfiguration.loadConfiguration(this.dataFile);
    }

    public final void createFightFile() {
        SPDebugger.debug("Creating fights.yml");
        this.fightsFile = new File(this.plugin.getDataFolder(), "fights.yml");
        File var7 = this.fightsFile;
        Intrinsics.checkNotNull(this.fightsFile);
        if (!var7.exists()) {
            this.plugin.saveResource("fights.yml", false);
        }
        this.fightsConfig = YamlConfiguration.loadConfiguration(this.fightsFile);
    }

    public final void saveKits() {
        SPDebugger.debug("Saving kits");
        List var7 = this.plugin.kits;
        if (!var7.isEmpty() || StrikePractice.hasArenasAndKits) {
            KitFile var8 = this.kitFile;
            Intrinsics.checkNotNull(this.kitFile);
            var8.getConfig().set("kits", this.plugin.kits);
            KitFile var9 = this.kitFile;
            Intrinsics.checkNotNull(this.kitFile);
            var9.save();
        }
    }

    public final void loadSpawnItems() {
        SPDebugger.debug("Loading spawnitems.yml");
        this.plugin.spawnItems.clear();
        this.spawnItemsFile = new File(this.plugin.getDataFolder(), "spawnitems.yml");
        File var13 = this.spawnItemsFile;
        Intrinsics.checkNotNull(this.spawnItemsFile);
        if (!var13.exists()) {
            this.plugin.saveResource("spawnitems.yml", false);
        }
        this.spawnItemsConfig = YamlConfiguration.loadConfiguration(this.spawnItemsFile);
        if (this.spawnItemsConfig != null) {
            List var14 = this.spawnItemsConfig.getList("spawn-items");
            if (var14 != null) {
                Iterable var12 = var14;
                for (Object var6 : var12) {
                    Object var7 = var6;
                    if (var7 instanceof SpawnItem && !this.plugin.spawnItems.contains(var7)) {
                        this.plugin.spawnItems.add((SpawnItem) var7);
                    }
                }
            }
        }
    }

    public final void saveSpawnItems() {
        SPDebugger.debug("Saving spawnitems.yml");
        YamlConfiguration var8 = this.spawnItemsConfig;
        Intrinsics.checkNotNull(this.spawnItemsConfig);
        var8.set("spawn-items", this.plugin.spawnItems);
        try {
            var8 = this.spawnItemsConfig;
            Intrinsics.checkNotNull(this.spawnItemsConfig);
            var8.save(this.spawnItemsFile);
        } catch (IOException var7) {
            var7.printStackTrace();
        }
    }

    public final void makeKitsFileIfDoesNotExist() {
        SPDebugger.debug("Make KitFile");
        this.kitFile = new KitFile(this.plugin);
    }

    public final void loadLanguageItems() {
        SPDebugger.debug("Loading languageitems.yml");
        this.languageItemsFile = new File(this.plugin.getDataFolder(), "languageitems.yml");
        File var16 = this.languageItemsFile;
        Intrinsics.checkNotNull(this.languageItemsFile);
        if (!var16.exists()) {
            this.plugin.saveResource("languageitems.yml", false);
        }
        this.langItems = YamlConfiguration.loadConfiguration(this.languageItemsFile);
        this.plugin.languageItems.clear();
        if (this.langItems != null) {
            List var17 = this.langItems.getList("language-items");
            if (var17 != null) {
                Iterable var15 = var17;
                for (Object var6 : var15) {
                    Object var7 = var6;
                    if (var7 instanceof LanguageItem) {
                        boolean var9 = false;
                        for (LanguageItem var11 : this.plugin.languageItems) {
                            if (var11.getItem() != null
                                    && ((LanguageItem) var7).getItem() != null
                                    && Intrinsics.areEqual(
                                            var11.getItem(), ((LanguageItem) var7).getItem())
                                    && var11.getLanguage() != null
                                    && ((LanguageItem) var7).getLanguage() != null
                                    && Intrinsics.areEqual(
                                            ((LanguageItem) var7).getLanguage(),
                                            var11.getLanguage())
                                    && var11.getSlot() == ((LanguageItem) var7).getSlot()) {
                                var9 = true;
                                break;
                            }
                        }
                        if (!var9) {
                            this.plugin.languageItems.add((LanguageItem) var7);
                        }
                    }
                }
            }
        }
    }

    public final void saveLanguageItems() {
        SPDebugger.debug("Saving languageitems.yml");
        YamlConfiguration var8 = this.langItems;
        Intrinsics.checkNotNull(this.langItems);
        Set var10002 = this.plugin.languageItems;
        var8.set("language-items", CollectionsKt.toList(var10002));
        try {
            var8 = this.langItems;
            Intrinsics.checkNotNull(this.langItems);
            var8.save(this.languageItemsFile);
        } catch (IOException var7) {
            var7.printStackTrace();
        }
    }

    public final void addFight(BattleKit kit) {
        try {
            CompletableFuture.runAsync(() -> FileManager.saveKit(kit, this));
        } catch (Exception var3) {
            Bukkit.getLogger()
                    .info(
                            "Failed to add fight to fights.yml. This is harmless but please report it.");
        }
    }

    public final void loadKits() {
        SPDebugger.debug("Loading kits.yml");
        this.makeKitsFileIfDoesNotExist();
        this.plugin.kits.clear();
        KitFile var9 = this.kitFile;
        Intrinsics.checkNotNull(this.kitFile);
        if (var9.getConfig().getList("kits") != null) {
            var9 = this.kitFile;
            Intrinsics.checkNotNull(this.kitFile);
            for (Object var8 : var9.getConfig().getList("kits")) {
                if (var8 instanceof BattleKit) {
                    this.plugin.kits.add((DefaultBattleKit) var8);
                }
            }
        }
    }

    public final void saveDataFile() {
        SPDebugger.debug("Saving data file");
        try {
            YamlConfiguration var8 = this.dataConfig;
            Intrinsics.checkNotNull(this.dataConfig);
            var8.save(this.dataFile);
        } catch (IOException var7) {
            var7.printStackTrace();
        }
    }

    private final YamlConfiguration initScoreboardConfig() {
        SPDebugger.debug("Init scoreboard.yml");
        Section var8 = this.plugin.getConfiguration().getSection("scoreboard");
        File var9 = new File(this.plugin.getDataFolder(), "scoreboard.yml");
        boolean var10;
        try {
            var10 = var9.createNewFile();
        } catch (IOException var11) {
            throw new RuntimeException(var11);
        }
        if (var10) {
            this.plugin.saveResource("scoreboard.yml", true);
        }
        YamlConfiguration var4 = YamlConfiguration.loadConfiguration(var9);
        if (var8 != null) {
            if (var4.getConfigurationSection("scoreboard") != null && !var10) {
                Bukkit.getLogger()
                        .warning(
                                "scoreboard section exists in scoreboard.yml but also still exists in config.yml. Assuming scoreboard.yml is correct and not copying.Copy the entire 'scoreboard:' (including that 'scoreboard:') section from the config.yml manually to scoreboard.yml if you want to use the one found in config.yml");
            } else {
                Bukkit.getLogger()
                        .info("Copying old scoreboard config from config.yml to scoreboard.yml");
                var4.set("scoreboard", var8);
                try {
                    var4.save(var9);
                } catch (IOException var12) {
                    throw new RuntimeException(var12);
                }
                Bukkit.getLogger().info("Scoreboard config copied! Deleting old section");
                this.plugin.getConfiguration().set("scoreboard", null);
                this.plugin.saveConfig();
            }
        }
        return var4;
    }

    private static final void saveKit(BattleKit $kit, FileManager this$0) {
        if (StrikePractice.getInstance().kits.contains($kit)) {
            YamlConfiguration var10000 = this$0.fightsConfig;
            Intrinsics.checkNotNull(this$0.fightsConfig);
            if (var10000.get($kit.getName()) == null) {
                var10000 = this$0.fightsConfig;
                Intrinsics.checkNotNull(this$0.fightsConfig);
                var10000.set($kit.getName(), 1);
            } else {
                var10000 = this$0.fightsConfig;
                Intrinsics.checkNotNull(this$0.fightsConfig);
                int var2 = var10000.getInt($kit.getName());
                var10000 = this$0.fightsConfig;
                Intrinsics.checkNotNull(this$0.fightsConfig);
                var10000.set($kit.getName(), var2 + 1);
            }
            try {
                var10000 = this$0.fightsConfig;
                Intrinsics.checkNotNull(this$0.fightsConfig);
                var10000.save(this$0.fightsFile);
            } catch (IOException var3) {
                Bukkit.getLogger()
                        .warning("Failed to save fight statistics (fights.yml). This is harmless.");
            }
        }
    }
}
