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
        if (StrikePractice.getInstance().isMySQL) {
            String var1 =
                    this.kit
                            + ":elo="
                            + this.elo
                            + ":horse="
                            + this.horse
                            + ":onlyBow="
                            + this.onlyBow
                            + ":combo="
                            + this.combo
                            + ":build="
                            + this.build;
            StringBuilder var2 = new StringBuilder();
            String var3 = "";
            for (Entry var5 : this.losers.entrySet()) {
                var2.append(var3);
                var2.append(var5.getKey()).append(":").append((String) var5.getValue());
                var3 = ", ";
            }
            StringBuilder var18 = new StringBuilder();
            var3 = "";
            for (Entry var6 : this.winners.entrySet()) {
                var18.append(var3);
                var18.append(var6.getKey()).append(":").append((String) var6.getValue());
                var3 = ", ";
            }
            String var20 = this.losersOldElo.toString().replace("[", "").replace("]", "");
            String var21 = this.winnersOldElo.toString().replace("[", "").replace("]", "");
            String var7 = this.losersNewElo.toString().replace("[", "").replace("]", "");
            String var8 = this.winnersNewElo.toString().replace("[", "").replace("]", "");
            String var9 = this.hits.toString().replace("[", "").replace("]", "");
            String var10 = this.longestCombo.toString().replace("[", "").replace("]", "");
            String var11 = this.potionsThrown.toString().replace("[", "").replace("]", "");
            String var12 = this.potionsMissed.toString().replace("[", "").replace("]", "");
            String var13 = this.potionAccuracy.toString().replace("[", "").replace("]", "");
            ArrayList var14 = new ArrayList();
            for (FightInventory var16 : this.winnersInventories) {
                var14.add(var16.toString());
            }
            for (FightInventory var24 : this.losersInventories) {
                var14.add(var24.toString());
            }
            String var23 = var14.toString().replace("[", "").replace("]", "").replace(",", ";");
            String var25 =
                    this.playbackUUID == null ? "not recorded" : this.playbackUUID.toString();
            StrikePractice.getInstance()
                    .getDatabaseManager()
                    .executeQueryAsync(
                            "INSERT INTO fights (playback, winners, losers, kit_info, arena, started, ended, winners_old_elos, losers_old_elos, winners_new_elos, losers_new_elos, inventories, hits, longest_combo, potions_thrown, potions_missed, potion_accuracy) VALUES(?, ?, ?, ?, ?, ?, ?, ?,?, ?, ?, ?, ?,?, ?, ?, ?)",
                            var25,
                            var18.toString(),
                            var2.toString(),
                            var1,
                            this.arena,
                            this.started,
                            this.ended,
                            var21,
                            var20,
                            var8,
                            var7,
                            var23,
                            var9,
                            var10,
                            var11,
                            var12,
                            var13);
        }
    }

    @Deprecated
    public static LegacySavedFight fromColumns(
            String var0,
            String var1,
            String var2,
            String var3,
            long var4,
            long var6,
            String var8,
            String var9,
            String var10,
            String var11,
            String var12,
            String var13,
            String var14,
            String var15,
            String var16,
            String var17) {
        LegacySavedFight var18 = new LegacySavedFight();
        String[] var19 =
                var2.replace("elo=", "")
                        .replace("horse=", "")
                        .replace("onlyBow=", "")
                        .replace("combo=", "")
                        .replace("build=", "")
                        .split(":");
        var18.setKit(var19[0]);
        var18.setElo(Boolean.parseBoolean(var19[1]));
        var18.setHorse(Boolean.parseBoolean(var19[2]));
        var18.setOnlyBow(Boolean.parseBoolean(var19[3]));
        var18.setCombo(Boolean.parseBoolean(var19[4]));
        var18.setCombo(Boolean.parseBoolean(var19[5]));
        var18.setArena(var3);
        var18.started = var4;
        var18.ended = var6;
        for (String var23 : var1.split(", ")) {
            String[] var24 = var23.split(":");
            var18.getLosers().put(UUID.fromString(var24[0]), var24[1]);
        }
        for (String var50 : var0.split(", ")) {
            String[] var61 = var50.split(":");
            var18.getWinners().put(UUID.fromString(var61[0]), var61[1]);
        }
        for (String var51 : var9.split(", ")) {
            var18.getLosersOldElo().add(Integer.parseInt(var51));
        }
        for (String var52 : var8.split(", ")) {
            var18.getWinnersOldElo().add(Integer.parseInt(var52));
        }
        for (String var53 : var11.split(", ")) {
            var18.getLosersNewElo().add(Integer.parseInt(var53));
        }
        for (String var54 : var10.split(", ")) {
            var18.getWinnersNewElo().add(Integer.parseInt(var54));
        }
        String var32 = var18.getLosers().values().iterator().next() + ":";
        boolean var38 = false;
        for (String var25 : var12.split(var32)) {
            if (var38) {
                var25 = var32 + var25;
            } else {
                var38 = true;
            }
            FightInventory var26 = FightInventory.fromLegacyString(var25);
            if (var18.getWinnersInventories().isEmpty()) {
                var18.getWinnersInventories().add(var26);
            } else {
                var18.getLosersInventories().add(var26);
            }
        }
        for (String var68 : var13.split(", ")) {
            var18.getHits().add(Integer.parseInt(var68));
        }
        for (String var69 : var14.split(", ")) {
            var18.getLongestCombo().add(Integer.parseInt(var69));
        }
        for (String var70 : var15.split(", ")) {
            var18.getPotionsThrown().add(Integer.parseInt(var70));
        }
        for (String var71 : var16.split(", ")) {
            var18.getPotionsMissed().add(Integer.parseInt(var71));
        }
        for (String var72 : var17.split(", ")) {
            var18.getPotionAccuracy().add(Integer.parseInt(var72));
        }
        return var18;
    }

    public static LegacySavedFight fromArray(String[] var0, UUID var1) {
        String var2 = var0[0];
        String var3 = var0[1];
        String var4 = var0[2];
        String var5 = var0[3];
        String var6 = var0[4];
        String var7 = var0[5];
        String var8 = var0[6];
        String var9 = var0[7];
        String var10 = var0[8];
        String var11 = var0[9];
        String var12 = var0[10];
        String var13 = var0[11];
        String var14 = var0[12];
        String var15 = var0[13];
        String var16 = var0[14];
        String var17 = var0[15];
        LegacySavedFight var18 =
                fromColumns(
                        var2,
                        var3,
                        var4,
                        var5,
                        Long.parseLong(var6),
                        Long.parseLong(var7),
                        var8,
                        var9,
                        var10,
                        var11,
                        var12,
                        var13,
                        var14,
                        var15,
                        var16,
                        var17);
        var18.setPlaybackUUID(var1);
        return var18;
    }

    public SavedFight toSavedFight() {
        StrikePractice var1 = StrikePractice.getInstance();
        Optional var2 =
                var1.getArenasManager().getArenas().stream()
                        .filter(var1x -> var1x.getName().equals(this.arena))
                        .findFirst();
        Optional var3 =
                var1.kits.stream().filter(var1x -> var1x.getName().equals(this.kit)).findFirst();
        ArrayList var4 = new ArrayList(1);
        UUID var5 = this.losers.keySet().stream().findAny().get();
        var4.add(
                new SavedPlayer(
                        this.losers.values().stream()
                                .filter(Objects::nonNull)
                                .findAny()
                                .orElse("unknown"),
                        var5,
                        this.losersInventories.get(0),
                        this.fightStatistics.get(var5),
                        this.losersOldElo.isEmpty() ? 0 : this.losersOldElo.get(0),
                        this.losersNewElo.isEmpty() ? 0 : this.losersNewElo.get(0)));
        ArrayList var6 = new ArrayList(1);
        UUID var7 = this.winners.keySet().stream().findAny().get();
        var6.add(
                new SavedPlayer(
                        this.winners.values().stream()
                                .filter(Objects::nonNull)
                                .findAny()
                                .orElse("unknown"),
                        var7,
                        this.winnersInventories.get(0),
                        this.fightStatistics.get(var7),
                        this.winnersOldElo.isEmpty() ? 0 : this.winnersOldElo.get(0),
                        this.winnersNewElo.isEmpty() ? 0 : this.winnersNewElo.get(0)));
        SavedFight var8 =
                new SavedFight(
                        this.playbackUUID,
                        (Arena) var2.orElseGet(() -> new DefaultArena(this.arena)),
                        (BattleKit) var3.orElseGet(() -> new DefaultBattleKit(this.arena)),
                        this.ended,
                        this.started,
                        null,
                        var4,
                        var6);
        SPDebugger.debug("Converted to new format: " + var8);
        return var8;
    }

    public UUID getPlaybackUUID() {
        return this.playbackUUID;
    }

    public void setPlaybackUUID(UUID var1) {
        this.playbackUUID = var1;
    }

    public boolean isElo() {
        return this.elo;
    }

    public void setElo(boolean var1) {
        this.elo = var1;
    }

    public boolean isHorse() {
        return this.horse;
    }

    public void setHorse(boolean var1) {
        this.horse = var1;
    }

    public boolean isOnlyBow() {
        return this.onlyBow;
    }

    public void setOnlyBow(boolean var1) {
        this.onlyBow = var1;
    }

    public boolean isCombo() {
        return this.combo;
    }

    public void setCombo(boolean var1) {
        this.combo = var1;
    }

    public String getArena() {
        return this.arena;
    }

    public void setArena(String var1) {
        this.arena = var1;
    }

    public String getKit() {
        return this.kit;
    }

    public boolean isBuild() {
        return this.build;
    }

    public void setBuild(boolean var1) {
        this.build = var1;
    }

    public void setKit(String var1) {
        this.kit = var1;
    }

    public Map<UUID, String> getWinners() {
        return this.winners;
    }

    public void setWinners(Map<UUID, String> var1) {
        this.winners = var1;
    }

    public List<Integer> getWinnersOldElo() {
        return this.winnersOldElo;
    }

    public void setWinnersOldElo(List<Integer> var1) {
        this.winnersOldElo = var1;
    }

    public List<Integer> getWinnersNewElo() {
        return this.winnersNewElo;
    }

    public void setWinnersNewElo(List<Integer> var1) {
        this.winnersNewElo = var1;
    }

    public List<Integer> getLosersOldElo() {
        return this.losersOldElo;
    }

    public void setLosersOldElo(List<Integer> var1) {
        this.losersOldElo = var1;
    }

    public List<Integer> getLosersNewElo() {
        return this.losersNewElo;
    }

    public void setLosersNewElo(List<Integer> var1) {
        this.losersNewElo = var1;
    }

    public Map<UUID, String> getLosers() {
        return this.losers;
    }

    public long getEnded() {
        return this.ended;
    }

    public void setEnded(long var1) {
        this.ended = var1;
    }

    public long getStarted() {
        return this.started;
    }

    public void setStarted(long var1) {
        this.started = var1;
    }

    public void setLosers(Map<UUID, String> var1) {
        this.losers = var1;
    }

    public List<FightInventory> getWinnersInventories() {
        return this.winnersInventories;
    }

    public void setWinnersInventories(List<FightInventory> var1) {
        this.winnersInventories = var1;
    }

    public List<FightInventory> getLosersInventories() {
        return this.losersInventories;
    }

    public void setLosersInventories(List<FightInventory> var1) {
        this.losersInventories = var1;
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
        return "LegacySavedFight{playbackUUID="
                + this.playbackUUID
                + ", arena='"
                + this.arena
                + 39
                + ", kit='"
                + this.kit
                + 39
                + ", winnersOldElo="
                + this.winnersOldElo
                + ", winnersNewElo="
                + this.winnersNewElo
                + ", losersOldElo="
                + this.losersOldElo
                + ", losersNewElo="
                + this.losersNewElo
                + ", hits="
                + this.hits
                + ", longestCombo="
                + this.longestCombo
                + ", potionsThrown="
                + this.potionsThrown
                + ", potionsMissed="
                + this.potionsMissed
                + ", potionAccuracy="
                + this.potionAccuracy
                + ", winners="
                + this.winners
                + ", losers="
                + this.losers
                + ", winnersInventories="
                + this.winnersInventories
                + ", losersInventories="
                + this.losersInventories
                + ", elo="
                + this.elo
                + ", horse="
                + this.horse
                + ", onlyBow="
                + this.onlyBow
                + ", combo="
                + this.combo
                + ", build="
                + this.build
                + ", ended="
                + this.ended
                + ", started="
                + this.started
                + ", fightStatistics="
                + this.fightStatistics
                + 125;
    }
}
