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

    public void onEnable() {
        started = System.currentTimeMillis();
        instance = this;
        this.audiences = BukkitAudiences.create(this);
        try {
            this.backupConfigFiles();
        } catch (Exception var1341) {
            Bukkit.getLogger()
                    .warning(
                            "Failed to create a backup of the config files. You can ignore this error.");
            var1341.printStackTrace();
        }
        if (!this.getDescription().getName().equals("StrikePractice")) {
            Bukkit.getLogger().warning("You are not allowed to rename the plugin!");
            Bukkit.getPluginManager().disablePlugin(this);
        } else {
            String var1 =
                    VersionUtil.MAJOR
                            + "."
                            + VersionUtil.MINOR
                            + (VersionUtil.PATCH == 0 ? "" : "." + VersionUtil.PATCH);
            if (VersionUtil.VERSION_EXACT.equals(var1)) {
                this.getServer()
                        .getLogger()
                        .info(
                                "Loading StrikePractice on version "
                                        + VersionUtil.VERSION_EXACT
                                        + " ("
                                        + VersionUtil.NMS
                                        + ", "
                                        + VersionUtil.IS_13_PLUS
                                        + ")");
            } else {
                this.getServer()
                        .getLogger()
                        .severe(
                                "Exact version is "
                                        + VersionUtil.VERSION_EXACT
                                        + ", while numburical version is "
                                        + var1
                                        + " (NOT A MATCH)");
            }
            this.registerSerializables();
            this.migrateRanksConfig();
            try {
                this.configuration =
                        new StrikeConfig(
                                new File(this.getDataFolder(), "config.yml"),
                                this.getResource("config.yml"),
                                true);
            } catch (IOException var1340) {
                this.getLogger().log(Level.SEVERE, "Failed to load config.yml", var1340);
                Bukkit.getPluginManager().disablePlugin(this);
                return;
            }
            try {
                Path var1346 =
                        this.getDataFolder()
                                .toPath()
                                .resolve("default_config_with_comments_do_not_edit.yml");
                if (Files.deleteIfExists(var1346)) {
                    this.getLogger()
                            .info("Deleted old default_config_with_comments_do_not_edit.yml file");
                }
            } catch (IOException var1339) {
                this.getLogger()
                        .warning("Failed to delete old config file: " + var1339.getMessage());
            }
            SPDebugger.setDEBUG(this.getConfiguration().getBoolean("debug"));
            this.getFileManager().createDataFile();
            performanceMode = this.getConfiguration().getBoolean("performance-mode");
            if (performanceMode && !this.getConfiguration().getBoolean("no-async")) {
                ASYNC_EVERYTHING = true;
            }
            QueueManager.unrankedQueue.clear();
            QueueManager.eloQueue.clear();
            PartyQueueManager.rankedQueue.clear();
            PartyQueueManager.unrankedQueue.clear();
            this.tagManager = new TagManager(this);
            AutomaticEventTask.startTask(this);
            this.getFileManager().createMiscFile();
            this.getFileManager().createRanksFile();
            this.getFileManager().createMessagesFile();
            this.setupEconomy();
            this.spectatorHandler = new SpectatorHandler(this);
            this.nmsProvider = new NMSProvider();
            this.nmsProvider.setup();
            this.getFileManager().loadKits();
            if (this.getConfiguration().getBoolean("database.mysql")) {
                this.isMySQL = true;
                String var2 = this.getConfiguration().getString("database.host");
                int var1350 = this.getConfiguration().getInt("database.port");
                StrikeConfig var1365 = this.getConfiguration();
                String var4 = var1365.getString("database.user");
                String var5 = this.getConfiguration().getString("database.password");
                String var6 = this.getConfiguration().getString("database.name");
                this.mySQL = new MySQL(var2, var1350, var4, var5, var6);
                this.mySQL.connect();
                this.mySQL.createTables();
            }
            this.arenasManager = new ArenasManager(this);
            this.arenasManager.initialize();
            this.placeholders = new Placeholders();
            PartyQueueManager.updateInventoriesLater(this);
            this.databaseManager = new DatabaseManager(this);
            new SimpleLagMeter();
            if (this.getConfiguration().getBoolean("allow-spectating")) {
                this.spectatorHandler.startTask();
            }
            if (this.getConfiguration().getBoolean("enable-practice-commands")) {
                new PracticeCommands(this);
            }
            this.timeFormat =
                    new SimpleDateFormat(this.getConfiguration().getString("current-time-format"));
            BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS =
                    this.getConfiguration().getInt("combo-hit-delay");
            BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS =
                    this.getConfiguration().getInt("default-hit-delay");
            PlayerRecorder.recordVelocities =
                    this.getConfiguration().getBoolean("record-velocities");
            this.recordedMatchesManager = new RecordedMatchesManager();
            this.getFileManager().loadLanguageItems();
            this.getFileManager().createFightFile();
            this.getFileManager().loadSpawnItems();
            this.clientManager = new ClientManager();
            this.clientManager.registerClients();
            ScoreboardManager.loadTeamPrefixes();
            if (this.fileManager.getScoreboardConfig().getBoolean("scoreboard.enabled")) {
                new ScoreboardManager(this);
            }
            if (this.getConfiguration().getBoolean("elo-ranks.enabled")) {
                this.rankManager = new RankManager(this);
                this.rankManager.setup();
            }
            this.registerCManager();
            new TBPacketListener(this);
            this.registerAllPlayers();
            for (Player var1351 : Bukkit.getOnlinePlayers()) {
                PlayerKits var1354 =
                        this.getPlayerKitsHandler().loadFromFile(var1351.getUniqueId());
                this.getPlayerKitsHandler().setPlayerKits(var1351, var1354);
                new PlayerSettings(var1351.getUniqueId());
                this.practiceUtils.giveSpawnItems(var1351);
            }
            this.citizens = false;
            PluginManager var1366 = Bukkit.getPluginManager();
            int var1371 = 21 + -10;
            if (var1366.getPlugin("Citizens") != null
                    && Bukkit.getPluginManager().getPlugin("Citizens").isEnabled()) {
                this.botManager = new BotManager();
            }
            this.getLogger().info("Preloading recorded matches in async thread...");
            this.recordedMatchesManager.preloadMatches();
            new PlayerStatsSaver(this);
            CompletableFuture.runAsync(TopStatsCache::loadTopStats);
            if (this.getConfiguration().getBoolean("enderpearl-cooldown.enabled")) {
                PearlManager.load(this);
            }
            if (this.getConfiguration().getBoolean("player-spawn-hider.enabled")) {
                this.playerHider = new PlayerHider(this);
            }
            PlayerSettingsInventory.settingsInventory = new PlayerSettingsInventory(this);
            new PlaceholderAPIManager(this);
            new QueueRunner(this);
            this.arenaResetSystem = new ArenaResetSystem(this);
            this.arenaEntityTracker = new ArenaEntityTracker();
            this.arenaChunkTicketManager = new ArenaChunkTicketManager(this);
            if (this.getConfiguration().getBoolean("keep-arenas-loaded")) {
                new KeepArenasLoaded();
            }
            this.registerListeners();
            this.registerCommands();
            dateFix = this.getConfiguration().getInt("date-fix").intValue() * 1000L;
            PartyActionsManager.getPartyActionsManager().loadIcons(this);
            DefaultParty.onEnable();
            DefaultPlayerStats.resettable =
                    this.getConfiguration().getBoolean("global-elo-ignore-starting-elo");
            API.setEloCalculator(
                    EloCalculator.withModifier(
                            API.getEloCalculator(),
                            this.getConfiguration().getDouble("elo-change-modifier")));
            boolean var1349 = this.getConfiguration().getBoolean("limit-rankeds");
            boolean var1352 = this.getConfiguration().getBoolean("limit-unrankeds");
            if (var1349 || var1352) {
                new MatchLimitRunnable(this, var1349, var1352);
            }
            if (this.getConfiguration().getBoolean("storm-wall-outside-arenas")) {
                new ArenaLeaveRunnable(this);
            }
            this.practiceUtils.updateLobby();
            Runnable var1367 = () -> this.practiceUtils.updateLobby();
            Scheduler.runLater(var1367, 100L);
            String var4 = this.getConfiguration().getString("version");
            if (!this.getDescription().getVersion().equals(var4)) {
                this.getConfiguration().set("version", this.getDescription().getVersion());
                this.saveConfig();
                Bukkit.getLogger()
                        .info(
                                "StrikePractice >> Loading "
                                        + this.getDescription().getVersion()
                                        + " for the first time...");
                if (!var4.startsWith("3.") && this.getDescription().getVersion().startsWith("3.")) {
                    Bukkit.getLogger().info("----------------------------------");
                    Bukkit.getLogger().info("");
                    Bukkit.getLogger()
                            .info(
                                    "StrikePractice kit editor has changed in StrikePractice v3. Upgrading existing kits. This may take a moment and it's not recommended to log in yet. Enabling whitelist for a while");
                    Bukkit.getLogger().info("");
                    Bukkit.getLogger().info("----------------------------------");
                    boolean var1357 = Bukkit.hasWhitelist();
                    if (!var1357) {
                        Bukkit.setWhitelist(true);
                    }
                    Scheduler.runAsync(
                            () -> {
                                File var2x = new File(this.getDataFolder(), "playerdata");
                                var2x.mkdirs();
                                File[] var3x = var2x.listFiles();
                                if (var3x != null && var3x.length != 0) {
                                    Stream.of(var3x)
                                            .parallel()
                                            .forEach(
                                                    var1xx -> {
                                                        try {
                                                            UUID var2xx =
                                                                    UUID.fromString(
                                                                            var1xx.getName()
                                                                                    .replace(
                                                                                            ".yml",
                                                                                            ""));
                                                            PlayerKits var3xx =
                                                                    this.playerKitsHandler
                                                                            .loadPlayerKits(
                                                                                    var2xx,
                                                                                    new PlayerDataFile(
                                                                                            this,
                                                                                            var2xx,
                                                                                            false));
                                                            var3xx.getEditedKits()
                                                                    .forEach(
                                                                            var0 -> {
                                                                                if (BattleKit
                                                                                                .getKit(
                                                                                                        var0
                                                                                                                .getName())
                                                                                        == null) {
                                                                                    var0.setName(
                                                                                            var0
                                                                                                            .getName()
                                                                                                    + "-1");
                                                                                    ItemStack
                                                                                            var1xxx =
                                                                                                    var0
                                                                                                            .getIcon();
                                                                                    ItemMeta
                                                                                            var2xxx =
                                                                                                    var1xxx
                                                                                                            .getItemMeta();
                                                                                    var2xxx
                                                                                            .setDisplayName(
                                                                                                    KitEditorGUI
                                                                                                            .getKitDisplayName(
                                                                                                                    var0,
                                                                                                                    1));
                                                                                    var1xxx
                                                                                            .setItemMeta(
                                                                                                    var2xxx);
                                                                                }
                                                                            });
                                                            var3xx.savePlayerKitsToFile();
                                                        } catch (Exception var4x) {
                                                            Bukkit.getLogger()
                                                                    .warning(
                                                                            "Failed to upgrade file "
                                                                                    + var1xx
                                                                                            .getName());
                                                        }
                                                    });
                                    Bukkit.setWhitelist(var1357);
                                } else {
                                    Bukkit.getLogger().info("No data files found...");
                                }
                            });
                }
                if (this.practiceUtils.getLobby() != null) {
                    String var5 =
                            this.getConfiguration().getString("player-spawn-hider.spawn-corner1");
                    String var6 =
                            this.getConfiguration().getString("player-spawn-hider.spawn-corner2");
                    if (var5 == null) {
                        this.getConfiguration()
                                .set(
                                        "player-spawn-hider.spawn-corner1",
                                        new SerializableLocation(
                                                        this.practiceUtils
                                                                .getLobby()
                                                                .clone()
                                                                .add(100.0, 100.0, 100.0))
                                                .toString());
                        this.saveConfig();
                    }
                    if (var6 == null) {
                        this.getConfiguration()
                                .set(
                                        "player-spawn-hider.spawn-corner2",
                                        new SerializableLocation(
                                                        this.practiceUtils
                                                                .getLobby()
                                                                .clone()
                                                                .add(-100.0, -100.0, -100.0))
                                                .toString());
                        this.saveConfig();
                    }
                }
            }
            if (performanceMode) {
                Bukkit.getLogger().info("StrikePractice >> Performance mode enabled!");
            }
            ChangeLogFetcher.scheduleCheck();
            SpigotChecker.startTask();
            try {
                Metrics var1359 = new Metrics(this);
                CustomCharts.getCustomCharts().forEach(var1359::addCustomChart);
            } catch (Exception var1338) {
                Bukkit.getLogger().warning("StrikePractice >> Failed to start bStats metrics");
            }
            endedEnable = System.currentTimeMillis();
            this.getLogger()
                    .info("StrikePractice was enabled in " + (endedEnable - started) + " ms.");
        }
    }

    private void backupConfigFiles() throws IOException {
        if (this.getDataFolder() != null) {
            SimpleDateFormat var1 = new SimpleDateFormat("MM-dd-HH.mm");
            String var2 = var1.format(new Date(System.currentTimeMillis()));
            File var3 =
                    new File(
                            String.format(
                                    "%s%sbackups%s%s",
                                    this.getDataFolder().getPath(),
                                    File.separator,
                                    File.separator,
                                    var2));
            if (!var3.exists()) {
                var3.mkdirs();
            }
            long var4 = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(3L);
            for (File var9 :
                    Objects.requireNonNull(
                            new File(
                                            String.format(
                                                    "%s%sbackups",
                                                    this.getDataFolder().getPath(), File.separator))
                                    .listFiles())) {
                if (var9.lastModified() < var4) {
                    FileUtils.deleteRecursively(var9.toPath());
                }
            }
            for (File var14 : Objects.requireNonNull(this.getDataFolder().listFiles())) {
                if (!var14.isDirectory()) {
                    File var10 = new File(var3.getPath() + File.separator + var14.getName());
                    Files.copy(var14.toPath(), var10.toPath());
                }
            }
        }
    }

    public void onDisable() {
        long var1 = System.currentTimeMillis();
        disabling = true;
        this.getArenasManager().saveArenas();
        this.getFileManager().saveKits();
        this.getFileManager().saveLanguageItems();
        for (Arena var4 : this.getArenasManager().getArenas()) {
            if (var4.isBuild()) {
                var4.quickRollback();
            }
        }
        this.ffaManager.onDisable();
        if (this.recordedMatchesManager != null && this.recordedMatchesManager.isLoading()) {
            this.recordedMatchesManager.stopPreloading();
        }
        for (PvPEvent var11 : PvPEvent.getCurrentPvPEvents()) {
            var11.stop();
        }
        this.unregisterAllPlayers();
        for (Player var12 : Bukkit.getOnlinePlayers()) {
            try {
                if (var12.getOpenInventory() != null
                        && var12.getOpenInventory().getTopInventory() != null
                        && var12.getOpenInventory()
                                .getTopInventory()
                                .getType()
                                .equals(InventoryType.CHEST)) {
                    var12.closeInventory();
                }
                if (KitEditorManager.isEditing(var12)) {
                    this.clear(var12, true, true);
                }
                PlayerSettings.getPlayerSettings(var12).save();
                DefaultPlayerStats var5 = DefaultPlayerStats.getStats(var12.getUniqueId(), false);
                if (var5 != null) {
                    var5.save();
                }
                if (this.spectatorHandler != null && this.spectatorHandler.isSpectator(var12)) {
                    this.spectatorHandler.removeSpectator(var12, true);
                }
                var12.removeMetadata("StrikePracticeRollbackRateAlerts", this);
                this.getPlayerKitsHandler().getPlayerKits(var12).savePlayerKitsToFile();
                if (var12.hasMetadata("StrikePracticeParty")
                        || AbstractFight.isInFight(var12)
                        || PvPEvent.isInEvent(var12)) {
                    Party var6 = Party.getParty(var12);
                    if (var6 != null) {
                        var6.disbandParty();
                    }
                    this.practiceUtils.lobby(var12);
                    this.clear(var12, false, true);
                    var12.sendMessage(
                            ChatColor.RED
                                    + "You were teleported to the spawn because the plugin was unloaded and you were in a party, duel or event!");
                    this.practiceUtils.giveSpawnItems(var12);
                    if (ScoreboardManager.isEnabled()) {
                        var12.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
                    }
                }
                Fight var13 = AbstractFight.getCurrentFight(var12);
                if (var13 != null && !var13.hasEnded()) {
                    var13.forceEnd(
                            ChatColor.RED
                                    + "The fight was forced to end because the plugin was disabled!");
                }
                AbstractFight.setCurrentFight(var12, null);
                var12.removeMetadata("StrikePracticeParty", this);
                var12.removeMetadata("StrikePracticeCurrentFight", this);
                var12.removeMetadata("ToppeBattlesLmsWaiting", this);
                FightRequest.clearAll(var12);
                var12.removeMetadata("StrikePracticeProtected", this);
                var12.removeMetadata("StrikePracticeRankedQueue", this);
                this.tagManager.removeFromTeams(var12);
            } catch (Exception var7) {
            }
        }
        if (stackArenasWorld != null) {
            Bukkit.unloadWorld(stackArenasWorld, true);
        }
        if (this.mySQL != null) {
            this.mySQL.close();
        }
        if (this.audiences != null) {
            this.audiences.close();
            this.audiences = null;
        }
        Duel.eloFights.clear();
        this.getArenasManager().getArenaFile().save();
        long var10 = System.currentTimeMillis();
        if (this.botManager != null) {
            this.botManager.shutdown();
        }
        this.getLogger().info("StrikePractice was disabled in " + (var10 - var1) + " ms.");
    }

    private void setupEconomy() {
        if (this.getConfiguration().getBoolean("economy.enabled")) {
            try {
                this.economyManager = new EconomyManager();
                this.economyManager.setupEconomy();
            } catch (NoClassDefFoundError var2) {
                if (SPDebugger.getDEBUG()) {
                    var2.printStackTrace();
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
        File var1 = new File(this.getDataFolder(), "config.yml");
        if (var1.exists()) {
            YamlConfiguration var2 = YamlConfiguration.loadConfiguration(var1);
            if (var2.isConfigurationSection("elo-ranks.ranks")) {
                this.getFileManager().createRanksFile();
                YamlConfiguration var3 = this.getFileManager().getRanksConfig();
                if (var3 != null) {
                    var3.set("ranks", var2.getConfigurationSection("elo-ranks.ranks"));
                    try {
                        var3.save(this.getFileManager().getRanksFile());
                        this.getLogger()
                                .info("Migrated elo-ranks.ranks from config.yml to ranks.yml");
                    } catch (IOException var6) {
                        this.getLogger()
                                .log(Level.SEVERE, "Failed to save migrated ranks.yml", var6);
                    }
                    var2.set("elo-ranks.ranks", null);
                    try {
                        var2.save(var1);
                    } catch (IOException var5) {
                        this.getLogger()
                                .log(
                                        Level.WARNING,
                                        "Failed to remove elo-ranks.ranks from config.yml after migration",
                                        var5);
                    }
                }
            }
        }
    }

    private void registerListeners() {
        PluginManager var1 = Bukkit.getPluginManager();
        var1.registerEvents(this.spCommand, this);
        var1.registerEvents(this.menuManager = new MenuManager(this), this);
        var1.registerEvents(new LanguageListener(this), this);
        var1.registerEvents(new DuelRequestSender(this), this);
        var1.registerEvents(this.queueManager = new QueueManager(this), this);
        var1.registerEvents(this.partyQueueManager = new PartyQueueManager(this), this);
        var1.registerEvents(new CustomKitListener(this), this);
        var1.registerEvents(new FightsListener(this), this);
        var1.registerEvents(new PartyListener(this), this);
        var1.registerEvents(new PartyRequestSender(this), this);
        var1.registerEvents(new JAndQListener(this), this);
        var1.registerEvents(new LMSListener(this), this);
        var1.registerEvents(new FightInventoryListener(this), this);
        var1.registerEvents(new MatchListener(this), this);
        var1.registerEvents(new FireballsListener(this), this);
        var1.registerEvents(new StatsDeathListener(this), this);
        var1.registerEvents(new SignStats(this), this);
        var1.registerEvents(new BracketsListener(this), this);
        var1.registerEvents(new SumoListener(this), this);
        var1.registerEvents(new PreviewListener(this), this);
        var1.registerEvents(new JuggernautListener(this), this);
        var1.registerEvents(new PartySettingsListener(this), this);
        var1.registerEvents(new RollbackListener(this), this);
        var1.registerEvents(new ReplayInventoryListener(), this);
        var1.registerEvents(new KitEditorListener(this), this);
        var1.registerEvents(this.botDuelCommand = new BotDuelCommand(this), this);
        var1.registerEvents(new SpawnItemsListener(this), this);
        var1.registerEvents(new KOTHListener(), this);
        var1.registerEvents(new PlayerSettingsInventoryListener(), this);
        var1.registerEvents(new ReportHook(), this);
        var1.registerEvents(new DeathListener(this), this);
        var1.registerEvents(this.ffaManager = new FFAManager(this), this);
        var1.registerEvents(new DifficultySelector(this), this);
        var1.registerEvents(new DelayedTeleportListener(this), this);
        var1.registerEvents(new ClicksPerSecond(this), this);
        var1.registerEvents(new BedWars(), this);
        var1.registerEvents(new SignGUI(), this);
        var1.registerEvents(this.arenaEntityTracker, this);
        var1.registerEvents(this.arenaChunkTicketManager, this);
        var1.registerEvents(this.kitEditorGUI = new KitEditorGUI(this), this);
        var1.registerEvents(new HealthBarListener(), this);
        if (!performanceMode) {
            var1.registerEvents(new LastInteractListener(), this);
        }
        var1.registerEvents(new BotHitDelayFix(), this);
        var1.registerEvents(new ToggleSprintFix(), this);
        var1.registerEvents(this.eventGUI = new EventGUI(this), this);
        var1.registerEvents(new ParkourListener(), this);
        var1.registerEvents(new SimpleKitSelector(), this);
        var1.registerEvents(new JoinMessagesListener(), this);
        var1.registerEvents(new FightWebhook(this), this);
        if (this.rankManager != null) {
            var1.registerEvents(new RankListener(this), this);
        }
        var1.registerEvents(new WinnerCommands(this), this);
        try {
            var1.registerEvents(new WinnerCommands.BotFightListener(), this);
        } catch (NoClassDefFoundError var7) {
        }
        if (!this.getConfiguration().getStringList("fight-start-commands").isEmpty()
                || !this.getConfiguration().getStringList("fight-end-commands").isEmpty()) {
            FightStartEndCommands var2 = new FightStartEndCommands();
            var1.registerEvents(var2, this);
            Scheduler.runLater(
                    () -> {
                        try {
                            var1.registerEvents(new FightStartEndCommands.BotFightListener(), this);
                        } catch (NoClassDefFoundError var3) {
                        }
                    },
                    100L);
        }
        if (this.getConfiguration().getBoolean("record-all-fights")
                || this.getConfiguration().getBoolean("record-elo-fights")) {
            var1.registerEvents(new PlayerRecorderListener(), this);
        }
        if (this.getSpectatorHandler() != null && this.getSpectatorHandler().isEnabled()) {
            var1.registerEvents(new SpectatorListener(this), this);
            SpectatorFightsListener var8 = new SpectatorFightsListener(this);
            var1.registerEvents(var8, this);
            try {
                var1.registerEvents(new SpectatorBotFightsListener(var8), this);
            } catch (NoClassDefFoundError var6) {
            }
        }
        if (this.getConfiguration().getBoolean("teleport-void-spawn")) {
            new VoidSpawnRunnable(this);
        }
        if (this.getConfiguration().getBoolean("rematch-item.enabled")) {
            var1.registerEvents(this.rematchItem = new RematchItem(this), this);
        }
        if (this.getConfiguration().getBoolean("map-chooser.enabled")) {
            var1.registerEvents(new ArenaSelectorListener(), this);
            ArenaSelector.inventoryTitle =
                    CommonUtil.translateColors(
                            this.getConfiguration().getString("map-chooser.title"));
            ArenaSelector.randomArenaIcon =
                    (ItemStack)
                            this.getConfiguration()
                                    .getAs("map-chooser.random-map-button", ItemStack.class);
        } else if (this.getConfiguration().getBoolean("map-selector.enabled")) {
            var1.registerEvents(new ArenaSelectorListener(), this);
            ArenaSelector.inventoryTitle =
                    CommonUtil.translateColors(
                            this.getConfiguration().getString("map-selector.title"));
            ArenaSelector.randomArenaIcon =
                    (ItemStack)
                            this.getConfiguration()
                                    .getAs("map-selector.random-map-button", ItemStack.class);
        }
        if (this.getConfiguration().getBoolean("bow-health")) {
            var1.registerEvents(new BowHealth(this), this);
        }
        if (this.getConfiguration().getBoolean("player-spawn-hider.enabled")) {
            Bukkit.getPluginManager().registerEvents(this.playerHider, this);
        }
        if (this.getConfiguration().getBoolean("enderpearl-cooldown.enabled")) {
            this.pearlListener = new PearlListener(this);
            var1.registerEvents(this.pearlListener, this);
        }
        if (this.getConfiguration().getBoolean("disable-grass-spread")) {
            var1.registerEvents(new GrassListener(), this);
        }
        var1.registerEvents(new CraftListener(), this);
        if (this.getConfiguration().getBoolean("no-hunger-in-lobby")) {
            var1.registerEvents(new HungerListener(this), this);
        }
        if (this.getConfiguration().getBoolean("disable-spawn-damage")) {
            var1.registerEvents(new SpawnDamageListener(this), this);
        }
        if (this.getConfiguration().getBoolean("anti-rain")) {
            var1.registerEvents(new AntiRainListener(), this);
        }
        if (this.getConfiguration().getBoolean("enderpearl-fix")) {
            var1.registerEvents(new PearlFix(), this);
        }
        if (this.getConfiguration().getBoolean("anti-lava-generator")) {
            var1.registerEvents(new AntiLavaGenerator(), this);
        }
        if (this.getConfiguration().getBoolean("prevent-item-dropping")) {
            var1.registerEvents(new SpawnDropListener(), this);
        }
        if (this.getConfiguration().getBoolean("prevent-tool-dropping")) {
            var1.registerEvents(new ToolDropListener(), this);
        }
        if (this.getConfiguration().getBoolean("disable-building-without-build-kit")) {
            var1.registerEvents(new BuildListener(), this);
        }
        if (this.getConfiguration().getBoolean("disable-building-outside-arenas")) {
            var1.registerEvents(new OutsideArenasBuildListener(), this);
        }
        if (this.getConfiguration().getBoolean("disable-regen-with-uhc-kits")) {
            var1.registerEvents(new RegenListener(), this);
        }
        if (this.getConfiguration().getBoolean("insta-soup")) {
            var1.registerEvents(new SoupListener(), this);
        }
        if (this.getConfiguration().getBoolean("insta-void")) {
            new InstaVoidRunnable(this, true);
        }
        if (this.getConfiguration().getBoolean("anti-fire")) {
            var1.registerEvents(new AntiFireListener(), this);
        }
        if (this.getConfiguration().getBoolean("remove-arrows")) {
            var1.registerEvents(new RemoveArrows(), this);
        }
        if (this.getConfiguration().getBoolean("golden-heads")) {
            var1.registerEvents(new GoldenHeads(this), this);
        }
        if (!this.getConfiguration()
                .getSection("elo-rewards")
                .getRoutesAsStrings(false)
                .isEmpty()) {
            var1.registerEvents(new EloReward(this), this);
        }
        if (this.getConfiguration().getBoolean("remove-bottles")) {
            var1.registerEvents(new BottleDrop(this), this);
        }
        if (this.getConfiguration().getBoolean("knockback.enabled")) {
            this.knockbackManager = new KnockbackManager(this);
            var1.registerEvents(new KnockbackListener(this), this);
        }
        if (!this.getConfiguration().getBoolean("disable-report-replay")) {
            Bukkit.getLogger()
                    .info(
                            "Enabled (experimental) report replays. Disable with disable-report-replay: true");
            var1.registerEvents(new ReportedFight(), this);
            if (var1.getPlugin("Citizens") != null && var1.getPlugin("Citizens").isEnabled()) {
                try {
                    var1.registerEvents(new ReportedFight.BotDuelListener(), this);
                } catch (Exception var5) {
                }
            }
        }
        var1.registerEvents(new TeleportListener(), this);
        try {
            if (!this.getConfiguration().getBoolean("disable-easter-eggs")
                    && new SimpleDateFormat("MM.dd").format(new Date()).equalsIgnoreCase("04.01")) {
                var1.registerEvents(new FirstOfApril(), this);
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
        } catch (Exception var4) {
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

    private void registerCommand(String var1, CommandExecutor var2) {
        PluginCommand var3 = this.getCommand(var1);
        var3.setExecutor(var2);
        if (var2 instanceof TabCompleter) {
            var3.setTabCompleter((TabCompleter) var2);
        } else {
            CommandCompleter var4 = var2.getClass().getAnnotation(CommandCompleter.class);
            if (var4 != null) {
                var3.setTabCompleter(
                        (var1x, var2x, var3x, var4x) -> {
                            ArrayList<String> var5 = null;
                            if (var4x.length == 1) {
                                if (var4.firstArgument().length > 0) {
                                    var5 = new ArrayList<>(Arrays.asList(var4.firstArgument()));
                                    var5.removeIf(
                                            var1xx ->
                                                    !var1xx.toLowerCase()
                                                            .startsWith(var4x[0].toLowerCase()));
                                }
                            } else if (var4x.length == 2 && var4.secondArgument().length > 0) {
                                var5 = new ArrayList<>(Arrays.asList(var4.secondArgument()));
                                var5.removeIf(
                                        var1xx ->
                                                !var1xx.toLowerCase()
                                                        .startsWith(var4x[1].toLowerCase()));
                            }
                            if (var5 != null && !var5.isEmpty()) {
                                var5.sort(new ContainsComparator(var4x[0]));
                                return var5;
                            } else {
                                return null;
                            }
                        });
            }
        }
    }

    public MetadataValue getMetadata(Metadatable var1, String var2) {
        List var3 = var1.getMetadata(var2);
        if (var3 != null && !var3.isEmpty()) {
            for (MetadataValue var5 : (Iterable<MetadataValue>) (var3)) {
                if (var5 != null
                        && var5.getOwningPlugin() != null
                        && var5.getOwningPlugin() == this) {
                    return var5;
                }
            }
            return null;
        } else {
            return null;
        }
    }

    public BukkitAudiences getAudiences() {
        return this.audiences;
    }

    public Audience getAudience(CommandSender var1) {
        return this.audiences.sender(var1);
    }

    public void sendMessage(CommandSender var1, String var2) {
        this.sendMessage(var1, var2, true, null);
    }

    public void sendMessage(CommandSender var1, String var2, boolean var3) {
        this.sendMessage(var1, var2, var3, null);
    }

    public void sendMessage(CommandSender var1, String var2, Map<String, Object> var3) {
        this.sendMessage(var1, var2, true, var3);
    }

    public void sendMessage(
            CommandSender var1, String var2, boolean var3, Map<String, Object> var4) {
        String var5 = this.getRawMessage(var1, var2, true);
        if (var4 != null) {
            var5 = this.replaceTokens(var5, var4);
        }
        if (var1 instanceof Player) {
            var5 = this.replacePlayerPlaceholders((Player) var1, var5);
        }
        var5 = CommonUtil.stringDisplayFunc(var5);
        if (var5 != null && !"false".equals(var5)) {
            this.getAudience(var1)
                    .sendMessage(AdventureUtil.parse(var3 ? this.getPrefix() + var5 : var5));
        }
    }

    public void sendTitle(CommandSender var1, String var2, String var3) {
        this.sendTitle(var1, var2, var3, null);
    }

    public void sendTitle(
            CommandSender var1, String var2, String var3, int var4, int var5, int var6) {
        this.sendTitle(var1, var2, var3, var4, var5, var6, null);
    }

    public void sendTitle(CommandSender var1, String var2, String var3, Map<String, Object> var4) {
        int[] var5 = this.getTitleTimings(var2, var3);
        this.sendTitle(var1, var2, var3, var5[0], var5[1], var5[2], var4);
    }

    public void sendTitle(
            CommandSender var1,
            String var2,
            String var3,
            int var4,
            int var5,
            int var6,
            Map<String, Object> var7) {
        String var8 = this.getRawMessage(var1, var2, true);
        String var9 = this.getRawMessage(var1, var3, true);
        if (var7 != null) {
            var8 = this.replaceTokens(var8, var7);
            var9 = this.replaceTokens(var9, var7);
        }
        if (var1 instanceof Player) {
            Player var10 = (Player) var1;
            var8 = this.replacePlayerPlaceholders(var10, var8);
            var9 = this.replacePlayerPlaceholders(var10, var9);
        }
        var8 = CommonUtil.stringDisplayFunc(var8);
        var9 = CommonUtil.stringDisplayFunc(var9);
        boolean var14 = true;
        boolean var11 = true;
        if (var8 == null || "false".equals(var8)) {
            var14 = false;
            var8 = "";
        }
        if (var9 == null || "false".equals(var9)) {
            var11 = false;
            var9 = "";
        }
        if (var14 || var11) {
            AdventureUtil.sendTitle(
                    this.getAudience(var1),
                    AdventureUtil.parse(var8),
                    AdventureUtil.parse(var9),
                    var4,
                    var5,
                    var6);
        }
    }

    private int[] getTitleTimings(String var1, String var2) {
        int var3 = 10;
        int var4 = 70;
        int var5 = 20;
        YamlConfiguration var6 = this.getFileManager().getMiscConfig();
        if (var6 != null) {
            var3 = var6.getInt("titles.default.fade-in", var3);
            var4 = var6.getInt("titles.default.stay", var4);
            var5 = var6.getInt("titles.default.fade-out", var5);
            String var7 = this.findTitleConfiguration(var6, var1, var2);
            if (var7 != null) {
                var3 = var6.getInt("titles." + var7 + ".fade-in", var3);
                var4 = var6.getInt("titles." + var7 + ".stay", var4);
                var5 = var6.getInt("titles." + var7 + ".fade-out", var5);
            }
        }
        return new int[] {Math.max(0, var3), Math.max(0, var4), Math.max(0, var5)};
    }

    private String findTitleConfiguration(YamlConfiguration var1, String var2, String var3) {
        if (var1.isConfigurationSection("titles." + var2)) {
            return var2;
        } else {
            return var1.isConfigurationSection("titles." + var3) ? var3 : null;
        }
    }

    public String[] translateMessageLines(
            CommandSender var1, String var2, boolean var3, Map<String, Object> var4) {
        String var5 = this.getRawMessage(var1, var2, false);
        String var6 = var3 ? this.getPrefix() : "";
        String[] var7;
        if (var1 instanceof Player) {
            var7 =
                    this.replacePlayerPlaceholders((Player) var1, this.replaceTokens(var5, var4))
                            .split("\\\\n");
        } else {
            var7 = this.replaceTokens(var5, var4).split("\\\\n");
        }
        if (var3) {
            for (int var8 = 0; var8 < var7.length; var8++) {
                var7[var8] = var6 + var7[var8];
            }
        }
        for (int var9 = 0; var9 < var7.length; var9++) {
            var7[var9] = AdventureUtil.toLegacy(AdventureUtil.parse(var7[var9]));
        }
        return var7;
    }

    public String getRawMessage(CommandSender var1, String var2, boolean var3) {
        return this.getRawMessage(var1, var2, var3, null);
    }

    public String getRawMessage(
            CommandSender var1, String var2, boolean var3, Map<String, Object> var4) {
        String var5 =
                this.getConfiguration().getString("default-language", "english").toLowerCase();
        String var6 = var5;
        if (var1 instanceof Player) {
            Player var7 = (Player) var1;
            if (Bukkit.getPlayer(var7.getUniqueId()) != null) {
                String var8 = PlayerSettings.getPlayerSettings(var7).getLanguage();
                if (var8 != null && !var8.trim().isEmpty()) {
                    var6 = var8.toLowerCase();
                }
            }
        }
        String var10 = var6 + "." + var2.toLowerCase();
        Object var11 = this.getFileManager().getMessagesConfig().get(var10);
        String var9 =
                var3 ? StringUtil.toMiniMessageLines(var11) : StringUtil.toMultilineString(var11);
        if (var9 == null) {
            var9 =
                    this.getFileManager()
                            .getMessagesConfig()
                            .getString(var5 + "." + var2.toLowerCase());
            if (var9 == null && !var5.equals("english")) {
                var11 =
                        this.getFileManager()
                                .getMessagesConfig()
                                .get("english." + var2.toLowerCase());
                var9 =
                        var3
                                ? StringUtil.toMiniMessageLines(var11)
                                : StringUtil.toMultilineString(var11);
            }
            if (var9 == null) {
                var9 = "<missing message \"" + var2 + "\">";
                this.getLogger().warning("Missing message in messages.yml \"" + var2 + "\"");
            } else {
                this.getLogger()
                        .warning(
                                "Missing message in messages.yml \""
                                        + var2
                                        + "\" for language "
                                        + var6
                                        + ", using english language");
            }
        }
        if (var4 != null) {
            var9 = this.replaceTokens(var9, var4);
        }
        return var9;
    }

    public String replaceTokens(String var1, Map<String, Object> var2) {
        if (var2 == null) {
            return var1;
        }
        String var3 = var1;
        for (Entry var5 : var2.entrySet()) {
            var3 = var3.replace((CharSequence) var5.getKey(), var5.getValue().toString());
        }
        return var3;
    }

    private String replacePlayerPlaceholders(Player var1, String var2) {
        return this.placeholders.replacePlaceholders(var1, var2, "", true);
    }

    public String getPrefix() {
        return CommonUtil.translateColors(this.getConfiguration().getString("prefix"));
    }

    public void clear(Player var1, boolean var2, boolean var3) {
        this.resetPlayer(var1, var2, var3, false);
    }

    public void resetPlayer(Player var1, boolean var2, boolean var3, boolean var4) {
        if (!var1.isDead() || disabling && Bukkit.isPrimaryThread()) {
            if (!var1.getActivePotionEffects().isEmpty()) {
                Scheduler.ensureMainThread(
                        () -> {
                            for (PotionEffect var2x : var1.getActivePotionEffects()) {
                                var1.removePotionEffect(var2x.getType());
                            }
                        });
            }
            if (var1.getWalkSpeed() != 0.2F) {
                Scheduler.runSync(() -> var1.setWalkSpeed(0.2F));
            }
            PlayerInventory.clearInventoryOnly(var1);
            var1.setHealth(var1.getMaxHealth());
            var1.setFoodLevel(20);
            var1.setSaturation(5.0F);
            var1.setFireTicks(0);
            var1.updateInventory();
            if (var3) {
                BattleKit.deselectKit(var1);
            }
            if (var3) {
                this.removeEnderPearls(var1.getWorld(), var1);
            }
            if (var2) {
                this.practiceUtils.lobby(var1, var4);
            }
            this.getNMSProvider().getAccess().clearArrows(var1);
        } else {
            Scheduler.runLater(
                    () -> {
                        if (var1.isDead()) {
                            var1.spigot().respawn();
                            if (!var1.isDead()) {
                                this.resetPlayer(var1, var2, var3, var4);
                            }
                        }
                    },
                    3L);
        }
    }

    public void removeEnderPearls(World var1, Player var2) {
        Scheduler.ensureMainThread(
                () -> {
                    for (EnderPearl var2x : var2.getWorld().getEntitiesByClass(EnderPearl.class)) {
                        if (var2x.getShooter() == var2) {
                            var2x.remove();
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

    public void setSpectatorHandler(SpectatorHandler var1) {
        this.spectatorHandler = var1;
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
