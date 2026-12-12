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
    public DuelAction(Player challenger, Player opponent, BattleKit kit, Arena arena,
            int bestOf, ClickType... clickTypes) {
        super(() -> {
            StrikePractice plugin = StrikePractice.getInstance();
            Arena otherArena = arena;
            if (otherArena == null) {
                otherArena = plugin.getArenasManager().getRandomArenaForKit(challenger, kit);
            }
            long requestCooldown = plugin.getConfiguration().getLong("request-cooldown");
            if (challenger.hasMetadata("StrikePracticeDuelCooldown")) {
                MetadataValue metadataValue = plugin.getMetadata(challenger, "StrikePracticeDuelCooldown");
                if (metadataValue != null && metadataValue.value() != null
                        && metadataValue.asLong() + requestCooldown > System.currentTimeMillis()) {
                    plugin.sendMessage(challenger, "cooldown-message", MapUtil.mapOf("<time>", (int)
                            ((metadataValue.asLong() + requestCooldown - System.currentTimeMillis()) / 1000L)));
                    return;
                }
            }
            challenger.setMetadata("StrikePracticeDuelCooldown",
                    new FixedMetadataValue(plugin, System.currentTimeMillis()));
            int effectiveBestOf = bestOf == 0 ? kit.getBestOf() : bestOf;
            StrikePractice.getAPI().sendDuelRequest(challenger, opponent, kit, otherArena, effectiveBestOf, false);
        },
        clickTypes);
    }
}
