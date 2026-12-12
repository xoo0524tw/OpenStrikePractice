package ga.strikepractice.arena;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;

import org.bukkit.Location;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

@APIClass
public interface Arena extends ConfigurationSerializable {
    void saveForStrikePractice();

    boolean removeFromStrikePractice();

    boolean canRollback();

    void rollbackArena(Fight fight);

    void quickRollback();

    void setUsing(boolean using, Fight fight);

    boolean isUsing();

    boolean isEnabled();

    boolean isBuild();

    boolean isFFA();

    boolean isEventArena();

    void setFFA(boolean ffa);

    boolean needsRollback();

    void setBuild(boolean build);

    Location getLoc1();

    Location getLoc2();

    Location getCenter();

    boolean hasWall();

    List<String> getKits();

    void setUsing(boolean using);

    void setEnabled(boolean enabled);

    void setKits(List<String> kitNames);

    String getName();

    boolean isCopy();

    Arena getParent();

    String getOriginalName();

    String getDisplayName();

    void setDisplayName(String displayName);

    void setLoc1(Location location);

    void setLoc2(Location location);

    void setCorner1(Location location);

    void setCorner2(Location location);

    Location getCorner1();

    Location getCorner2();

    boolean hasCornersSet();

    void setCurrentFight(Fight fight);

    void setCenter(Location location);

    Fight getCurrentFight();

    int getCustomMaxChangesPerTick();

    void setCustomMaxChangesPerTick(int customMaxChangesPerTick);

    void sendPossibleWrongWorldInfo(Player player);

    void removeItems();

    ItemStack getIcon();

    void setIcon(ItemStack item);
}
