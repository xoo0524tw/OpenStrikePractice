package ga.strikepractice;

import ga.strikepractice.api.DefaultStrikePracticeAPI;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.ArenaChunkTicketManager;
import ga.strikepractice.arena.ArenaCommand;
import ga.strikepractice.arena.ArenaEntityTracker;
import ga.strikepractice.arena.ArenaLeaveRunnable;
import ga.strikepractice.arena.ArenasManager;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.arena.KeepArenasLoaded;
import ga.strikepractice.arena.reset.ArenaResetSystem;
import ga.strikepractice.arena.reset.RollbackListener;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitCommand;
import ga.strikepractice.battlekit.DefaultBattleKit;
import ga.strikepractice.bot.BotManager;
import ga.strikepractice.bstats.CustomCharts;
import ga.strikepractice.bstats.Metrics;
import ga.strikepractice.clients.ClientManager;
import ga.strikepractice.config.StrikeConfig;
import ga.strikepractice.data.DatabaseManager;
import ga.strikepractice.data.JAndQListener;
import ga.strikepractice.data.flatfile.PlayerDataFile;
import ga.strikepractice.data.sql.MySQL;
import ga.strikepractice.delayedteleport.DelayedTeleportListener;
import ga.strikepractice.discord.webhook.FightWebhook;
import ga.strikepractice.epearlcooldown.PearlListener;
import ga.strikepractice.epearlcooldown.PearlManager;
import ga.strikepractice.fightinventory.FightInventoryListener;
import ga.strikepractice.fightinventory.FightInventoryManager;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.FightsListener;
import ga.strikepractice.fights.FireballsListener;
import ga.strikepractice.fights.MatchListener;
import ga.strikepractice.fights.SurrenderCommand;
import ga.strikepractice.fights.TeleportListener;
import ga.strikepractice.fights.arenaselector.ArenaSelector;
import ga.strikepractice.fights.arenaselector.ArenaSelectorListener;
import ga.strikepractice.fights.botduel.BotDuelCommand;
import ga.strikepractice.fights.duel.BedWars;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.duel.DuelRequestSender;
import ga.strikepractice.fights.duel.ParkourListener;
import ga.strikepractice.fights.elo.EloCalculator;
import ga.strikepractice.fights.other.FFAManager;
import ga.strikepractice.fights.party.PartyRequestSender;
import ga.strikepractice.fights.party.actions.PartyActionsManager;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueManager;
import ga.strikepractice.fights.queue.MatchLimitCommand;
import ga.strikepractice.fights.queue.MatchLimitRunnable;
import ga.strikepractice.fights.queue.PremiumMatchesCommand;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.fights.queue.QueueRunner;
import ga.strikepractice.fights.ranks.RankListener;
import ga.strikepractice.fights.ranks.RankManager;
import ga.strikepractice.fights.ranks.RanksCommand;
import ga.strikepractice.fights.requests.FightRequest;
import ga.strikepractice.hostedevents.EventCommand;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.automaticevents.AutomaticEventTask;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.hostedevents.brackets.BracketsListener;
import ga.strikepractice.hostedevents.eventsgui.EventGUI;
import ga.strikepractice.hostedevents.eventsgui.EventGUIItem;
import ga.strikepractice.hostedevents.juggernaut.JuggernautCommand;
import ga.strikepractice.hostedevents.juggernaut.JuggernautListener;
import ga.strikepractice.hostedevents.koth.KOTHCommand;
import ga.strikepractice.hostedevents.koth.KOTHListener;
import ga.strikepractice.hostedevents.lms.LMSCommand;
import ga.strikepractice.hostedevents.lms.LMSListener;
import ga.strikepractice.hostedevents.sumo.SumoCommand;
import ga.strikepractice.hostedevents.sumo.SumoListener;
import ga.strikepractice.knockback.KnockbackListener;
import ga.strikepractice.knockback.KnockbackManager;
import ga.strikepractice.language.LanguageCommand;
import ga.strikepractice.language.LanguageItem;
import ga.strikepractice.language.LanguageItemCommand;
import ga.strikepractice.language.LanguageListener;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.RecordedMatchesManager;
import ga.strikepractice.matchrecorder.RecordedPlayer;
import ga.strikepractice.matchrecorder.recorder.PlayerRecorder;
import ga.strikepractice.matchrecorder.recorder.PlayerRecorderListener;
import ga.strikepractice.matchrecorder.replay.ReplayCommand;
import ga.strikepractice.matchrecorder.replay.ReplayInventoryListener;
import ga.strikepractice.menu.MenuManager;
import ga.strikepractice.misc.BottleDrop;
import ga.strikepractice.misc.BowHealth;
import ga.strikepractice.misc.ClicksPerSecond;
import ga.strikepractice.misc.DeathListener;
import ga.strikepractice.misc.EloReward;
import ga.strikepractice.misc.FFACommand;
import ga.strikepractice.misc.FightStartEndCommands;
import ga.strikepractice.misc.FirstOfApril;
import ga.strikepractice.misc.GoldenHeads;
import ga.strikepractice.misc.HungerListener;
import ga.strikepractice.misc.InstaVoidRunnable;
import ga.strikepractice.misc.LastInteractListener;
import ga.strikepractice.misc.PearlFix;
import ga.strikepractice.misc.PlayerHider;
import ga.strikepractice.misc.PracticeCommands;
import ga.strikepractice.misc.RegenListener;
import ga.strikepractice.misc.RemoveArrows;
import ga.strikepractice.misc.ReportHook;
import ga.strikepractice.misc.ReportedFight;
import ga.strikepractice.misc.SoupListener;
import ga.strikepractice.misc.ToggleSprintFix;
import ga.strikepractice.misc.VoidSpawnRunnable;
import ga.strikepractice.misc.WinnerCommands;
import ga.strikepractice.nms.NMSProvider;
import ga.strikepractice.npc.BotHitDelayFix;
import ga.strikepractice.npc.DifficultySelector;
import ga.strikepractice.packetlistener.channel.newer.CManagerNewer;
import ga.strikepractice.packetlistener.listener.TBPacketListener;
import ga.strikepractice.party.DefaultParty;
import ga.strikepractice.party.Party;
import ga.strikepractice.party.PartyCommand;
import ga.strikepractice.party.PartyListener;
import ga.strikepractice.party.PartySettingsListener;
import ga.strikepractice.placeholders.PlaceholderAPIManager;
import ga.strikepractice.placeholders.Placeholders;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.playerkits.PlayerKitsManager;
import ga.strikepractice.playerkits.customkit.CustomKitCommand;
import ga.strikepractice.playerkits.customkit.CustomKitListener;
import ga.strikepractice.playerkits.kiteditor.KitEditorCommand;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.playerkits.kiteditor.KitEditorListener;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.playersettings.PlayerSettingsCommand;
import ga.strikepractice.playersettings.PlayerSettingsInventory;
import ga.strikepractice.playersettings.PlayerSettingsInventoryListener;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.preview.PreviewListener;
import ga.strikepractice.protection.AntiFireListener;
import ga.strikepractice.protection.AntiLavaGenerator;
import ga.strikepractice.protection.AntiRainListener;
import ga.strikepractice.protection.BuildListener;
import ga.strikepractice.protection.CraftListener;
import ga.strikepractice.protection.GrassListener;
import ga.strikepractice.protection.OutsideArenasBuildListener;
import ga.strikepractice.protection.SpawnDamageListener;
import ga.strikepractice.protection.SpawnDropListener;
import ga.strikepractice.protection.ToolDropListener;
import ga.strikepractice.scoreboard.HealthBarListener;
import ga.strikepractice.scoreboard.ScoreboardCommand;
import ga.strikepractice.scoreboard.ScoreboardManager;
import ga.strikepractice.scoreboard.TagManager;
import ga.strikepractice.spawnitems.RematchItem;
import ga.strikepractice.spawnitems.SpawnItem;
import ga.strikepractice.spawnitems.SpawnItemCommand;
import ga.strikepractice.spawnitems.SpawnItemsListener;
import ga.strikepractice.spectator.SpectatorBotFightsListener;
import ga.strikepractice.spectator.SpectatorCommand;
import ga.strikepractice.spectator.SpectatorFightsListener;
import ga.strikepractice.spectator.SpectatorHandler;
import ga.strikepractice.spectator.SpectatorListener;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.stats.PlayerStatsSaver;
import ga.strikepractice.stats.SignStats;
import ga.strikepractice.stats.StatsCommand;
import ga.strikepractice.stats.StatsDeathListener;
import ga.strikepractice.stats.TopStatsCache;
import ga.strikepractice.update.ChangeLogFetcher;
import ga.strikepractice.update.JoinMessagesListener;
import ga.strikepractice.update.SpigotChecker;
import ga.strikepractice.utils.AdventureUtil;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.EconomyManager;
import ga.strikepractice.utils.FileUtils;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.PracticeUtils;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.SerializableProjectile;
import ga.strikepractice.utils.SimpleKitSelector;
import ga.strikepractice.utils.SimpleLagMeter;
import ga.strikepractice.utils.StringUtil;
import ga.strikepractice.utils.VersionUtil;
import ga.strikepractice.utils.signgui.SignGUI;
import ga.strikepractice.utils.world.WorldManager;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

