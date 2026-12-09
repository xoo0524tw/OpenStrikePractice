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

    public PlayerKits(UUID var1) {
        this.player = var1;
    }

    public BattleKit getEditedKit(BattleKit var1, boolean var2) {
        for (BattleKit var4 : this.editedKits) {
            if (var1.getName().equals(var4.getName())) {
                return var4;
            }
        }
        return var2 ? null : var1;
    }

    public BattleKit getEditedKit(String var1) {
        for (BattleKit var3 : this.editedKits) {
            if (var1.equals(var3.getName())) {
                return var3;
            }
        }
        return null;
    }

    public BattleKit[] getEditedKitByFancyName(String var1) {
        return this.editedKits.stream()
                .filter(var1x -> var1.equals(var1x.getFancyName()))
                .toArray(BattleKit[]::new);
    }

    public void savePlayerKitsToFile() {
        StrikePractice var1 = StrikePractice.getInstance();
        PlayerDataFile var2 = new PlayerDataFile(var1, this.player);
        YamlConfiguration var3 = var2.getConfig();
        BattleKit var4 = this.getCustomKit();
        if (var4 != null) {
            var3.set("custom-kit", var4);
        }
        var3.set("kits", this.editedKits);
        var2.save();
    }

    public boolean removeEditedKitIndex(String var1) {
        return this.editedKits.removeIf(var1x -> var1x.getName().equals(var1));
    }

    public boolean removeEditedKits(String var1) {
        boolean var2 = false;
        ArrayList var3 = new ArrayList();
        for (BattleKit var5 : this.editedKits) {
            String var6 = var5.getName();
            if (var6.startsWith(var1 + "-") || var6.equals(var1)) {
                var3.add(var5);
                var2 = true;
            }
        }
        this.editedKits.removeAll(var3);
        return var2;
    }

    public List<BattleKit> getEditedKits() {
        return this.editedKits;
    }

    public void setEditedKits(List<BattleKit> var1) {
        this.editedKits = var1;
    }

    public BattleKit getCustomKit() {
        return this.customKit;
    }

    public void setCustomKit(BattleKit var1) {
        this.customKit = var1;
    }

    public UUID getPlayer() {
        return this.player;
    }

    public void setPlayer(UUID var1) {
        this.player = var1;
    }

    @Override
    public boolean equals(Object var1) {
        if (this == var1) {
            return true;
        } else if (var1 != null && this.getClass() == var1.getClass()) {
            PlayerKits var2 = (PlayerKits) var1;
            return this.editedKits.equals(var2.editedKits)
                    && this.customKit.equals(var2.customKit)
                    && this.player.equals(var2.player);
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.editedKits, this.customKit, this.player);
    }
}
