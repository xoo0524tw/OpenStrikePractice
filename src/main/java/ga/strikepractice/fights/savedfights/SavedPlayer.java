package ga.strikepractice.fights.savedfights;

import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.FightStatistics;

import org.bukkit.Bukkit;

import java.io.Serializable;
import java.util.UUID;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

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

    public SavedPlayer(String name, UUID uuid, FightInventory fightInventory,
            FightStatistics fightStatistics, int oldElo, int newElo) {
        checkNotNullParameter(name, "name");
        checkNotNullParameter(uuid, "uuid");
        checkNotNullParameter(fightInventory, "fightInventory");
        this.name = name;
        this.uuid = uuid;
        this.fightInventory = fightInventory;
        this.fightStatistics = fightStatistics;
        this.oldElo = oldElo;
        this.newElo = newElo;
        this.jsonVersion = 1;
        String pluginVersion = StrikePractice.getInstance().getDescription().getVersion();
        this.pluginVersion = pluginVersion;
        pluginVersion = Bukkit.getVersion();
        this.serverVersion = pluginVersion;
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
        String json = this.toJson();
        return json;
    }

    public static final SavedPlayer fromJson(String json) {
        return Companion.fromJson(json);
    }

    public static final class Companion {
        private Companion() {}

        public final SavedPlayer fromJson(String json) {
            return SavedFightKt.createGson().fromJson(json, SavedPlayer.class);
        }
    }
}