public class StrikePractice extends JavaPlugin {

    public final String NO_DAMAGE = "StrikePracticeProtected";
    public final String META_IN_PARTY = "StrikePracticeParty";

    public static long started;
    public static long endedEnable;
    public static final Random random = new Random();
    public static boolean disabling;
    public static String stackArenasWorld;
    public static long dateFix;
    public static boolean performanceMode;
    public static boolean hasArenasAndKits;
    public static boolean ASYNC_EVERYTHING;
    private static final ga.strikepractice.api.StrikePracticeAPI API =
            new DefaultStrikePracticeAPI();

    public boolean isMySQL;
    public boolean citizens;
    public Set<LanguageItem> languageItems = new HashSet<>();
    public PracticeUtils practiceUtils = new PracticeUtils(this);
    public List<BattleKit> kits = new ArrayList<>();
    public List<SpawnItem> spawnItems = new ArrayList<>();
    public MySQL mySQL;

    private static StrikePractice instance;
    private SimpleDateFormat timeFormat;
    private BukkitAudiences audiences;
    private final PlayerKitsManager playerKitsHandler = new PlayerKitsManager(this);

    private ArenasManager arenasManager;
    private SpectatorHandler spectatorHandler;
    private final FileManager fileManager = new FileManager(this);
    private TagManager tagManager;
    private BotDuelCommand botDuelCommand;
    private EconomyManager economyManager;
    private final WorldManager worldManager = new WorldManager();
    private NMSProvider nmsProvider;
    private RecordedMatchesManager recordedMatchesManager;
    private final StrikePracticeCommand spCommand = new StrikePracticeCommand(this);
    public Placeholders placeholders;
    private final FightInventoryManager fightInventoryManager = new FightInventoryManager(this);

    private PlayerHider playerHider;
    private KnockbackManager knockbackManager;
    private EventGUI eventGUI;
    private FFAManager ffaManager;
    private RankManager rankManager;
    private PearlListener pearlListener;
    public QueueManager queueManager;
    private PartyQueueManager partyQueueManager;
    private RematchItem rematchItem;
    private KitEditorGUI kitEditorGUI;

    private ClientManager clientManager;
    private DatabaseManager databaseManager;
    private MenuManager menuManager;
    private BotManager botManager;
    private ArenaResetSystem arenaResetSystem;
    private ArenaEntityTracker arenaEntityTracker;
    private ArenaChunkTicketManager arenaChunkTicketManager;
    private StrikeConfig configuration;

