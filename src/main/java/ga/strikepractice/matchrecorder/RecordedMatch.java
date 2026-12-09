package ga.strikepractice.matchrecorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.DefaultBattleKit;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.savedfights.SavedFight;
import ga.strikepractice.matchrecorder.replay.ReplayFight;
import ga.strikepractice.matchrecorder.replay.ReplayStarter;
import ga.strikepractice.matchrecorder.storage.StoredReplay;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@APIClass
@SerializableAs("RecordedMatch")
public class RecordedMatch extends ReplayStarter implements ConfigurationSerializable {

    public static boolean FULL_LOAD;

    public static Map<RecordedMatch, HashSet<ReplayFight>> fights = new HashMap<>();

    private List<RecordedPlayer> recordedPlayers = new ArrayList<>();

    private List<FightInventory> fightInventories = new ArrayList<>();

    private Map<UUID, String> players;

    private Arena arena;

    private String arenaName;

    private BattleKit kit;

    private StoredReplay storedReplay;

    private String dateFormat;

    private long started;

    private long ended;

    private boolean mySQLInventories;

    public RecordedMatch(Map<UUID, String> var1, BattleKit var2, Arena var3) {
        this.setArena(var3);
        this.kit = var2;
        this.players = var1;
        this.started = System.currentTimeMillis();
    }

    @Override
    public ReplayFight startPlayback(int var1) {
        if (this.updateArena()) {
            this.freeMemory();
            ReplayFight var2 =
                    new ReplayFight(
                            new ArrayList<>(this.recordedPlayers),
                            this,
                            this.kit,
                            this.arena,
                            var1);
            if (var2.canStart()) {
                if (this.recordedPlayers.size() == 0) {
                    this.loadEverythingAsync(
                            () -> {
                                if (this.recordedPlayers.isEmpty()) {
                                    var2.forceEnd(
                                            ChatColor.RED
                                                    + "The replay could not be started. The replay might be corrupted.");
                                    for (UUID var3x : new ArrayList<>(var2.spectators)) {
                                        Player var4 = Bukkit.getPlayer(var3x);
                                        if (var4 != null) {
                                            ReplayFight.removeSpectator(var4);
                                            var4.sendMessage(
                                                    ChatColor.RED
                                                            + "The replay could not be started. The replay might be corrupted.");
                                        }
                                    }
                                    if (fights.containsKey(this)) {
                                        HashSet var5 = fights.get(this);
                                        if (var5.remove(var2)) {
                                            fights.put(this, var5);
                                        }
                                    }
                                    var2.getArena().setUsing(false);
                                } else {
                                    var2.setRecordedPlayers(new ArrayList<>(this.recordedPlayers));
                                    var2.start();
                                    var2.sendFIMessages(this.fightInventories);
                                }
                            });
                } else {
                    var2.setRecordedPlayers(new ArrayList<>(this.recordedPlayers));
                    var2.start();
                    var2.sendFIMessages(this.fightInventories);
                }
                HashSet var3 = fights.getOrDefault(this, new HashSet<>());
                var3.add(var2);
                fights.put(this, var3);
                return var2;
            }
        }
        return null;
    }

    @Override
    public void stopPlayback(final ReplayFight var1) {
        if (!var1.hasEnded()) {
            var1.setEnded(true);
            var1.getArena().setUsing(true);
            (new BukkitRunnable() {

                        public void run() {
                            var1.forceEnd(null);
                            for (UUID var2 : new ArrayList<>(var1.spectators)) {
                                Player var3 = Bukkit.getPlayer(var2);
                                if (var3 != null) {
                                    ReplayFight.removeSpectator(var3);
                                }
                            }
                            if (RecordedMatch.fights.containsKey(RecordedMatch.this)) {
                                HashSet var4 = RecordedMatch.fights.get(RecordedMatch.this);
                                if (var4.remove(var1)) {
                                    RecordedMatch.fights.put(RecordedMatch.this, var4);
                                }
                            }
                            var1.getArena().setUsing(false);
                        }
                    })
                    .runTaskLater(
                            StrikePractice.getInstance(),
                            20L
                                    * StrikePractice.getInstance()
                                            .getConfiguration()
                                            .getInt("wait-before-teleport")
                                            .intValue());
            this.freeMemory();
        }
    }

    public boolean updateArena() {
        return this.arena == null
                ? false
                : (this.arena = this.findArena(this.arena)) != null
                        && !this.arena.isUsing()
                        && !this.arena.needsRollback();
    }

