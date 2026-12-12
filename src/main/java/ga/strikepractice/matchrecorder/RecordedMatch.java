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
    private final Map<UUID, Boolean> savedResults = new HashMap<>();

    public boolean lostFight(FightInventory inventory) {
        // A player can surrender without dying. Older file replays only store the death flag.
        return savedResults.getOrDefault(inventory.getUUID(), inventory.isDead());
    }

    private void restoreInventory(FightInventory inventory, boolean lost) {
        if (inventory == null) {
            return;
        }
        savedResults.put(inventory.getUUID(), lost);
        StrikePractice.getInstance().getFightInventoryManager().saveInventory(inventory);
        fightInventories.add(inventory);
    }

    public RecordedMatch(Map<UUID, String> players, BattleKit kit, Arena arena) {
        this.setArena(arena);
        this.kit = kit;
        this.players = players;
        this.started = System.currentTimeMillis();
    }

    @Override
    public ReplayFight startPlayback(int killCamSeconds) {
        if (this.updateArena()) {
            this.freeMemory();
            ReplayFight replayFight = new ReplayFight(new ArrayList<>(this.recordedPlayers),
                    this, this.kit, this.arena, killCamSeconds);
            if (replayFight.canStart()) {
                if (this.recordedPlayers.size() == 0) {
                    this.loadEverythingAsync(() -> {
                        if (this.recordedPlayers.isEmpty()) {
                            replayFight.forceEnd(ChatColor.RED
                                    + "The replay could not be started. The replay might be corrupted.");
                            for (UUID playerId : new ArrayList<>(replayFight.spectators)) {
                                Player player = Bukkit.getPlayer(playerId);
                                if (player != null) {
                                    ReplayFight.removeSpectator(player);
                                    player.sendMessage(ChatColor.RED
                                        + "The replay could not be started. The replay might be corrupted.");
                                }
                            }
                            if (fights.containsKey(this)) {
                                HashSet<ReplayFight> members = fights.get(this);
                                if (members.remove(replayFight)) {
                                    fights.put(this, members);
                                }
                            }
                            replayFight.getArena().setUsing(false);
                        } else {
                            replayFight.setRecordedPlayers(new ArrayList<>(this.recordedPlayers));
                            replayFight.start();
                            replayFight.sendFIMessages(this.fightInventories);
                        }
                    });
                } else {
                    replayFight.setRecordedPlayers(new ArrayList<>(this.recordedPlayers));
                    replayFight.start();
                    replayFight.sendFIMessages(this.fightInventories);
                }
                HashSet<ReplayFight> orDefault = fights.getOrDefault(this, new HashSet<>());
                orDefault.add(replayFight);
                fights.put(this, orDefault);
                return replayFight;
            }
        }
        return null;
    }

    @Override
    public void stopPlayback(final ReplayFight replayFight) {
        if (replayFight.hasEnded()) {
            return;
        }

        replayFight.setEnded(true);
        replayFight.getArena().setUsing(true);
        (new BukkitRunnable() {
            public void run() {
                replayFight.forceEnd(null);
                for (UUID playerId : new ArrayList<>(replayFight.spectators)) {
                    Player player = Bukkit.getPlayer(playerId);
                    if (player != null) {
                        ReplayFight.removeSpectator(player);
                    }
                }
                if (RecordedMatch.fights.containsKey(RecordedMatch.this)) {
                    HashSet<ReplayFight> members = RecordedMatch.fights.get(RecordedMatch.this);
                    if (members.remove(replayFight)) {
                        RecordedMatch.fights.put(RecordedMatch.this, members);
                    }
                }
                replayFight.getArena().setUsing(false);
            }
        }).runTaskLater(StrikePractice.getInstance(), 20L * StrikePractice.getInstance()
                .getConfiguration().getInt("wait-before-teleport").intValue());
        this.freeMemory();
    }

    public boolean updateArena() {
        return this.arena == null ? false : (this.arena = this.findArena(this.arena)) != null
                && !this.arena.isUsing() && !this.arena.needsRollback();
    }

    private Arena findArena(Arena arena) {
        if (!(!arena.getName().toLowerCase().contains("brackets") && !arena.getName().equalsIgnoreCase("koth"))) {
            for (Arena currentArena : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if (currentArena.getName().endsWith(":" + arena.getName()) && !currentArena.isUsing()
                        && (this.kit == null || !currentArena.needsRollback() && this.kit.isBuild())) {
                    this.arenaName = currentArena.getDisplayName();
                    return currentArena;
                }
            }
            this.arenaName = arena.getDisplayName();
            return null;
        }

        String name = arena.getName();
        if (arena.getName().contains(":")) {
            name = arena.getName().split(":")[1];
        }
        boolean found = false;
        for (Arena currentArena : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if ((currentArena.getName().equals(name) || currentArena.getName().endsWith(":" + name))
                    && !arena.getName().equalsIgnoreCase("koth") && !arena.getName().equalsIgnoreCase("brackets")
                    && (currentArena.isBuild() || this.kit != null && !this.kit.isBuild())) {
                found = true;
                if (!currentArena.isUsing() && !currentArena.needsRollback()) {
                    this.arenaName = currentArena.getDisplayName();
                    return currentArena;
                }
            }
        }
        if (!found) {
            for (Arena currentArena : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if ((currentArena.getName().equals(name) || currentArena.getName().endsWith(":" + name))
                        && !arena.getName().equalsIgnoreCase("koth")
                        && !arena.getName().equalsIgnoreCase("brackets") && !currentArena.isUsing()
                        && !currentArena.needsRollback()) {
                    this.arenaName = currentArena.getDisplayName();
                    return currentArena;
                }
            }
        }
        this.arenaName = arena.getDisplayName();
        return arena;
    }

    public void loadEverything() {
        FULL_LOAD = true;
        this.getStoredMatch().reload();
        RecordedMatch recordedMatch = (RecordedMatch) this.getStoredMatch().getConfig().get("match");
        this.recordedPlayers = recordedMatch.getRecordedPlayers();
        if (this.mySQLInventories) {
            if (!(this.fightInventories.isEmpty() && (StrikePractice.getInstance().getConfiguration()
                    .getBoolean("save-elo-fights") || StrikePractice.getInstance().getConfiguration()
                    .getBoolean("save-all-fights") && StrikePractice.getInstance().isMySQL))) {
                return;
            }

            try {
                SavedFight savedFight = SavedFight.byReplayId(this.getUUID());
                if (savedFight != null) {
                    for (FightInventory inventory : savedFight.getLosersInventories()) {
                        restoreInventory(inventory, true);
                    }
                    for (FightInventory inventory : savedFight.getWinnersInventories()) {
                        restoreInventory(inventory, false);
                    }
                }
            } catch (Exception failure) {
                Bukkit.getLogger().info("Failed to load fight inventories... this is harmless");
                failure.printStackTrace();
            }
        } else {
            this.fightInventories = recordedMatch.getFightInventories();
        }
    }

    public void loadEverythingAsync(Runnable runnable) {
        Scheduler.runAsync(() -> {
            this.loadEverything();
            Scheduler.runSync(runnable);
        });
    }

    public RecordedMatch(Map<String, Object> matchData) {
        this.load(matchData);
    }

    private void load(Map<String, Object> matchData) {
        if (matchData == null) {
            return;
        }

        if (matchData.isEmpty()) {
            return;
        }

        if (matchData.containsKey("started") && matchData.get("started") instanceof Long) {
            this.started = (Long) matchData.get("started");
        }
        if (matchData.containsKey("ended") && matchData.get("ended") instanceof Long) {
            this.ended = (Long) matchData.get("ended");
        }
        if (matchData.containsKey("arena") && matchData.get("arena") instanceof String) {
            this.setArena((String) matchData.get("arena"));
        }
        if (matchData.containsKey("match-uuid") && matchData.get("match-uuid") instanceof String) {
            this.uuid = UUID.fromString((String) matchData.get("match-uuid"));
        }
        if (matchData.containsKey("kit") && matchData.get("kit") instanceof String) {
            String kit = (String) matchData.get("kit");
            for (BattleKit currentKit : StrikePractice.getInstance().kits) {
                if (currentKit.getName().equals(kit)) {
                    this.kit = currentKit;
                }
            }
            if (this.kit == null) {
                this.kit = new DefaultBattleKit("Unknown Kit");
            }
        }
        if (FULL_LOAD && matchData.containsKey("fight-inventories")
                && matchData.get("fight-inventories") instanceof List) {
            for (Object inventoryData : (List) matchData.get("fight-inventories")) {
                if (inventoryData instanceof String) {
                    this.fightInventories.add(FightInventory.fromLegacyString((String) inventoryData));
                }
            }
        } else if (StrikePractice.getInstance().getConfiguration().getBoolean("save-elo-fights") && this.kit.isElo()
                || StrikePractice.getInstance().getConfiguration().getBoolean("save-all-fights")) {
            this.mySQLInventories = true;
        }
        this.players = new HashMap<>();
        if (matchData.containsKey("activity")) {
            Object activity = matchData.get("activity");
            if (activity instanceof List) {
                for (Object recordedPlayerData : (List) activity) {
                    if (recordedPlayerData instanceof RecordedPlayer) {
                        RecordedPlayer recordedPlayer = (RecordedPlayer) recordedPlayerData;
                        this.recordedPlayers.add(recordedPlayer);
                        this.players.put(recordedPlayer.getUuid(), recordedPlayer.getName());
                    }
                }
            }
        }
        if (!FULL_LOAD) {
            this.recordedPlayers.clear();
        }
    }

    public void freeMemory() {
        this.recordedPlayers.clear();
        this.fightInventories.clear();
        savedResults.clear();
        this.storedReplay = null;
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("arena", this.arena.getName());
        serialized.put("kit", this.kit.getName());
        serialized.put("match-uuid", this.getUUID().toString());
        serialized.put("started", this.started);
        serialized.put("ended", this.ended);
        serialized.put("activity", this.recordedPlayers);
        if (this.fightInventories != null && this.fightInventories.isEmpty()) {
            if (StrikePractice.getInstance().getConfiguration().getBoolean("save-elo-fights") && this.kit.isElo()
                    || StrikePractice.getInstance().getConfiguration().getBoolean("save-all-fights")) {
                return serialized;
            }
            ArrayList<String> fightInventories = new ArrayList<>();
            for (FightInventory fightInventory : this.fightInventories) {
                fightInventories.add(fightInventory.toLegacyString());
            }
            serialized.put("fight-inventories", fightInventories);
        }
        return serialized;
    }

    public static RecordedMatch deserialize(Map<String, Object> matchData) {
        return new RecordedMatch(matchData);
    }

    public void saveToStorage(boolean async) {
        this.ended = System.currentTimeMillis();
        if (async) {
            Scheduler.runAsync(() -> this.saveToStorage(false));
        } else {
            SPDebugger.debug("Saving replay " + this.getUUID());
            StoredReplay storedReplay = this.getStoredMatch();
            storedReplay.getConfig().set("match", this);
            storedReplay.save();
            for (UUID playerId : this.players.keySet()) {
                List<RecordedMatch> playerMatches;
                if (StrikePractice.getInstance().getRecordedMatchesManager()
                        .getRecordedDuels().containsKey(playerId)) {
                    playerMatches = StrikePractice.getInstance().getRecordedMatchesManager()
                            .getRecordedDuels().get(playerId);
                } else {
                    playerMatches = new ArrayList<>();
                }
                playerMatches.add(this);
                playerMatches.sort(new RecordedMatchComparatorByDate());
                StrikePractice.getInstance().getRecordedMatchesManager()
                        .getRecordedDuels().put(playerId, playerMatches);
            }
            this.freeMemory();
        }
    }

    public List<FightInventory> getFightInventories() {
        return this.fightInventories;
    }

    public void setFightInventories(List<FightInventory> fightInventories) {
        this.fightInventories = fightInventories;
    }

    public List<RecordedPlayer> getRecordedPlayers() {
        return this.recordedPlayers;
    }

    public void setRecordedPlayers(ArrayList<RecordedPlayer> recordedPlayers) {
        this.recordedPlayers = recordedPlayers;
    }

    public Map<UUID, String> getPlayers() {
        return this.players;
    }

    public void setPlayers(Map<UUID, String> players) {
        this.players = players;
    }

    public BattleKit getKit() {
        return this.kit;
    }

    public void setKit(BattleKit kit) {
        this.kit = kit;
    }

    public long getStarted() {
        return this.started;
    }

    public void setStarted(long started) {
        this.started = started;
    }

    public long getEnded() {
        return this.ended;
    }

    public void setEnded(long ended) {
        this.ended = ended;
    }

    public String getDateFormat() {
        if (this.dateFormat == null) {
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat(StrikePractice.getInstance()
                    .getConfiguration().getString("date-format"));
            this.dateFormat = simpleDateFormat.format(new Date(this.started));
        }
        return this.dateFormat;
    }

    public Arena getArena() {
        return this.arena;
    }

    public String getArenaName() {
        return this.arenaName;
    }

    public void setArena(Arena arena) {
        if (this.setArena(arena.getName()) == null) {
            this.arena = arena;
        }
    }

    public Arena setArena(String arena) {
        if (arena.contains(":") && arena.split(":").length > 1) {
            String arenaName = arena.split(":")[1];
            for (Arena currentArena : StrikePractice.getInstance().getArenasManager().getArenas()) {
                if (currentArena.getName().equals(arenaName)) {
                    this.arenaName = currentArena.getDisplayName();
                    return this.arena = currentArena;
                }
            }
        }
        for (Arena currentArena : StrikePractice.getInstance().getArenasManager().getArenas()) {
            if (currentArena.getName().equals(arena)) {
                this.arenaName = currentArena.getDisplayName();
                return this.arena = currentArena;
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