    @Override
    public void onEnable() {
        started = System.currentTimeMillis();
        instance = this;
        audiences = BukkitAudiences.create(this);

        try {
            backupConfigFiles();
        } catch (Exception backupFailure) {
            String warning =
                    "Failed to create a backup of the config files. You can ignore this error.";
            Bukkit.getLogger().warning(warning);
            backupFailure.printStackTrace();
        }

        if (!getDescription().getName().equals("StrikePractice")) {
            Bukkit.getLogger().warning("You are not allowed to rename the plugin!");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        logServerVersion();
        registerSerializables();
        try {
            migrateRanksConfig();
            File configFile = new File(getDataFolder(), "config.yml");
            configuration = new StrikeConfig(configFile, getResource("config.yml"), true);
        } catch (IOException | RuntimeException configLoadFailure) {
            getLogger().log(Level.SEVERE, "Failed to load config.yml", configLoadFailure);
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        deleteLegacyConfig();
        initializeServerServices();
        if (!connectDatabase()) {
            getLogger().severe("Configured database is unavailable. Disabling StrikePractice.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        initializeGameplay();
        restoreOnlinePlayers();
        initializeBackgroundTasks();
        registerListeners();
        registerCommands();
        configureMatchRules();

        practiceUtils.updateLobby();
        Scheduler.runLater(() -> practiceUtils.updateLobby(), 100L);
        migrateConfigVersion();

        if (performanceMode) {
            Bukkit.getLogger().info("StrikePractice >> Performance mode enabled!");
        }
        ChangeLogFetcher.scheduleCheck();
        SpigotChecker.startTask();
        startMetrics();

        endedEnable = System.currentTimeMillis();
        getLogger().info("StrikePractice was enabled in " + (endedEnable - started) + " ms.");
    }

    private void logServerVersion() {
        String version = VersionUtil.MAJOR + "." + VersionUtil.MINOR;
        if (VersionUtil.PATCH != 0) {
            version += "." + VersionUtil.PATCH;
        }

        Logger logger = getServer().getLogger();
        String exact = VersionUtil.VERSION_EXACT;
        if (!exact.equals(version)) {
            String mismatch = "Exact version is " + exact + ", while numburical version is ";
            logger.severe(mismatch + version + " (NOT A MATCH)");
            return;
        }

        String details = VersionUtil.NMS + ", " + VersionUtil.IS_13_PLUS;
        logger.info("Loading StrikePractice on version " + exact + " (" + details + ")");
    }

    private void deleteLegacyConfig() {
        String filename = "default_config_with_comments_do_not_edit.yml";
        try {
            Path path = getDataFolder().toPath().resolve(filename);
            if (Files.deleteIfExists(path)) {
                getLogger().info("Deleted old " + filename + " file");
            }
        } catch (IOException failure) {
            getLogger().warning("Failed to delete old config file: " + failure.getMessage());
        }
    }

    private void initializeServerServices() {
        SPDebugger.setDEBUG(getConfiguration().getBoolean("debug"));
        getFileManager().createDataFile();
        performanceMode = getConfiguration().getBoolean("performance-mode");
        if (performanceMode && !getConfiguration().getBoolean("no-async")) {
            ASYNC_EVERYTHING = true;
        }

        QueueManager.unrankedQueue.clear();
        QueueManager.eloQueue.clear();
        PartyQueueManager.rankedQueue.clear();
        PartyQueueManager.unrankedQueue.clear();

        tagManager = new TagManager(this);
        AutomaticEventTask.startTask(this);
        getFileManager().createMiscFile();
        getFileManager().createRanksFile();
        getFileManager().createMessagesFile();
        setupEconomy();
        spectatorHandler = new SpectatorHandler(this);
        nmsProvider = new NMSProvider();
        nmsProvider.setup();
        getFileManager().loadKits();
    }

    private boolean connectDatabase() {
        StrikeConfig config = getConfiguration();
        if (!config.getBoolean("database.mysql")) {
            return true;
        }

        isMySQL = true;
        String host = config.getString("database.host");
        int port = config.getInt("database.port");
        String user = config.getString("database.user");
        String password = config.getString("database.password");
        String name = config.getString("database.name");
        mySQL = new MySQL(host, port, user, password, name);
        mySQL.connect();
        if (!mySQL.connected) {
            return false;
        }
        mySQL.createTables();
        return true;
    }

    private void initializeGameplay() {
        arenasManager = new ArenasManager(this);
        arenasManager.initialize();
        placeholders = new Placeholders();
        PartyQueueManager.updateInventoriesLater(this);
        databaseManager = new DatabaseManager(this);
        new SimpleLagMeter();

        if (getConfiguration().getBoolean("allow-spectating")) {
            spectatorHandler.startTask();
        }
        if (getConfiguration().getBoolean("enable-practice-commands")) {
            new PracticeCommands(this);
        }

        timeFormat = new SimpleDateFormat(getConfiguration().getString("current-time-format"));
        BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS =
                getConfiguration().getInt("combo-hit-delay");
        BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS =
                getConfiguration().getInt("default-hit-delay");
        PlayerRecorder.recordVelocities = getConfiguration().getBoolean("record-velocities");
        recordedMatchesManager = new RecordedMatchesManager();

        getFileManager().loadLanguageItems();
        getFileManager().createFightFile();
        getFileManager().loadSpawnItems();
        clientManager = new ClientManager();
        clientManager.registerClients();

        ScoreboardManager.loadTeamPrefixes();
        if (fileManager.getScoreboardConfig().getBoolean("scoreboard.enabled")) {
            new ScoreboardManager(this);
        }
        if (getConfiguration().getBoolean("elo-ranks.enabled")) {
            rankManager = new RankManager(this);
            rankManager.setup();
        }
        registerCManager();
        new TBPacketListener(this);
    }

    private void restoreOnlinePlayers() {
        registerAllPlayers();
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            PlayerKits playerKits = getPlayerKitsHandler().loadFromFile(onlinePlayer.getUniqueId());
            getPlayerKitsHandler().setPlayerKits(onlinePlayer, playerKits);
            new PlayerSettings(onlinePlayer.getUniqueId());
            practiceUtils.giveSpawnItems(onlinePlayer);
        }
    }

    private void initializeBackgroundTasks() {
        citizens = false;
        PluginManager pluginManager = Bukkit.getPluginManager();
        if (pluginManager.getPlugin("Citizens") != null
                && pluginManager.getPlugin("Citizens").isEnabled()) {
            botManager = new BotManager();
        }

        getLogger().info("Preloading recorded matches in async thread...");
        recordedMatchesManager.preloadMatches();
        new PlayerStatsSaver(this);
        CompletableFuture.runAsync(TopStatsCache::loadTopStats);

        if (getConfiguration().getBoolean("enderpearl-cooldown.enabled")) {
            PearlManager.load(this);
        }
        if (getConfiguration().getBoolean("player-spawn-hider.enabled")) {
            playerHider = new PlayerHider(this);
        }
        PlayerSettingsInventory.settingsInventory = new PlayerSettingsInventory(this);
        new PlaceholderAPIManager(this);
        new QueueRunner(this);

        arenaResetSystem = new ArenaResetSystem(this);
        arenaEntityTracker = new ArenaEntityTracker();
        arenaChunkTicketManager = new ArenaChunkTicketManager(this);
        if (getConfiguration().getBoolean("keep-arenas-loaded")) {
            new KeepArenasLoaded();
        }
    }

    private void configureMatchRules() {
        dateFix = getConfiguration().getInt("date-fix").intValue() * 1000L;
        PartyActionsManager.getPartyActionsManager().loadIcons(this);
        DefaultParty.onEnable();

        DefaultPlayerStats.resettable =
                getConfiguration().getBoolean("global-elo-ignore-starting-elo");
        API.setEloCalculator(
                EloCalculator.withModifier(
                        API.getEloCalculator(),
                        getConfiguration().getDouble("elo-change-modifier")));

        boolean limitRanked = getConfiguration().getBoolean("limit-rankeds");
        boolean limitUnranked = getConfiguration().getBoolean("limit-unrankeds");
        if (limitRanked || limitUnranked) {
            new MatchLimitRunnable(this, limitRanked, limitUnranked);
        }
        if (getConfiguration().getBoolean("storm-wall-outside-arenas")) {
            new ArenaLeaveRunnable(this);
        }
    }

    private void migrateConfigVersion() {
        String previous = getConfiguration().getString("version");
        String current = getDescription().getVersion();
        if (current.equals(previous)) {
            return;
        }

        getConfiguration().set("version", current);
        saveConfig();
        Bukkit.getLogger().info("StrikePractice >> Loading " + current + " for the first time...");

        if (!previous.startsWith("3.") && current.startsWith("3.")) {
            scheduleKitUpgrade();
        }
        initializeSpawnCorners();
    }

    private void scheduleKitUpgrade() {
        Logger logger = Bukkit.getLogger();
        logger.info("----------------------------------");
        logger.info("");
        String notice =
                "StrikePractice kit editor has changed in StrikePractice v3. Upgrading existing kits. "
                        + "This may take a moment and it's not recommended to log in yet. "
                        + "Enabling whitelist for a while";
        logger.info(notice);
        logger.info("");
        logger.info("----------------------------------");

        boolean whitelistEnabled = Bukkit.hasWhitelist();
        if (!whitelistEnabled) {
            Bukkit.setWhitelist(true);
        }
        Scheduler.runAsync(() -> upgradePlayerKits(whitelistEnabled));
    }

    private void upgradePlayerKits(boolean whitelistEnabled) {
        File directory = new File(getDataFolder(), "playerdata");
        directory.mkdirs();
        File[] files = directory.listFiles();
        if (files == null || files.length == 0) {
            Bukkit.getLogger().info("No data files found...");
            return;
        }

        Stream.of(files).parallel().forEach(this::upgradePlayerFile);
        Bukkit.setWhitelist(whitelistEnabled);
    }

    private void upgradePlayerFile(File file) {
        try {
            UUID playerId = UUID.fromString(file.getName().replace(".yml", ""));
            PlayerDataFile data = new PlayerDataFile(this, playerId, false);
            PlayerKits kits = playerKitsHandler.loadPlayerKits(playerId, data);
            kits.getEditedKits().forEach(this::upgradeEditedKit);
            kits.savePlayerKitsToFile();
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to upgrade file " + file.getName());
        }
    }

    private void upgradeEditedKit(BattleKit kit) {
        if (BattleKit.getKit(kit.getName()) != null) {
            return;
        }
        kit.setName(kit.getName() + "-1");
        ItemStack icon = kit.getIcon();
        ItemMeta meta = icon.getItemMeta();
        meta.setDisplayName(KitEditorGUI.getKitDisplayName(kit, 1));
        icon.setItemMeta(meta);
    }

    private void initializeSpawnCorners() {
        Location lobby = practiceUtils.getLobby();
        if (lobby == null) {
            return;
        }
        String first = "player-spawn-hider.spawn-corner1";
        String second = "player-spawn-hider.spawn-corner2";
        boolean missingFirst = getConfiguration().getString(first) == null;
        boolean missingSecond = getConfiguration().getString(second) == null;
        if (missingFirst) {
            saveSpawnCorner(first, lobby, 100.0);
        }
        if (missingSecond) {
            saveSpawnCorner(second, lobby, -100.0);
        }
    }

    private void saveSpawnCorner(String key, Location lobby, double offset) {
        Location corner = lobby.clone().add(offset, offset, offset);
        getConfiguration().set(key, new SerializableLocation(corner).toString());
        saveConfig();
    }

    private void startMetrics() {
        try {
            Metrics metrics = new Metrics(this);
            CustomCharts.getCustomCharts().forEach(metrics::addCustomChart);
        } catch (Exception metricsFailure) {
            Bukkit.getLogger().warning("StrikePractice >> Failed to start bStats metrics");
        }
    }

    private void backupConfigFiles() throws IOException {
        File dataFolder = getDataFolder();
        if (dataFolder == null) {
            return;
        }

        File backups = new File(dataFolder, "backups");
        String timestamp = new SimpleDateFormat("MM-dd-HH.mm").format(new Date());
        File destination = new File(backups, timestamp);
        if (!destination.exists()) {
            destination.mkdirs();
        }

        long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(3L);
        for (File backup : Objects.requireNonNull(backups.listFiles())) {
            if (backup.lastModified() < cutoff) {
                FileUtils.deleteRecursively(backup.toPath());
            }
        }

        for (File file : Objects.requireNonNull(dataFolder.listFiles())) {
            if (!file.isDirectory()) {
                Files.copy(file.toPath(), destination.toPath().resolve(file.getName()));
            }
        }
    }

    @Override
    public void onDisable() {
        long shutdownStart = System.currentTimeMillis();
        disabling = true;
        if (arenasManager == null) {
            // Configuration or database initialization failed before gameplay started.
            closeServices();
            return;
        }
        this.getArenasManager().saveArenas();
        this.getFileManager().saveKits();
        this.getFileManager().saveLanguageItems();
        for (Arena arena : this.getArenasManager().getArenas()) {
            if (arena.isBuild()) {
                arena.quickRollback();
            }
        }
        this.ffaManager.onDisable();
        if (this.recordedMatchesManager != null && this.recordedMatchesManager.isLoading()) {
            this.recordedMatchesManager.stopPreloading();
        }
        for (PvPEvent event : PvPEvent.getCurrentPvPEvents()) {
            event.stop();
        }
        this.unregisterAllPlayers();
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            try {
                if (onlinePlayer.getOpenInventory() != null
                        && onlinePlayer.getOpenInventory().getTopInventory() != null
                        && onlinePlayer
                                .getOpenInventory()
                                .getTopInventory()
                                .getType()
                                .equals(InventoryType.CHEST)) {
                    onlinePlayer.closeInventory();
                }
                if (KitEditorManager.isEditing(onlinePlayer)) {
                    this.clear(onlinePlayer, true, true);
                }
                PlayerSettings.getPlayerSettings(onlinePlayer).save();
                DefaultPlayerStats stats =
                        DefaultPlayerStats.getStats(onlinePlayer.getUniqueId(), false);
                if (stats != null) {
                    stats.save();
                }
                if (this.spectatorHandler != null
                        && this.spectatorHandler.isSpectator(onlinePlayer)) {
                    this.spectatorHandler.removeSpectator(onlinePlayer, true);
                }
                onlinePlayer.removeMetadata("StrikePracticeRollbackRateAlerts", this);
                this.getPlayerKitsHandler().getPlayerKits(onlinePlayer).savePlayerKitsToFile();
                if (onlinePlayer.hasMetadata("StrikePracticeParty")
                        || AbstractFight.isInFight(onlinePlayer)
                        || PvPEvent.isInEvent(onlinePlayer)) {
                    Party party = Party.getParty(onlinePlayer);
                    if (party != null) {
                        party.disbandParty();
                    }
                    this.practiceUtils.lobby(onlinePlayer);
                    this.clear(onlinePlayer, false, true);
                    onlinePlayer.sendMessage(
                            ChatColor.RED
                                    + "You were teleported to the spawn because the plugin was unloaded and you were in a party, duel or event!");
                    this.practiceUtils.giveSpawnItems(onlinePlayer);
                    if (ScoreboardManager.isEnabled()) {
                        onlinePlayer.setScoreboard(
                                Bukkit.getScoreboardManager().getMainScoreboard());
                    }
                }
                Fight currentFight = AbstractFight.getCurrentFight(onlinePlayer);
                if (currentFight != null && !currentFight.hasEnded()) {
                    currentFight.forceEnd(
                            ChatColor.RED
                                    + "The fight was forced to end because the plugin was disabled!");
                }
                AbstractFight.setCurrentFight(onlinePlayer, null);
                onlinePlayer.removeMetadata("StrikePracticeParty", this);
                onlinePlayer.removeMetadata("StrikePracticeCurrentFight", this);
                onlinePlayer.removeMetadata("ToppeBattlesLmsWaiting", this);
                FightRequest.clearAll(onlinePlayer);
                onlinePlayer.removeMetadata("StrikePracticeProtected", this);
                onlinePlayer.removeMetadata("StrikePracticeRankedQueue", this);
                this.tagManager.removeFromTeams(onlinePlayer);
            } catch (Exception cleanupFailure) {
            }
        }
        if (stackArenasWorld != null) {
            Bukkit.unloadWorld(stackArenasWorld, true);
        }
        closeServices();
        Duel.eloFights.clear();
        this.getArenasManager().getArenaFile().save();
        long shutdownEnd = System.currentTimeMillis();
        if (this.botManager != null) {
            this.botManager.shutdown();
        }
        this.getLogger()
                .info("StrikePractice was disabled in " + (shutdownEnd - shutdownStart) + " ms.");
    }

    private void closeServices() {
        if (this.mySQL != null) {
            this.mySQL.close();
        }
        if (this.audiences != null) {
            this.audiences.close();
            this.audiences = null;
        }
    }

    private void setupEconomy() {
        if (this.getConfiguration().getBoolean("economy.enabled")) {
            try {
                this.economyManager = new EconomyManager();
                this.economyManager.setupEconomy();
            } catch (NoClassDefFoundError missingDependency) {
                if (SPDebugger.getDEBUG()) {
                    missingDependency.printStackTrace();
                }
                Bukkit.getLogger()
                        .warning(
                                "StrikePractice >> Failed to hook into an economy plugin. Make sure you have an economy plugin installed (like Vault and an actual economy plugin). Disabling economy features.");
            }
        }
    }

    private void registerCManager() {
        CManagerNewer.register(this);
    }

    private void unregisterAllPlayers() {
        CManagerNewer.getChannelManager().unregisterAll();
    }

    private void registerAllPlayers() {
        CManagerNewer.getChannelManager().injectAll();
    }

    private void registerSerializables() {
        ConfigurationSerialization.registerClass(DefaultBattleKit.class, "BattleKit");
        ConfigurationSerialization.registerClass(SerializableLocation.class, "Location");
        ConfigurationSerialization.registerClass(DefaultArena.class, "Arena");
        ConfigurationSerialization.registerClass(LanguageItem.class, "LanguageItem");
        ConfigurationSerialization.registerClass(RecordedPlayer.class, "RecordedPlayer");
        ConfigurationSerialization.registerClass(RecordedMatch.class, "RecordedMatch");
        ConfigurationSerialization.registerClass(SerializableProjectile.class, "Projectile");
        ConfigurationSerialization.registerClass(SpawnItem.class, "SpawnItem");
        ConfigurationSerialization.registerClass(EventGUIItem.class, "GUIItem");
    }

    private void migrateRanksConfig() {
        File configFile = new File(this.getDataFolder(), "config.yml");
        if (configFile.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
            if (config.isConfigurationSection("elo-ranks.ranks")) {
                this.getFileManager().createRanksFile();
                YamlConfiguration ranksConfig = this.getFileManager().getRanksConfig();
                if (ranksConfig != null) {
                    ranksConfig.set("ranks", config.getConfigurationSection("elo-ranks.ranks"));
                    try {
                        ranksConfig.save(this.getFileManager().getRanksFile());
                        this.getLogger()
                                .info("Migrated elo-ranks.ranks from config.yml to ranks.yml");
                    } catch (IOException saveFailure) {
                        this.getLogger()
                                .log(
                                        Level.SEVERE,
                                        "Failed to save migrated ranks.yml",
                                        saveFailure);
                    }
                    config.set("elo-ranks.ranks", null);
                    try {
                        config.save(configFile);
                    } catch (IOException migrationFailure) {
                        this.getLogger()
                                .log(
                                        Level.WARNING,
                                        "Failed to remove elo-ranks.ranks from config.yml after migration",
                                        migrationFailure);
                    }
                }
            }
        }
    }

    private void registerListeners() {
        PluginManager pluginManager = Bukkit.getPluginManager();
        pluginManager.registerEvents(this.spCommand, this);
        pluginManager.registerEvents(this.menuManager = new MenuManager(this), this);
        pluginManager.registerEvents(new LanguageListener(this), this);
        pluginManager.registerEvents(new DuelRequestSender(this), this);
        pluginManager.registerEvents(this.queueManager = new QueueManager(this), this);
        pluginManager.registerEvents(this.partyQueueManager = new PartyQueueManager(this), this);
        pluginManager.registerEvents(new CustomKitListener(this), this);
        pluginManager.registerEvents(new FightsListener(this), this);
        pluginManager.registerEvents(new PartyListener(this), this);
        pluginManager.registerEvents(new PartyRequestSender(this), this);
        pluginManager.registerEvents(new JAndQListener(this), this);
        pluginManager.registerEvents(new LMSListener(this), this);
        pluginManager.registerEvents(new FightInventoryListener(this), this);
        pluginManager.registerEvents(new MatchListener(this), this);
        pluginManager.registerEvents(new FireballsListener(this), this);
        pluginManager.registerEvents(new StatsDeathListener(this), this);
        pluginManager.registerEvents(new SignStats(this), this);
        pluginManager.registerEvents(new BracketsListener(this), this);
        pluginManager.registerEvents(new SumoListener(this), this);
        pluginManager.registerEvents(new PreviewListener(this), this);
        pluginManager.registerEvents(new JuggernautListener(this), this);
        pluginManager.registerEvents(new PartySettingsListener(this), this);
        pluginManager.registerEvents(new RollbackListener(this), this);
        pluginManager.registerEvents(new ReplayInventoryListener(), this);
        pluginManager.registerEvents(new KitEditorListener(this), this);
        pluginManager.registerEvents(this.botDuelCommand = new BotDuelCommand(this), this);
        pluginManager.registerEvents(new SpawnItemsListener(this), this);
        pluginManager.registerEvents(new KOTHListener(), this);
        pluginManager.registerEvents(new PlayerSettingsInventoryListener(), this);
        pluginManager.registerEvents(new ReportHook(), this);
        pluginManager.registerEvents(new DeathListener(this), this);
        pluginManager.registerEvents(this.ffaManager = new FFAManager(this), this);
        pluginManager.registerEvents(new DifficultySelector(this), this);
        pluginManager.registerEvents(new DelayedTeleportListener(this), this);
        pluginManager.registerEvents(new ClicksPerSecond(this), this);
        pluginManager.registerEvents(new BedWars(), this);
        pluginManager.registerEvents(new SignGUI(), this);
        pluginManager.registerEvents(this.arenaEntityTracker, this);
        pluginManager.registerEvents(this.arenaChunkTicketManager, this);
        pluginManager.registerEvents(this.kitEditorGUI = new KitEditorGUI(this), this);
        pluginManager.registerEvents(new HealthBarListener(), this);
        if (!performanceMode) {
            pluginManager.registerEvents(new LastInteractListener(), this);
        }
        pluginManager.registerEvents(new BotHitDelayFix(), this);
        pluginManager.registerEvents(new ToggleSprintFix(), this);
        pluginManager.registerEvents(this.eventGUI = new EventGUI(this), this);
        pluginManager.registerEvents(new ParkourListener(), this);
        pluginManager.registerEvents(new SimpleKitSelector(), this);
        pluginManager.registerEvents(new JoinMessagesListener(), this);
        pluginManager.registerEvents(new FightWebhook(this), this);
        if (this.rankManager != null) {
            pluginManager.registerEvents(new RankListener(this), this);
        }
        pluginManager.registerEvents(new WinnerCommands(this), this);
        try {
            pluginManager.registerEvents(new WinnerCommands.BotFightListener(), this);
        } catch (NoClassDefFoundError missingDependency) {
        }
        if (!this.getConfiguration().getStringList("fight-start-commands").isEmpty()
                || !this.getConfiguration().getStringList("fight-end-commands").isEmpty()) {
            FightStartEndCommands fightCommands = new FightStartEndCommands();
            pluginManager.registerEvents(fightCommands, this);
            Scheduler.runLater(
                    () -> {
                        try {
                            pluginManager.registerEvents(
                                    new FightStartEndCommands.BotFightListener(), this);
                        } catch (NoClassDefFoundError missingCommandDependency) {
                        }
                    },
                    100L);
        }
        if (this.getConfiguration().getBoolean("record-all-fights")
                || this.getConfiguration().getBoolean("record-elo-fights")) {
            pluginManager.registerEvents(new PlayerRecorderListener(), this);
        }
        if (this.getSpectatorHandler() != null && this.getSpectatorHandler().isEnabled()) {
            pluginManager.registerEvents(new SpectatorListener(this), this);
            SpectatorFightsListener spectatorListener = new SpectatorFightsListener(this);
            pluginManager.registerEvents(spectatorListener, this);
            try {
                pluginManager.registerEvents(
                        new SpectatorBotFightsListener(spectatorListener), this);
            } catch (NoClassDefFoundError missingSpectatorDependency) {
            }
        }
        if (this.getConfiguration().getBoolean("teleport-void-spawn")) {
            new VoidSpawnRunnable(this);
        }
        if (this.getConfiguration().getBoolean("rematch-item.enabled")) {
            pluginManager.registerEvents(this.rematchItem = new RematchItem(this), this);
        }
        if (this.getConfiguration().getBoolean("map-chooser.enabled")) {
            pluginManager.registerEvents(new ArenaSelectorListener(), this);
            ArenaSelector.inventoryTitle =
                    CommonUtil.translateColors(
                            this.getConfiguration().getString("map-chooser.title"));
            ArenaSelector.randomArenaIcon =
                    this.getConfiguration()
                                    .getAs("map-chooser.random-map-button", ItemStack.class);
        } else if (this.getConfiguration().getBoolean("map-selector.enabled")) {
            pluginManager.registerEvents(new ArenaSelectorListener(), this);
            ArenaSelector.inventoryTitle =
                    CommonUtil.translateColors(
                            this.getConfiguration().getString("map-selector.title"));
            ArenaSelector.randomArenaIcon =
                    this.getConfiguration()
                                    .getAs("map-selector.random-map-button", ItemStack.class);
        }
        if (this.getConfiguration().getBoolean("bow-health")) {
            pluginManager.registerEvents(new BowHealth(this), this);
        }
        if (this.getConfiguration().getBoolean("player-spawn-hider.enabled")) {
            Bukkit.getPluginManager().registerEvents(this.playerHider, this);
        }
        if (this.getConfiguration().getBoolean("enderpearl-cooldown.enabled")) {
            this.pearlListener = new PearlListener(this);
            pluginManager.registerEvents(this.pearlListener, this);
        }
        if (this.getConfiguration().getBoolean("disable-grass-spread")) {
            pluginManager.registerEvents(new GrassListener(), this);
        }
        pluginManager.registerEvents(new CraftListener(), this);
        if (this.getConfiguration().getBoolean("no-hunger-in-lobby")) {
            pluginManager.registerEvents(new HungerListener(this), this);
        }
        if (this.getConfiguration().getBoolean("disable-spawn-damage")) {
            pluginManager.registerEvents(new SpawnDamageListener(this), this);
        }
        if (this.getConfiguration().getBoolean("anti-rain")) {
            pluginManager.registerEvents(new AntiRainListener(), this);
        }
        if (this.getConfiguration().getBoolean("enderpearl-fix")) {
            pluginManager.registerEvents(new PearlFix(), this);
        }
        if (this.getConfiguration().getBoolean("anti-lava-generator")) {
            pluginManager.registerEvents(new AntiLavaGenerator(), this);
        }
        if (this.getConfiguration().getBoolean("prevent-item-dropping")) {
            pluginManager.registerEvents(new SpawnDropListener(), this);
        }
        if (this.getConfiguration().getBoolean("prevent-tool-dropping")) {
            pluginManager.registerEvents(new ToolDropListener(), this);
        }
        if (this.getConfiguration().getBoolean("disable-building-without-build-kit")) {
            pluginManager.registerEvents(new BuildListener(), this);
        }
        if (this.getConfiguration().getBoolean("disable-building-outside-arenas")) {
            pluginManager.registerEvents(new OutsideArenasBuildListener(), this);
        }
        if (this.getConfiguration().getBoolean("disable-regen-with-uhc-kits")) {
            pluginManager.registerEvents(new RegenListener(), this);
        }
        if (this.getConfiguration().getBoolean("insta-soup")) {
            pluginManager.registerEvents(new SoupListener(), this);
        }
        if (this.getConfiguration().getBoolean("insta-void")) {
            new InstaVoidRunnable(this, true);
        }
        if (this.getConfiguration().getBoolean("anti-fire")) {
            pluginManager.registerEvents(new AntiFireListener(), this);
        }
        if (this.getConfiguration().getBoolean("remove-arrows")) {
            pluginManager.registerEvents(new RemoveArrows(), this);
        }
        if (this.getConfiguration().getBoolean("golden-heads")) {
            pluginManager.registerEvents(new GoldenHeads(this), this);
        }
        if (!this.getConfiguration()
                .getSection("elo-rewards")
                .getRoutesAsStrings(false)
                .isEmpty()) {
            pluginManager.registerEvents(new EloReward(this), this);
        }
        if (this.getConfiguration().getBoolean("remove-bottles")) {
            pluginManager.registerEvents(new BottleDrop(this), this);
        }
        if (this.getConfiguration().getBoolean("knockback.enabled")) {
            this.knockbackManager = new KnockbackManager(this);
            pluginManager.registerEvents(new KnockbackListener(this), this);
        }
        if (!this.getConfiguration().getBoolean("disable-report-replay")) {
            Bukkit.getLogger()
                    .info(
                            "Enabled (experimental) report replays. Disable with disable-report-replay: true");
            pluginManager.registerEvents(new ReportedFight(), this);
            if (pluginManager.getPlugin("Citizens") != null
                    && pluginManager.getPlugin("Citizens").isEnabled()) {
                try {
                    pluginManager.registerEvents(new ReportedFight.BotDuelListener(), this);
                } catch (Exception registrationFailure) {
                }
            }
        }
        pluginManager.registerEvents(new TeleportListener(), this);
        try {
            if (!this.getConfiguration().getBoolean("disable-easter-eggs")
                    && new SimpleDateFormat("MM.dd").format(new Date()).equalsIgnoreCase("04.01")) {
                pluginManager.registerEvents(new FirstOfApril(), this);
                System.out.println("        .-¨-.     ");
                System.out.println("      .'=^=^='.   ");
                System.out.println("     /=^=^=^=^=\\  ");
                System.out.println("    :^= HAPPY =^; ");
                System.out.println("    |^ EASTER! ^| ");
                System.out.println("    :^=^=^=^=^=^: ");
                System.out.println("     \\=^=^=^=^=/  ");
                System.out.println("      `.=^=^=.'   ");
                System.out.println("        `~~~`     ");
                System.out.println(
                        "Easter eggs enabled (today only). disable-easter-eggs: true to disable");
            }
        } catch (Exception listenerFailure) {
        }
    }

    private void registerCommands() {
        this.registerCommand("language", new LanguageCommand(this));
        this.registerCommand("languageitem", new LanguageItemCommand(this));
        this.registerCommand("brackets", new BracketsCommand(this));
        this.registerCommand("sumo", new SumoCommand(this));
        this.registerCommand("stats", new StatsCommand(this));
        this.registerCommand("strikepractice", this.spCommand);
        this.registerCommand("lms", new LMSCommand(this));
        this.registerCommand("arena", new ArenaCommand(this));
        this.registerCommand("battlekit", new BattleKitCommand(this));
        this.registerCommand("party", new PartyCommand(this));
        this.registerCommand("queue", this.queueManager);
        this.registerCommand("2v2", this.partyQueueManager);
        this.registerCommand("fightinfo", this.fightInventoryManager);
        this.registerCommand("duel", new DuelRequestSender(this));
        this.registerCommand("customkit", new CustomKitCommand(this));
        this.registerCommand("previewkit", new KitPreview(this));
        this.registerCommand("juggernaut", new JuggernautCommand(this));
        this.registerCommand("playback", new ReplayCommand(this));
        this.registerCommand("kiteditor", new KitEditorCommand(this));
        this.registerCommand("botduel", this.botDuelCommand);
        this.registerCommand("spectate", new SpectatorCommand(this));
        this.registerCommand("spawnitem", new SpawnItemCommand());
        this.registerCommand("koth", new KOTHCommand(this));
        this.registerCommand("playersettings", new PlayerSettingsCommand());
        this.registerCommand("hostevent", new EventCommand(this));
        this.registerCommand("togglescoreboard", new ScoreboardCommand());
        this.registerCommand("matchlimit", new MatchLimitCommand());
        this.registerCommand("surrender", new SurrenderCommand(this));
        this.registerCommand("premiummatches", new PremiumMatchesCommand());
        this.registerCommand("events", this.eventGUI);
        this.registerCommand("strikeffa", new FFACommand());
        this.registerCommand("ffaarena", this.getFFAManager());
        if (this.rankManager != null) {
            this.registerCommand("ranks", new RanksCommand());
        }
    }

    private void registerCommand(String commandName, CommandExecutor executor) {
        PluginCommand command = this.getCommand(commandName);
        command.setExecutor(executor);
        if (executor instanceof TabCompleter) {
            command.setTabCompleter((TabCompleter) executor);
            return;
        }

        CommandCompleter completer = executor.getClass().getAnnotation(CommandCompleter.class);
        if (completer != null) {
            command.setTabCompleter(
                    (sender, cmd, alias, args) -> completeArguments(completer, args));
        }
    }

    private List<String> completeArguments(CommandCompleter completer, String[] args) {
        if (args.length != 1 && args.length != 2) {
            return null;
        }

        String[] choices =
                args.length == 1 ? completer.firstArgument() : completer.secondArgument();
        if (choices.length == 0) {
            return null;
        }

        String prefix = args[args.length - 1].toLowerCase();
        List<String> suggestions = new ArrayList<>(Arrays.asList(choices));
        suggestions.removeIf(choice -> !choice.toLowerCase().startsWith(prefix));
        if (suggestions.isEmpty()) {
            return null;
        }
        suggestions.sort(new ContainsComparator(args[0]));
        return suggestions;
    }

    public MetadataValue getMetadata(Metadatable target, String key) {
        List<MetadataValue> metadata = target.getMetadata(key);
        if (metadata == null) {
            return null;
        }
        for (MetadataValue value : metadata) {
            if (value != null && value.getOwningPlugin() == this) {
                return value;
            }
        }
        return null;
    }

    public BukkitAudiences getAudiences() {
        return this.audiences;
    }

    public Audience getAudience(CommandSender sender) {
        return this.audiences.sender(sender);
    }

    public void sendMessage(CommandSender sender, String messageKey) {
        this.sendMessage(sender, messageKey, true, null);
    }

    public void sendMessage(CommandSender sender, String messageKey, boolean includePrefix) {
        this.sendMessage(sender, messageKey, includePrefix, null);
    }

    public void sendMessage(
            CommandSender sender, String messageKey, Map<String, Object> replacements) {
        this.sendMessage(sender, messageKey, true, replacements);
    }

    public void sendMessage(
            CommandSender sender,
            String messageKey,
            boolean includePrefix,
            Map<String, Object> replacements) {
        String message = this.getRawMessage(sender, messageKey, true);
        if (replacements != null) {
            message = this.replaceTokens(message, replacements);
        }
        if (sender instanceof Player) {
            message = this.replacePlayerPlaceholders((Player) sender, message);
        }
        message = CommonUtil.stringDisplayFunc(message);
        if (message != null && !"false".equals(message)) {
            this.getAudience(sender)
                    .sendMessage(
                            AdventureUtil.parse(
                                    includePrefix ? this.getPrefix() + message : message));
        }
    }

    public void sendTitle(CommandSender sender, String titleKey, String subtitleKey) {
        this.sendTitle(sender, titleKey, subtitleKey, null);
    }

    public void sendTitle(
            CommandSender sender,
            String titleKey,
            String subtitleKey,
            int fadeIn,
            int stay,
            int fadeOut) {
        this.sendTitle(sender, titleKey, subtitleKey, fadeIn, stay, fadeOut, null);
    }

    public void sendTitle(
            CommandSender sender,
            String titleKey,
            String subtitleKey,
            Map<String, Object> replacements) {
        int[] timings = this.getTitleTimings(titleKey, subtitleKey);
        this.sendTitle(
                sender, titleKey, subtitleKey, timings[0], timings[1], timings[2], replacements);
    }

    public void sendTitle(
            CommandSender sender,
            String titleKey,
            String subtitleKey,
            int fadeIn,
            int stay,
            int fadeOut,
            Map<String, Object> replacements) {
        String title = this.getRawMessage(sender, titleKey, true);
        String subtitle = this.getRawMessage(sender, subtitleKey, true);
        if (replacements != null) {
            title = this.replaceTokens(title, replacements);
            subtitle = this.replaceTokens(subtitle, replacements);
        }
        if (sender instanceof Player) {
            Player player = (Player) sender;
            title = this.replacePlayerPlaceholders(player, title);
            subtitle = this.replacePlayerPlaceholders(player, subtitle);
        }
        title = CommonUtil.stringDisplayFunc(title);
        subtitle = CommonUtil.stringDisplayFunc(subtitle);
        boolean hasTitle = true;
        boolean hasSubtitle = true;
        if (title == null || "false".equals(title)) {
            hasTitle = false;
            title = "";
        }
        if (subtitle == null || "false".equals(subtitle)) {
            hasSubtitle = false;
            subtitle = "";
        }
        if (hasTitle || hasSubtitle) {
            AdventureUtil.sendTitle(
                    this.getAudience(sender),
                    AdventureUtil.parse(title),
                    AdventureUtil.parse(subtitle),
                    fadeIn,
                    stay,
                    fadeOut);
        }
    }

    private int[] getTitleTimings(String titleKey, String subtitleKey) {
        int fadeIn = 10;
        int stay = 70;
        int fadeOut = 20;
        YamlConfiguration config = this.getFileManager().getMiscConfig();
        if (config != null) {
            fadeIn = config.getInt("titles.default.fade-in", fadeIn);
            stay = config.getInt("titles.default.stay", stay);
            fadeOut = config.getInt("titles.default.fade-out", fadeOut);
            String titleSection = this.findTitleConfiguration(config, titleKey, subtitleKey);
            if (titleSection != null) {
                fadeIn = config.getInt("titles." + titleSection + ".fade-in", fadeIn);
                stay = config.getInt("titles." + titleSection + ".stay", stay);
                fadeOut = config.getInt("titles." + titleSection + ".fade-out", fadeOut);
            }
        }
        return new int[] {Math.max(0, fadeIn), Math.max(0, stay), Math.max(0, fadeOut)};
    }

    private String findTitleConfiguration(
            YamlConfiguration config, String titleKey, String subtitleKey) {
        if (config.isConfigurationSection("titles." + titleKey)) {
            return titleKey;
        }
        return config.isConfigurationSection("titles." + subtitleKey) ? subtitleKey : null;
    }

    public String[] translateMessageLines(
            CommandSender sender,
            String messageKey,
            boolean includePrefix,
            Map<String, Object> replacements) {
        String message = this.getRawMessage(sender, messageKey, false);
        String prefix = includePrefix ? this.getPrefix() : "";
        String translated = replaceTokens(message, replacements);
        if (sender instanceof Player) {
            translated = replacePlayerPlaceholders((Player) sender, translated);
        }
        String[] lines = translated.split("\\\\n");
        if (includePrefix) {
            for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
                lines[lineIndex] = prefix + lines[lineIndex];
            }
        }
        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            lines[lineIndex] = AdventureUtil.toLegacy(AdventureUtil.parse(lines[lineIndex]));
        }
        return lines;
    }

