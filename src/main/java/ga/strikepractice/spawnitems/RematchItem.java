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

    public RematchItem(StrikePractice var1) {
        this.removeAfterMs = var1.getConfiguration().getLong("rematch-item.remove-after");
        this.itemTemplate =
                (ItemStack) var1.getConfiguration().getAs("rematch-item.item", ItemStack.class);
        if (!this.itemTemplate.getItemMeta().hasDisplayName()) {
            ItemMeta var2 = this.itemTemplate.getItemMeta();
            var2.setDisplayName(ChatColor.GOLD + "Rematch <opponent>");
            this.itemTemplate.setItemMeta(var2);
        }
        this.slot = var1.getConfiguration().getInt("rematch-item.slot");
        if (this.slot > 8) {
            this.slot = 8;
        } else if (this.slot < 0) {
            this.slot = 0;
        }
    }

    private void setLastOpponent(Player var1, Player var2) {
        if (var1 != null && var2 != null) {
            this.rematchTimestamps.put(var1.getUniqueId(), System.currentTimeMillis());
            this.lastOpponents.put(var1.getUniqueId(), var2.getUniqueId());
        }
    }

    public void clearRematch(UUID var1) {
        this.rematchTimestamps.remove(var1);
        this.lastOpponents.remove(var1);
    }

    public ItemStack createRematchItem(Player var1) {
        UUID var2 = this.getLastOpponent(var1);
        if (var2 != null) {
            Player var3 = Bukkit.getPlayer(var2);
            if (var3 != null) {
                ItemStack var4 = this.itemTemplate.clone();
                ItemMeta var5 = var4.getItemMeta();
                var5.setDisplayName(var5.getDisplayName().replace("<opponent>", var3.getName()));
                var4.setItemMeta(var5);
                return var4;
            }
        }
        return null;
    }

    @EventHandler
    public void onDuelEnd(DuelEndEvent var1) {
        if (BracketsCommand.brackets == null
                || BracketsCommand.brackets.getCurrentDuel() != var1.getFight()) {
            if (SumoCommand.sumo == null || SumoCommand.sumo.getCurrentDuel() != var1.getFight()) {
                this.setLastOpponent(var1.getLoser(), var1.getWinner());
                this.setLastOpponent(var1.getWinner(), var1.getLoser());
            }
        }
    }

    @EventHandler
    public void onPartyVsPartyEnd(PartyVsPartyEndEvent var1) {
        if (var1.getLoser() != null && var1.getWinner() != null) {
            Player var2 = PlayerUtil.getPlayer(var1.getLoser().getOwner());
            Player var3 = PlayerUtil.getPlayer(var1.getWinner().getOwner());
            this.setLastOpponent(var3, var2);
            this.setLastOpponent(var2, var3);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent var1) {
        this.clearRematch(var1.getPlayer().getUniqueId());
    }

    public long getRematchTimestamp(Player var1) {
        return this.rematchTimestamps.getOrDefault(var1.getUniqueId(), 0L);
    }

    public UUID getLastOpponent(Player var1) {
        return this.lastOpponents.get(var1.getUniqueId());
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
