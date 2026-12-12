package ga.strikepractice.fights.savedfights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.DefaultBattleKit;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.FightStatistics;
import ga.strikepractice.utils.SPDebugger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Deprecated
public class LegacySavedFight {
    private UUID playbackUUID;
    private String arena;
    private String kit;
    private List<Integer> winnersOldElo = new ArrayList<>(1);
    private List<Integer> winnersNewElo = new ArrayList<>(1);
    private List<Integer> losersOldElo = new ArrayList<>(1);
    private List<Integer> losersNewElo = new ArrayList<>(1);
    private final List<Integer> hits = new ArrayList<>(1);
    private final List<Integer> longestCombo = new ArrayList<>(1);
    private final List<Integer> potionsThrown = new ArrayList<>(1);
    private final List<Integer> potionsMissed = new ArrayList<>(1);
    private final List<Integer> potionAccuracy = new ArrayList<>(1);
    private Map<UUID, String> winners = new HashMap<>(1);
    private Map<UUID, String> losers = new HashMap<>(1);
    private List<FightInventory> winnersInventories = new ArrayList<>(1);
    private List<FightInventory> losersInventories = new ArrayList<>(1);
    private boolean elo;
    private boolean horse;
    private boolean onlyBow;
    private boolean combo;
    private boolean build;
    private long ended;
    private long started;
    public Map<UUID, FightStatistics> fightStatistics;

    @Deprecated
    public void saveToDatabase() {
        if (!StrikePractice.getInstance().isMySQL) {
            return;
        }

        String kitColumn = this.kit + ":elo=" + this.elo + ":horse=" + this.horse
                + ":onlyBow=" + this.onlyBow + ":combo=" + this.combo + ":build=" + this.build;
        StringBuilder builder = new StringBuilder();
        String separator = "";
        for (Entry<UUID, String> entry : this.losers.entrySet()) {
            builder.append(separator);
            builder.append(entry.getKey()).append(":").append(entry.getValue());
            separator = ", ";
        }
        StringBuilder inventoryBuilder = new StringBuilder();
        separator = "";
        for (Entry<UUID, String> entry : this.winners.entrySet()) {
            inventoryBuilder.append(separator);
            inventoryBuilder.append(entry.getKey()).append(":").append(entry.getValue());
            separator = ", ";
        }
        String losersOldEloColumn = this.losersOldElo.toString().replace("[", "").replace("]", "");
        String winnersOldEloColumn = this.winnersOldElo.toString().replace("[", "").replace("]", "");
        String losersNewEloColumn = this.losersNewElo.toString().replace("[", "").replace("]", "");
        String winnersNewEloColumn = this.winnersNewElo.toString().replace("[", "").replace("]", "");
        String hitsColumn = this.hits.toString().replace("[", "").replace("]", "");
        String longestComboColumn = this.longestCombo.toString().replace("[", "").replace("]", "");
        String potionsThrownColumn = this.potionsThrown.toString().replace("[", "").replace("]", "");
        String potionsMissedColumn = this.potionsMissed.toString().replace("[", "").replace("]", "");
        String accuracyColumn = this.potionAccuracy.toString().replace("[", "").replace("]", "");
        ArrayList<String> serializedInventories = new ArrayList<>();
        for (FightInventory fightInventory : this.winnersInventories) {
            serializedInventories.add(fightInventory.toString());
        }
        for (FightInventory fightInventory : this.losersInventories) {
            serializedInventories.add(fightInventory.toString());
        }
        String inventoryColumn = serializedInventories.toString().replace("[", "").replace("]", "").replace(",", ";");
        String playbackId = this.playbackUUID == null ? "not recorded" : this.playbackUUID.toString();
        StrikePractice.getInstance().getDatabaseManager().executeQueryAsync(
                "INSERT INTO fights (playback, winners, losers, kit_info, arena, started, ended, winners_old_elos, losers_old_elos, winners_new_elos, losers_new_elos, inventories, hits, longest_combo, potions_thrown, potions_missed, potion_accuracy) VALUES(?, ?, ?, ?, ?, ?, ?, ?,?, ?, ?, ?, ?,?, ?, ?, ?)",
                playbackId, inventoryBuilder.toString(), builder.toString(),
                kitColumn, this.arena, this.started, this.ended, winnersOldEloColumn, losersOldEloColumn,
        winnersNewEloColumn, losersNewEloColumn, inventoryColumn, hitsColumn,
                longestComboColumn, potionsThrownColumn, potionsMissedColumn, accuracyColumn);
    }