    public String getRawMessage(CommandSender sender, String messageKey, boolean miniMessage) {
        return this.getRawMessage(sender, messageKey, miniMessage, null);
    }

    public String getRawMessage(
            CommandSender sender,
            String messageKey,
            boolean miniMessage,
            Map<String, Object> replacements) {
        String defaultLanguage =
                this.getConfiguration().getString("default-language", "english").toLowerCase();
        String language = defaultLanguage;
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (Bukkit.getPlayer(player.getUniqueId()) != null) {
                String playerLanguage = PlayerSettings.getPlayerSettings(player).getLanguage();
                if (playerLanguage != null && !playerLanguage.trim().isEmpty()) {
                    language = playerLanguage.toLowerCase();
                }
            }
        }
        String messagePath = language + "." + messageKey.toLowerCase();
        Object configuredMessage = this.getFileManager().getMessagesConfig().get(messagePath);
        String message =
                miniMessage
                        ? StringUtil.toMiniMessageLines(configuredMessage)
                        : StringUtil.toMultilineString(configuredMessage);
        if (message == null) {
            message =
                    this.getFileManager()
                            .getMessagesConfig()
                            .getString(defaultLanguage + "." + messageKey.toLowerCase());
            if (message == null && !defaultLanguage.equals("english")) {
                configuredMessage =
                        this.getFileManager()
                                .getMessagesConfig()
                                .get("english." + messageKey.toLowerCase());
                message =
                        miniMessage
                                ? StringUtil.toMiniMessageLines(configuredMessage)
                                : StringUtil.toMultilineString(configuredMessage);
            }
            if (message == null) {
                message = "<missing message \"" + messageKey + "\">";
                this.getLogger().warning("Missing message in messages.yml \"" + messageKey + "\"");
            } else {
                this.getLogger()
                        .warning(
                                "Missing message in messages.yml \""
                                        + messageKey
                                        + "\" for language "
                                        + language
                                        + ", using english language");
            }
        }
        if (replacements != null) {
            message = this.replaceTokens(message, replacements);
        }
        return message;
    }

    public String replaceTokens(String message, Map<String, Object> replacements) {
        if (replacements == null) {
            return message;
        }
        String result = message;
        for (Entry<String, Object> replacement : replacements.entrySet()) {
            result =
                    result.replace(
                            (CharSequence) replacement.getKey(), replacement.getValue().toString());
        }
        return result;
    }

    private String replacePlayerPlaceholders(Player player, String message) {
        return this.placeholders.replacePlaceholders(player, message, "", true);
    }

    public String getPrefix() {
        return CommonUtil.translateColors(this.getConfiguration().getString("prefix"));
    }

    public void clear(Player player, boolean returnToLobby, boolean deselectKit) {
        this.resetPlayer(player, returnToLobby, deselectKit, false);
    }

    public void resetPlayer(
            Player player, boolean returnToLobby, boolean deselectKit, boolean teleportToLobby) {
        if (player.isDead() && !(disabling && Bukkit.isPrimaryThread())) {
            Runnable retry =
                    () -> respawnAndReset(player, returnToLobby, deselectKit, teleportToLobby);
            Scheduler.runLater(retry, 3L);
            return;
        }

        if (!player.getActivePotionEffects().isEmpty()) {
            Scheduler.ensureMainThread(() -> removePotionEffects(player));
        }
        if (player.getWalkSpeed() != 0.2F) {
            Scheduler.runSync(() -> player.setWalkSpeed(0.2F));
        }
        PlayerInventory.clearInventoryOnly(player);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(5.0F);
        player.setFireTicks(0);
        player.updateInventory();

        if (deselectKit) {
            BattleKit.deselectKit(player);
            this.removeEnderPearls(player.getWorld(), player);
        }
        if (returnToLobby) {
            this.practiceUtils.lobby(player, teleportToLobby);
        }
        this.getNMSProvider().getAccess().clearArrows(player);
    }

    private void respawnAndReset(
            Player player, boolean returnToLobby, boolean deselectKit, boolean teleportToLobby) {
        if (!player.isDead()) {
            return;
        }
        player.spigot().respawn();
        if (!player.isDead()) {
            resetPlayer(player, returnToLobby, deselectKit, teleportToLobby);
        }
    }

    private void removePotionEffects(Player player) {
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
    }

    public void removeEnderPearls(World world, Player player) {
        Scheduler.ensureMainThread(
                () -> {
                    for (EnderPearl pearl :
                            player.getWorld().getEntitiesByClass(EnderPearl.class)) {
                        if (pearl.getShooter() == player) {
                            pearl.remove();
                        }
                    }
                });
    }

    public PlayerKitsManager getPlayerKitsHandler() {
        return this.playerKitsHandler;
    }

    public static StrikePractice getInstance() {
        return instance;
    }

    public FileManager getFileManager() {
        return this.fileManager;
    }

    public TagManager getTagManager() {
        return this.tagManager;
    }

    public RecordedMatchesManager getRecordedMatchesManager() {
        return this.recordedMatchesManager;
    }

    public SpectatorHandler getSpectatorHandler() {
        return this.spectatorHandler;
    }

    public SimpleDateFormat getTimeFormat() {
        return this.timeFormat;
    }

    public PlayerHider getPlayerHider() {
        return this.playerHider;
    }

    public FFAManager getFFAManager() {
        return this.ffaManager;
    }

    @Nullable
    public PearlListener getPearlListener() {
        return this.pearlListener;
    }

    public void setSpectatorHandler(SpectatorHandler spectatorHandler) {
        this.spectatorHandler = spectatorHandler;
    }

    public EconomyManager getEconomyManager() {
        return this.economyManager;
    }

    public Placeholders getPlaceholders() {
        return this.placeholders;
    }

    public WorldManager getWorldManager() {
        return this.worldManager;
    }

    public RankManager getRankManager() {
        return this.rankManager;
    }

    public KnockbackManager getKnockbackManager() {
        return this.knockbackManager;
    }

    public RematchItem getRematchItem() {
        return this.rematchItem;
    }

    public FightInventoryManager getFightInventoryManager() {
        return this.fightInventoryManager;
    }

    public ArenasManager getArenasManager() {
        return this.arenasManager;
    }

    public NMSProvider getNMSProvider() {
        return this.nmsProvider;
    }

    public ClientManager getClientManager() {
        return this.clientManager;
    }

    public DatabaseManager getDatabaseManager() {
        return this.databaseManager;
    }

    public MenuManager getMenuManager() {
        return this.menuManager;
    }

    public BotManager getBotManager() {
        return this.botManager;
    }

    public ArenaResetSystem getArenaResetSystem() {
        return this.arenaResetSystem;
    }

    public ArenaEntityTracker getArenaEntityTracker() {
        return this.arenaEntityTracker;
    }

    public ArenaChunkTicketManager getArenaChunkTicketManager() {
        return this.arenaChunkTicketManager;
    }

    public static ga.strikepractice.api.StrikePracticeAPI getAPI() {
        return API;
    }

    public StrikeConfig getConfiguration() {
        return this.configuration;
    }

    public void reloadConfig() {
        this.configuration.reload();
        super.reloadConfig();
    }

    public void saveConfig() {
        this.configuration.save();
    }

    @Deprecated
    public FileConfiguration getConfig() {
        SPDebugger.debug(
                () ->
                        "StrikePractice#getConfig() is deprecated, use StrikePractice#getConfiguration() instead. Called by: \n"
                                + Arrays.toString(Thread.currentThread().getStackTrace()));
        return super.getConfig();
    }
}
