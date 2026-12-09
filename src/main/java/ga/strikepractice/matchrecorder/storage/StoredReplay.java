package ga.strikepractice.matchrecorder.storage;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.RecordedMatchesManager;

import org.bukkit.configuration.file.YamlConfiguration;

public interface StoredReplay {

    YamlConfiguration getConfig();

    void save();

    void reload();

    static StoredReplay create(RecordedMatch var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        Arena var2 = var0.getArena();
        String var3 = var2.getName().contains(":") ? var2.getName().split(":")[1] : var2.getName();
        String var4 =
                String.join(", ", var0.getPlayers().values())
                        + " on "
                        + var3
                        + " - "
                        + var0.getUUID();
        return RecordedMatchesManager.isDatabaseStorage()
                ? new DatabaseStoredReplay(var1, var4, var0.getUUID())
                : new FileStoredReplay(var1, var4);
    }
}