    @Deprecated
    public static LegacySavedFight fromColumns(String winnersColumn, String losersColumn, String kitColumn,
            String arenaName, long startedAt, long endedAt, String winnersOldElo, String losersOldElo,
            String winnersNewElo, String losersNewElo, String inventoriesColumn, String hitsColumn,
    String longestComboColumn, String potionsThrownColumn, String potionsMissedColumn, String accuracyColumn) {
        LegacySavedFight legacySavedFight = new LegacySavedFight();
        String[] parts = kitColumn.replace("elo=", "").replace("horse=", "")
                .replace("onlyBow=", "").replace("combo=", "").replace("build=", "").split(":");
        legacySavedFight.setKit(parts[0]);
        legacySavedFight.setElo(Boolean.parseBoolean(parts[1]));
        legacySavedFight.setHorse(Boolean.parseBoolean(parts[2]));
        legacySavedFight.setOnlyBow(Boolean.parseBoolean(parts[3]));
        legacySavedFight.setCombo(Boolean.parseBoolean(parts[4]));
        legacySavedFight.setCombo(Boolean.parseBoolean(parts[5]));
        legacySavedFight.setArena(arenaName);
        legacySavedFight.started = startedAt;
        legacySavedFight.ended = endedAt;
        for (String loserEntry : losersColumn.split(", ")) {
            String[] loserFields = loserEntry.split(":");
            legacySavedFight.getLosers().put(UUID.fromString(loserFields[0]), loserFields[1]);
        }
        for (String winnerEntry : winnersColumn.split(", ")) {
            String[] winnerFields = winnerEntry.split(":");
            legacySavedFight.getWinners().put(UUID.fromString(winnerFields[0]), winnerFields[1]);
        }
        for (String oldLoserElo : losersOldElo.split(", ")) {
            legacySavedFight.getLosersOldElo().add(Integer.parseInt(oldLoserElo));
        }
        for (String oldWinnerElo : winnersOldElo.split(", ")) {
            legacySavedFight.getWinnersOldElo().add(Integer.parseInt(oldWinnerElo));
        }
        for (String newLoserElo : losersNewElo.split(", ")) {
            legacySavedFight.getLosersNewElo().add(Integer.parseInt(newLoserElo));
        }
        for (String newWinnerElo : winnersNewElo.split(", ")) {
            legacySavedFight.getWinnersNewElo().add(Integer.parseInt(newWinnerElo));
        }
        String delimiter = legacySavedFight.getLosers().values().iterator().next() + ":";
        boolean prependDelimiter = false;
        for (String encodedInventory : inventoriesColumn.split(delimiter)) {
            if (prependDelimiter) {
                encodedInventory = delimiter + encodedInventory;
            } else {
                prependDelimiter = true;
            }
            FightInventory fightInventory = FightInventory.fromLegacyString(encodedInventory);
            if (legacySavedFight.getWinnersInventories().isEmpty()) {
                legacySavedFight.getWinnersInventories().add(fightInventory);
            } else {
                legacySavedFight.getLosersInventories().add(fightInventory);
            }
        }
        for (String hitCount : hitsColumn.split(", ")) {
            legacySavedFight.getHits().add(Integer.parseInt(hitCount));
        }
        for (String combo : longestComboColumn.split(", ")) {
            legacySavedFight.getLongestCombo().add(Integer.parseInt(combo));
        }
        for (String thrown : potionsThrownColumn.split(", ")) {
            legacySavedFight.getPotionsThrown().add(Integer.parseInt(thrown));
        }
        for (String missed : potionsMissedColumn.split(", ")) {
            legacySavedFight.getPotionsMissed().add(Integer.parseInt(missed));
        }
        for (String accuracy : accuracyColumn.split(", ")) {
            legacySavedFight.getPotionAccuracy().add(Integer.parseInt(accuracy));
        }
        return legacySavedFight;
    }

