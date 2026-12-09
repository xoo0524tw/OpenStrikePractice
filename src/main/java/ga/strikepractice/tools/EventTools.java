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
    public static Player getDamageCauser(EntityDamageEvent var0) {
        return var0.getDamageSource().getCausingEntity() instanceof Player
                ? (Player) var0.getDamageSource().getCausingEntity()
                : null;
    }

    public static Location getDamageLocation(EntityDamageEvent var0) {
        return var0.getDamageSource().getDamageLocation();
    }

    public static class ExperienceOrbPickupListener implements Listener {
        private final Function<EventTools.ExperienceOrbPickupListener.EventInfo, Boolean> handler;

        public ExperienceOrbPickupListener(
                Function<EventTools.ExperienceOrbPickupListener.EventInfo, Boolean> var1) {
            this.handler = var1;
        }

        @EventHandler(ignoreCancelled = true)
        public void onExperiencePickup(PlayerPickupExperienceEvent var1) {
            Player var2 = var1.getPlayer();
            EventTools.ExperienceOrbPickupListener.EventInfo var3 =
                    new EventTools.ExperienceOrbPickupListener.EventInfo(var2);
            if (this.handler.apply(var3)) {
                var1.setCancelled(true);
            }
        }

        public static class EventInfo {
            private final Player player;

            public EventInfo(Player var1) {
                this.player = var1;
            }

            public Player player() {
                return this.player;
            }
        }
    }

    public static class HandSwapListener implements Listener {
        private final Function<EventTools.HandSwapListener.EventInfo, Boolean> handler;

        public HandSwapListener(Function<EventTools.HandSwapListener.EventInfo, Boolean> var1) {
            this.handler = var1;
        }

        @EventHandler(ignoreCancelled = true)
        public void onSwapHandItems(PlayerSwapHandItemsEvent var1) {
            Player var2 = var1.getPlayer();
            EventTools.HandSwapListener.EventInfo var3 =
                    new EventTools.HandSwapListener.EventInfo(
                            var2, var1.getMainHandItem(), var1.getOffHandItem());
            if (this.handler.apply(var3)) {
                var1.setCancelled(true);
            }
        }

        public static class EventInfo {
            private final Player player;
            private final ItemStack mainHandItem;
            private final ItemStack offHandItem;

            public EventInfo(Player var1, ItemStack var2, ItemStack var3) {
                this.player = var1;
                this.mainHandItem = var2;
                this.offHandItem = var3;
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
