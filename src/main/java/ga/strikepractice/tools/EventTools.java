package ga.strikepractice.tools;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;

import java.util.function.Function;

public class EventTools {
    public static Player getDamageCauser(EntityDamageEvent event) {
        return event.getDamageSource().getCausingEntity() instanceof Player
                ? (Player) event.getDamageSource().getCausingEntity() : null;
    }

    public static Location getDamageLocation(EntityDamageEvent event) {
        return event.getDamageSource().getDamageLocation();
    }

    public static class ExperienceOrbPickupListener implements Listener {
        private final Function<EventTools.ExperienceOrbPickupListener.EventInfo, Boolean> handler;

        public ExperienceOrbPickupListener(
                Function<EventTools.ExperienceOrbPickupListener.EventInfo, Boolean> handler) {
            this.handler = handler;
        }

        @EventHandler(ignoreCancelled = true)
        public void onExperiencePickup(PlayerPickupExperienceEvent event) {
            Player player = event.getPlayer();
            EventTools.ExperienceOrbPickupListener.EventInfo eventInfo =
                    new EventTools.ExperienceOrbPickupListener.EventInfo(player);
            if (this.handler.apply(eventInfo)) {
                event.setCancelled(true);
            }
        }

        public static class EventInfo {
            private final Player player;

            public EventInfo(Player player) {
                this.player = player;
            }

            public Player player() {
                return this.player;
            }
        }
    }

    public static class HandSwapListener implements Listener {
        private final Function<EventTools.HandSwapListener.EventInfo, Boolean> handler;

        public HandSwapListener(Function<EventTools.HandSwapListener.EventInfo, Boolean> handler) {
            this.handler = handler;
        }

        @EventHandler(ignoreCancelled = true)
        public void onSwapHandItems(PlayerSwapHandItemsEvent event) {
            Player player = event.getPlayer();
            EventTools.HandSwapListener.EventInfo eventInfo = new EventTools.HandSwapListener.EventInfo(
                    player, event.getMainHandItem(), event.getOffHandItem());
            if (this.handler.apply(eventInfo)) {
                event.setCancelled(true);
            }
        }

        public static class EventInfo {
            private final Player player;
            private final ItemStack mainHandItem;
            private final ItemStack offHandItem;

            public EventInfo(Player player, ItemStack mainHandItem, ItemStack offHandItem) {
                this.player = player;
                this.mainHandItem = mainHandItem;
                this.offHandItem = offHandItem;
            }

            public Player player() {
                return this.player;
            }

            public ItemStack mainHandItem() {
                return this.mainHandItem;
            }

            public ItemStack offHandItem() {
                return this.offHandItem;
            }
        }
    }
}