    public static LegacySavedFight fromArray(String[] columns, UUID replayId) {
        String winnersColumn = columns[0];
        String losersColumn = columns[1];
        String kitColumn = columns[2];
        String arenaName = columns[3];
        String startTime = columns[4];
        String endTime = columns[5];
        String winnersOldElo = columns[6];
        String losersOldElo = columns[7];
        String winnersNewElo = columns[8];
        String losersNewElo = columns[9];
        String inventoriesColumn = columns[10];
        String hitsColumn = columns[11];
        String longestComboColumn = columns[12];
        String potionsThrownColumn = columns[13];
        String potionsMissedColumn = columns[14];
        String accuracyColumn = columns[15];
        LegacySavedFight legacySavedFight = fromColumns(winnersColumn, losersColumn,
                kitColumn, arenaName, Long.parseLong(startTime), Long.parseLong(endTime),
                winnersOldElo, losersOldElo, winnersNewElo, losersNewElo, inventoriesColumn,
        hitsColumn, longestComboColumn, potionsThrownColumn, potionsMissedColumn, accuracyColumn);
        legacySavedFight.setPlaybackUUID(replayId);
        return legacySavedFight;
    }

    public SavedFight toSavedFight() {
        StrikePractice plugin = StrikePractice.getInstance();
        Optional<Arena> matchingArena = plugin.getArenasManager().getArenas().stream()
                .filter(arena -> arena.getName().equals(this.arena)).findFirst();
        Optional<BattleKit> matchingKit = plugin.kits.stream().filter(kit -> kit.getName().equals(this.kit)).findFirst();
        ArrayList<SavedPlayer> savedLosers = new ArrayList<>(1);
        UUID loserId = this.losers.keySet().stream().findAny().get();
        savedLosers.add(new SavedPlayer(this.losers.values().stream().filter(Objects::nonNull)
                .findAny().orElse("unknown"), loserId, this.losersInventories.get(0),
                this.fightStatistics.get(loserId), this.losersOldElo.isEmpty() ? 0 : this.losersOldElo.get(0),
                this.losersNewElo.isEmpty() ? 0 : this.losersNewElo.get(0)));
        ArrayList<SavedPlayer> savedWinners = new ArrayList<>(1);
        UUID winnerId = this.winners.keySet().stream().findAny().get();
        savedWinners.add(new SavedPlayer(this.winners.values().stream().filter(Objects::nonNull)
                .findAny().orElse("unknown"), winnerId, this.winnersInventories.get(0),
                this.fightStatistics.get(winnerId), this.winnersOldElo.isEmpty() ? 0 : this.winnersOldElo.get(0),
                this.winnersNewElo.isEmpty() ? 0 : this.winnersNewElo.get(0)));
        SavedFight savedFight = new SavedFight(this.playbackUUID,
                matchingArena.orElseGet(() -> new DefaultArena(this.arena)),
                matchingKit.orElseGet(() -> new DefaultBattleKit(this.arena)),
                this.ended, this.started, null, savedLosers, savedWinners);
        SPDebugger.debug("Converted to new format: " + savedFight);
        return savedFight;
    }

    public UUID getPlaybackUUID() {
        return this.playbackUUID;
    }

    public void setPlaybackUUID(UUID playbackUUID) {
        this.playbackUUID = playbackUUID;
    }

    public boolean isElo() {
        return this.elo;
    }

    public void setElo(boolean elo) {
        this.elo = elo;
    }

    public boolean isHorse() {
        return this.horse;
    }

    public void setHorse(boolean horse) {
        this.horse = horse;
    }

