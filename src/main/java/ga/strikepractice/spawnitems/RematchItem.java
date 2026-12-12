package ga.strikepractice.spawnitems;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.events.DuelEndEvent;
import ga.strikepractice.events.PartyVsPartyEndEvent;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.hostedevents.sumo.SumoCommand;
import ga.strikepractice.utils.PlayerUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RematchItem implements Listener {
    private final Map<UUID, Long> rematchTimestamps = new ConcurrentHashMap<>();

    private final Map<UUID, UUID> lastOpponents = new ConcurrentHashMap<>();

    private final long removeAfterMs;
    private final ItemStack itemTemplate;
    private int slot;

    public RematchItem(StrikePractice plugin) {
        this.removeAfterMs = plugin.getConfiguration().getLong("rematch-item.remove-after");
        this.itemTemplate = (ItemStack) plugin.getConfiguration().getAs("rematch-item.item", ItemStack.class);
        if (!this.itemTemplate.getItemMeta().hasDisplayName()) {
            ItemMeta meta = this.itemTemplate.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + "Rematch <opponent>");
            this.itemTemplate.setItemMeta(meta);
        }
        this.slot = plugin.getConfiguration().getInt("rematch-item.slot");
        if (this.slot > 8) {
            this.slot = 8;
        } else if (this.slot < 0) {
            this.slot = 0;
        }
    }

    private void setLastOpponent(Player player, Player opponent) {
        if (!(player != null && opponent != null)) {
            return;
        }

        this.rematchTimestamps.put(player.getUniqueId(), System.currentTimeMillis());
        this.lastOpponents.put(player.getUniqueId(), opponent.getUniqueId());
    }

    public void clearRematch(UUID playerId) {
        this.rematchTimestamps.remove(playerId);
        this.lastOpponents.remove(playerId);
    }

    public ItemStack createRematchItem(Player player) {
        UUID lastOpponent = this.getLastOpponent(player);
        if (lastOpponent != null) {
            Player targetPlayer = Bukkit.getPlayer(lastOpponent);
            if (targetPlayer != null) {
                ItemStack item = this.itemTemplate.clone();
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(meta.getDisplayName().replace("<opponent>", targetPlayer.getName()));
                item.setItemMeta(meta);
                return item;
            }
        }
        return null;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent event) {
        if (!(BracketsCommand.brackets == null || BracketsCommand.brackets.getCurrentDuel() != event.getFight())) {
            return;
        }

        if (SumoCommand.sumo == null || SumoCommand.sumo.getCurrentDuel() != event.getFight()) {
            this.setLastOpponent(event.getLoser(), event.getWinner());
            this.setLastOpponent(event.getWinner(), event.getLoser());
        }
    }

    @EventHandler
    public void onPartyVsPartyEnd(PartyVsPartyEndEvent event) {
        if (!(event.getLoser() != null && event.getWinner() != null)) {
            return;
        }

        Player player = PlayerUtil.getPlayer(event.getLoser().getOwner());
        Player targetPlayer = PlayerUtil.getPlayer(event.getWinner().getOwner());
        this.setLastOpponent(targetPlayer, player);
        this.setLastOpponent(player, targetPlayer);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.clearRematch(event.getPlayer().getUniqueId());
    }

    public long getRematchTimestamp(Player player) {
        return this.rematchTimestamps.getOrDefault(player.getUniqueId(), 0L);
    }

    public UUID getLastOpponent(Player player) {
        return this.lastOpponents.get(player.getUniqueId());
    }

    public Map<UUID, Long> getRematchTimestamps() {
        return this.rematchTimestamps;
    }

    public long getRemoveAfterMs() {
        return this.removeAfterMs;
    }

    public int getSlot() {
        return this.slot;
    }

    public ItemStack getItemTemplate() {
        return this.itemTemplate;
    }
}