    private Arena findArena(Arena var1) {
        if (!var1.getName().toLowerCase().contains("brackets")
                && !var1.getName().equalsIgnoreCase("koth")) {
            String var6 = var1.getName();
            if (var1.getName().contains(":")) {
                var6 = var1.getName().split(":")[1];
            }
            boolean var7 = false;
            for (Arena var5 : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if ((var5.getName().equals(var6) || var5.getName().endsWith(":" + var6))
                        && !var1.getName().equalsIgnoreCase("koth")
                        && !var1.getName().equalsIgnoreCase("brackets")
                        && (var5.isBuild() || this.kit != null && !this.kit.isBuild())) {
                    var7 = true;
                    if (!var5.isUsing() && !var5.needsRollback()) {
                        this.arenaName = var5.getDisplayName();
                        return var5;
                    }
                }
            }
            if (!var7) {
                for (Arena var9 : StrikePractice.getInstance().getArenasManager().getArenas()) {
                    if ((var9.getName().equals(var6) || var9.getName().endsWith(":" + var6))
                            && !var1.getName().equalsIgnoreCase("koth")
                            && !var1.getName().equalsIgnoreCase("brackets")
                            && !var9.isUsing()
                            && !var9.needsRollback()) {
                        this.arenaName = var9.getDisplayName();
                        return var9;
                    }
                }
            }
            this.arenaName = var1.getDisplayName();
            return var1;
        } else {
            for (Arena var3 : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if (var3.getName().endsWith(":" + var1.getName())
                        && !var3.isUsing()
                        && (this.kit == null || !var3.needsRollback() && this.kit.isBuild())) {
                    this.arenaName = var3.getDisplayName();
                    return var3;
                }
            }
            this.arenaName = var1.getDisplayName();
            return null;
        }
    }

    public void loadEverything() {
        FULL_LOAD = true;
        this.getStoredMatch().reload();
        RecordedMatch var1 = (RecordedMatch) this.getStoredMatch().getConfig().get("match");
        this.recordedPlayers = var1.getRecordedPlayers();
        if (this.mySQLInventories) {
            if (this.fightInventories.isEmpty()
                    && (StrikePractice.getInstance()
                                    .getConfiguration()
                                    .getBoolean("save-elo-fights")
                            || StrikePractice.getInstance()
                                            .getConfiguration()
                                            .getBoolean("save-all-fights")
                                    && StrikePractice.getInstance().isMySQL)) {
                try {
                    SavedFight var2 = SavedFight.byReplayId(this.getUUID());
                    if (var2 != null) {
                        for (FightInventory var4 : var2.getLosersInventories()) {
                            var4.save();
                            this.fightInventories.add(var4);
                        }
                        for (FightInventory var7 : var2.getWinnersInventories()) {
                            var7.save();
                            this.fightInventories.add(var7);
                        }
                    }
                } catch (Exception var5) {
                    Bukkit.getLogger().info("Failed to load fight inventories... this is harmless");
                    var5.printStackTrace();
                }
            }
        } else {
            this.fightInventories = var1.getFightInventories();
        }
    }

    public void loadEverythingAsync(Runnable var1) {
        Scheduler.runAsync(
                () -> {
                    this.loadEverything();
                    Scheduler.runSync(var1);
                });
    }

    public RecordedMatch(Map<String, Object> var1) {
        this.load(var1);
    }