    public boolean isOnlyBow() {
        return this.onlyBow;
    }

    public void setOnlyBow(boolean onlyBow) {
        this.onlyBow = onlyBow;
    }

    public boolean isCombo() {
        return this.combo;
    }

    public void setCombo(boolean combo) {
        this.combo = combo;
    }

    public String getArena() {
        return this.arena;
    }

    public void setArena(String arena) {
        this.arena = arena;
    }

    public String getKit() {
        return this.kit;
    }

    public boolean isBuild() {
        return this.build;
    }

    public void setBuild(boolean build) {
        this.build = build;
    }

    public void setKit(String kit) {
        this.kit = kit;
    }

    public Map<UUID, String> getWinners() {
        return this.winners;
    }

    public void setWinners(Map<UUID, String> winners) {
        this.winners = winners;
    }

    public List<Integer> getWinnersOldElo() {
        return this.winnersOldElo;
    }

    public void setWinnersOldElo(List<Integer> winnersOldElo) {
        this.winnersOldElo = winnersOldElo;
    }

    public List<Integer> getWinnersNewElo() {
        return this.winnersNewElo;
    }

    public void setWinnersNewElo(List<Integer> winnersNewElo) {
        this.winnersNewElo = winnersNewElo;
    }

    public List<Integer> getLosersOldElo() {
        return this.losersOldElo;
    }

    public void setLosersOldElo(List<Integer> losersOldElo) {
        this.losersOldElo = losersOldElo;
    }

    public List<Integer> getLosersNewElo() {
        return this.losersNewElo;
    }

    public void setLosersNewElo(List<Integer> losersNewElo) {
        this.losersNewElo = losersNewElo;
    }

    public Map<UUID, String> getLosers() {
        return this.losers;
    }

    public long getEnded() {
        return this.ended;
    }

    public void setEnded(long ended) {
        this.ended = ended;
    }

    public long getStarted() {
        return this.started;
    }

    public void setStarted(long started) {
        this.started = started;
    }

    public void setLosers(Map<UUID, String> losers) {
        this.losers = losers;
    }

    public List<FightInventory> getWinnersInventories() {
        return this.winnersInventories;
    }

    public void setWinnersInventories(List<FightInventory> winnersInventories) {
        this.winnersInventories = winnersInventories;
    }

    public List<FightInventory> getLosersInventories() {
        return this.losersInventories;
    }

    public void setLosersInventories(List<FightInventory> losersInventories) {
        this.losersInventories = losersInventories;
    }

    public List<Integer> getHits() {
        return this.hits;
    }

    public List<Integer> getLongestCombo() {
        return this.longestCombo;
    }

    public List<Integer> getPotionAccuracy() {
        return this.potionAccuracy;
    }

    public List<Integer> getPotionsMissed() {
        return this.potionsMissed;
    }

    public List<Integer> getPotionsThrown() {
        return this.potionsThrown;
    }

    @Override
    public String toString() {
        return "LegacySavedFight{playbackUUID=" + this.playbackUUID + ", arena='" + this.arena + '\'' + ", kit='"
                + this.kit + '\'' + ", winnersOldElo=" + this.winnersOldElo + ", winnersNewElo=" + this.winnersNewElo
                + ", losersOldElo=" + this.losersOldElo + ", losersNewElo=" + this.losersNewElo + ", hits="
                + this.hits + ", longestCombo=" + this.longestCombo + ", potionsThrown=" + this.potionsThrown
                + ", potionsMissed=" + this.potionsMissed + ", potionAccuracy=" + this.potionAccuracy + ", winners="
                + this.winners + ", losers=" + this.losers + ", winnersInventories=" + this.winnersInventories
                + ", losersInventories=" + this.losersInventories + ", elo=" + this.elo + ", horse=" + this.horse
                + ", onlyBow=" + this.onlyBow + ", combo=" + this.combo + ", build=" + this.build + ", ended="
                + this.ended + ", started=" + this.started + ", fightStatistics=" + this.fightStatistics + '}';
    }
}
