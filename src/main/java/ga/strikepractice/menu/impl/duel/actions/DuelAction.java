package ga.strikepractice.menu.impl.duel.actions;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.utils.MapUtil;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

public class DuelAction extends StrikeAction {
    public DuelAction(
            Player var1, Player var2, BattleKit var3, Arena var4, int var5, ClickType... var6) {
        super(
                () -> {
                    StrikePractice var5x = StrikePractice.getInstance();
                    Arena var6x = var4;
                    if (var6x == null) {
                        var6x = var5x.getArenasManager().getRandomArenaForKit(var1, var3);
                    }
                    long var7 = var5x.getConfiguration().getLong("request-cooldown");
                    if (var1.hasMetadata("StrikePracticeDuelCooldown")) {
                        MetadataValue var9 = var5x.getMetadata(var1, "StrikePracticeDuelCooldown");
                        if (var9 != null
                                && var9.value() != null
                                && var9.asLong() + var7 > System.currentTimeMillis()) {
                            var5x.sendMessage(
                                    var1,
                                    "cooldown-message",
                                    MapUtil.mapOf(
                                            "<time>",
                                            (int)
                                                    ((var9.asLong()
                                                                    + var7
                                                                    - System.currentTimeMillis())
                                                            / 1000L)));
                            return;
                        }
                    }
                    var1.setMetadata(
                            "StrikePracticeDuelCooldown",
                            new FixedMetadataValue(var5x, System.currentTimeMillis()));
                    int var10 = var5 == 0 ? var3.getBestOf() : var5;
                    StrikePractice.getAPI().sendDuelRequest(var1, var2, var3, var6x, var10, false);
                },
                var6);
    }
}
