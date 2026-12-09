package ga.strikepractice.fights.savedfights;

import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.FightStatistics;

import org.bukkit.Bukkit;

import java.io.Serializable;
import java.util.UUID;

@APIClass
public final class SavedPlayer implements Serializable {

    public static final SavedPlayer.Companion Companion = new SavedPlayer.Companion();

    @SerializedName("name")
    private final String name;

    @SerializedName("uuid")
    private final UUID uuid;

    @SerializedName("fightInventory")
    private final FightInventory fightInventory;

    @SerializedName("fightStatistics")
    private final FightStatistics fightStatistics;

    @SerializedName("oldElo")
    private final int oldElo;

    @SerializedName("newElo")
    private final int newElo;

    @SerializedName("jsonVersion")
    private final int jsonVersion;

    @SerializedName("pluginVersion")
    private final String pluginVersion;

    @SerializedName("serverVersion")
    private final String serverVersion;

    public SavedPlayer(
            String var1, UUID var2, FightInventory var3, FightStatistics var4, int var5, int var6) {
        this.name = var1;
        this.uuid = var2;
        this.fightInventory = var3;
        this.fightStatistics = var4;
        this.oldElo = var5;
        this.newElo = var6;
        this.jsonVersion = 1;
        String var10001 = StrikePractice.getInstance().getDescription().getVersion();
        this.pluginVersion = var10001;
        var10001 = Bukkit.getVersion();
        this.serverVersion = var10001;
    }

    public final String getName() {
        return this.name;
    }

    public final UUID getUuid() {
        return this.uuid;
    }

    public final FightInventory getFightInventory() {
        return this.fightInventory;
    }

    public final FightStatistics getFightStatistics() {
        return this.fightStatistics;
    }

    public final int getOldElo() {
        return this.oldElo;
    }

    public final int getNewElo() {
        return this.newElo;
    }

    public final int getJsonVersion() {
        return this.jsonVersion;
    }

    public final String getPluginVersion() {
        return this.pluginVersion;
    }

    public final String getServerVersion() {
        return this.serverVersion;
    }

    public final String toJson() {
        return SavedFightKt.createGson().toJson(this);
    }

    @Override
    public String toString() {
        String var10000 = this.toJson();
        return var10000;
    }

    public static final SavedPlayer fromJson(String var0) {
        return Companion.fromJson(var0);
    }

    public static final class Companion {

        private Companion() {}

        public final SavedPlayer fromJson(String var1) {
            return (SavedPlayer) SavedFightKt.createGson().fromJson(var1, SavedPlayer.class);
        }
    }
}