    private void load(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                if (var1.containsKey("started") && var1.get("started") instanceof Long) {
                    this.started = (Long) var1.get("started");
                }
                if (var1.containsKey("ended") && var1.get("ended") instanceof Long) {
                    this.ended = (Long) var1.get("ended");
                }
                if (var1.containsKey("arena") && var1.get("arena") instanceof String) {
                    this.setArena((String) var1.get("arena"));
                }
                if (var1.containsKey("match-uuid") && var1.get("match-uuid") instanceof String) {
                    this.uuid = UUID.fromString((String) var1.get("match-uuid"));
                }
                if (var1.containsKey("kit") && var1.get("kit") instanceof String) {
                    String var2 = (String) var1.get("kit");
                    for (BattleKit var4 : StrikePractice.getInstance().kits) {
                        if (var4.getName().equals(var2)) {
                            this.kit = var4;
                        }
                    }
                    if (this.kit == null) {
                        this.kit = new DefaultBattleKit("Unknown Kit");
                    }
                }
                if (FULL_LOAD
                        && var1.containsKey("fight-inventories")
                        && var1.get("fight-inventories") instanceof List) {
                    for (Object var8 : (List) var1.get("fight-inventories")) {
                        if (var8 instanceof String) {
                            this.fightInventories.add(
                                    FightInventory.fromLegacyString((String) var8));
                        }
                    }
                } else if (StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getBoolean("save-elo-fights")
                                && this.kit.isElo()
                        || StrikePractice.getInstance()
                                .getConfiguration()
                                .getBoolean("save-all-fights")) {
                    this.mySQLInventories = true;
                }
                this.players = new HashMap<>();
                if (var1.containsKey("activity")) {
                    Object var7 = var1.get("activity");
                    if (var7 instanceof List) {
                        for (Object var10 : (List) var7) {
                            if (var10 instanceof RecordedPlayer) {
                                RecordedPlayer var5 = (RecordedPlayer) var10;
                                this.recordedPlayers.add(var5);
                                this.players.put(var5.getUuid(), var5.getName());
                            }
                        }
                    }
                }
                if (!FULL_LOAD) {
                    this.recordedPlayers.clear();
                }
            }
        }
    }

    public void freeMemory() {
        this.recordedPlayers.clear();
        this.fightInventories.clear();
        this.storedReplay = null;
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("arena", this.arena.getName());
        var1.put("kit", this.kit.getName());
        var1.put("match-uuid", this.getUUID().toString());
        var1.put("started", this.started);
        var1.put("ended", this.ended);
        var1.put("activity", this.recordedPlayers);
        if (this.fightInventories != null && this.fightInventories.isEmpty()) {
            if (StrikePractice.getInstance().getConfiguration().getBoolean("save-elo-fights")
                            && this.kit.isElo()
                    || StrikePractice.getInstance()
                            .getConfiguration()
                            .getBoolean("save-all-fights")) {
                return var1;
            }
            ArrayList var2 = new ArrayList();
            for (FightInventory var4 : this.fightInventories) {
                var2.add(var4.toLegacyString());
            }
            var1.put("fight-inventories", var2);
        }
        return var1;
    }

    public static RecordedMatch deserialize(Map<String, Object> var0) {
        return new RecordedMatch(var0);
    }

    public void saveToStorage(boolean var1) {
        this.ended = System.currentTimeMillis();
        if (var1) {
            Scheduler.runAsync(() -> this.saveToStorage(false));
        } else {
            SPDebugger.debug("Saving replay " + this.getUUID());
            StoredReplay var2 = this.getStoredMatch();
            var2.getConfig().set("match", this);
            var2.save();
            for (UUID var4 : this.players.keySet()) {
                List var5;
                if (StrikePractice.getInstance()
                        .getRecordedMatchesManager()
                        .getRecordedDuels()
                        .containsKey(var4)) {
                    var5 =
                            StrikePractice.getInstance()
                                    .getRecordedMatchesManager()
                                    .getRecordedDuels()
                                    .get(var4);
                } else {
                    var5 = new ArrayList();
                }
                var5.add(this);
                var5.sort(new RecordedMatchComparatorByDate());
                StrikePractice.getInstance()
                        .getRecordedMatchesManager()
                        .getRecordedDuels()
                        .put(var4, var5);
            }
            this.freeMemory();
        }
    }

    public List<FightInventory> getFightInventories() {
        return this.fightInventories;
    }

    public void setFightInventories(List<FightInventory> var1) {
        this.fightInventories = var1;
    }

    public List<RecordedPlayer> getRecordedPlayers() {
        return this.recordedPlayers;
    }

    public void setRecordedPlayers(ArrayList<RecordedPlayer> var1) {
        this.recordedPlayers = var1;
    }

    public Map<UUID, String> getPlayers() {
        return this.players;
    }

    public void setPlayers(Map<UUID, String> var1) {
        this.players = var1;
    }

    public BattleKit getKit() {
        return this.kit;
    }

    public void setKit(BattleKit var1) {
        this.kit = var1;
    }

    public long getStarted() {
        return this.started;
    }

    public void setStarted(long var1) {
        this.started = var1;
    }

    public long getEnded() {
        return this.ended;
    }

    public void setEnded(long var1) {
        this.ended = var1;
    }

    public String getDateFormat() {
        if (this.dateFormat == null) {
            SimpleDateFormat var1 =
                    new SimpleDateFormat(
                            StrikePractice.getInstance()
                                    .getConfiguration()
                                    .getString("date-format"));
            this.dateFormat = var1.format(new Date(this.started));
        }
        return this.dateFormat;
    }

    public Arena getArena() {
        return this.arena;
    }

    public String getArenaName() {
        return this.arenaName;
    }

    public void setArena(Arena var1) {
        if (this.setArena(var1.getName()) == null) {
            this.arena = var1;
        }
    }

    public Arena setArena(String var1) {
        if (var1.contains(":") && var1.split(":").length > 1) {
            String var2 = var1.split(":")[1];
            for (Arena var4 : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if (var4.getName().equals(var2)) {
                    this.arenaName = var4.getDisplayName();
                    return this.arena = var4;
                }
            }
        }
        for (Arena var6 : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (var6.getName().equals(var1)) {
                this.arenaName = var6.getDisplayName();
                return this.arena = var6;
            }
        }
        return this.arena = null;
    }

    public StoredReplay getStoredMatch() {
        if (this.storedReplay == null) {
            this.storedReplay = StoredReplay.create(this);
        }
        return this.storedReplay;
    }
}
