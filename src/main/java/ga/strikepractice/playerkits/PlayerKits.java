package ga.strikepractice.playerkits;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.data.flatfile.PlayerDataFile;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@APIClass
public class PlayerKits {
    private List<BattleKit> editedKits = new ArrayList<>();
    private BattleKit customKit;
    private UUID player;

    public PlayerKits(UUID player) {
        this.player = player;
    }

    public BattleKit getEditedKit(BattleKit kit, boolean editedOnly) {
        for (BattleKit currentKit : this.editedKits) {
            if (kit.getName().equals(currentKit.getName())) {
                return currentKit;
            }
        }
        return editedOnly ? null : kit;
    }

    public BattleKit getEditedKit(String kitName) {
        for (BattleKit kit : this.editedKits) {
            if (kitName.equals(kit.getName())) {
                return kit;
            }
        }
        return null;
    }

    public BattleKit[] getEditedKitByFancyName(String fancyName) {
        return this.editedKits.stream().filter(kit -> fancyName.equals(kit.getFancyName()))
                .toArray(BattleKit[]::new);
    }

    public void savePlayerKitsToFile() {
        StrikePractice plugin = StrikePractice.getInstance();
        PlayerDataFile playerDataFile = new PlayerDataFile(plugin, this.player);
        YamlConfiguration config = playerDataFile.getConfig();
        BattleKit customKit = this.getCustomKit();
        if (customKit != null) {
            config.set("custom-kit", customKit);
        }
        config.set("kits", this.editedKits);
        playerDataFile.save();
    }

    public boolean removeEditedKitIndex(String name) {
        return this.editedKits.removeIf(kit -> kit.getName().equals(name));
    }

    public boolean removeEditedKits(String name) {
        boolean removed = false;
        ArrayList<BattleKit> removedKits = new ArrayList<>();
        for (BattleKit kit : this.editedKits) {
            String displayName = kit.getName();
            if (displayName.startsWith(name + "-") || displayName.equals(name)) {
                removedKits.add(kit);
                removed = true;
            }
        }
        this.editedKits.removeAll(removedKits);
        return removed;
    }

    public List<BattleKit> getEditedKits() {
        return this.editedKits;
    }

    public void setEditedKits(List<BattleKit> editedKits) {
        this.editedKits = editedKits;
    }

    public BattleKit getCustomKit() {
        return this.customKit;
    }

    public void setCustomKit(BattleKit customKit) {
        this.customKit = customKit;
    }

    public UUID getPlayer() {
        return this.player;
    }

    public void setPlayer(UUID player) {
        this.player = player;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other != null && this.getClass() == other.getClass())) {
            return false;
        }

        PlayerKits playerKits = (PlayerKits) other;
        return this.editedKits.equals(playerKits.editedKits) && this.customKit.equals(playerKits.customKit)
                && this.player.equals(playerKits.player);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.editedKits, this.customKit, this.player);
    }
}
