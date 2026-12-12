package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.lang.reflect.Method;

public class SoupListener implements Listener {
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!(event.getItem() != null && event.getItem().getType() == Material.MUSHROOM_SOUP
                && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK
                || this.secondHand(event)))) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        Player targetPlayer = event.getPlayer();
        if (targetPlayer.getHealth() < targetPlayer.getMaxHealth() - 7.0) {
            targetPlayer.setHealth(targetPlayer.getHealth() + 7.0);
            this.replaceSoupWithBowl(event);
        } else if (targetPlayer.getHealth() < targetPlayer.getMaxHealth()) {
            targetPlayer.setHealth(targetPlayer.getMaxHealth());
            this.replaceSoupWithBowl(event);
        } else if (player.getFoodLevel() < 13) {
            player.setFoodLevel(player.getFoodLevel() + 7);
            this.replaceSoupWithBowl(event);
            if (player.getSaturation() < 13.0F) {
                player.setSaturation(player.getSaturation() + 7.0F);
            } else {
                player.setSaturation(20.0F);
            }
        } else if (player.getFoodLevel() < 20) {
            player.setFoodLevel(20);
            this.replaceSoupWithBowl(event);
            if (player.getSaturation() < 13.0F) {
                player.setSaturation(player.getSaturation() + 7.0F);
            } else {
                player.setSaturation(20.0F);
            }
        }
    }

    private void replaceSoupWithBowl(PlayerInteractEvent event) {
        event.getItem().setType(Material.BOWL);
        event.getPlayer().updateInventory();
    }

    private boolean secondHand(PlayerInteractEvent event) {
        if (StrikePractice.getInstance().getNMSProvider().isOver188 && (event.getAction() == Action.LEFT_CLICK_AIR
                || event.getAction() == Action.LEFT_CLICK_BLOCK)) {
            try {
                Method method = event.getClass().getMethod("getHand");
                Object offHand = method.invoke(event);
                return offHand.toString().equals("OFF_HAND");
            } catch (Exception ignored) {
            }
        }
        return false;
    }
}
