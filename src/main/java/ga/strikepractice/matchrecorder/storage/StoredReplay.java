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

    static StoredReplay create(RecordedMatch recordedMatch) {
        StrikePractice plugin = StrikePractice.getInstance();
        Arena arena = recordedMatch.getArena();
        String name = arena.getName().contains(":") ? arena.getName().split(":")[1] : arena.getName();
        String playerNames = String.join(", ", recordedMatch.getPlayers().values())
                + " on " + name + " - " + recordedMatch.getUUID();
        return RecordedMatchesManager.isDatabaseStorage()
                ? new DatabaseStoredReplay(plugin, playerNames, recordedMatch.getUUID())
                : new FileStoredReplay(plugin, playerNames);
    }
}
