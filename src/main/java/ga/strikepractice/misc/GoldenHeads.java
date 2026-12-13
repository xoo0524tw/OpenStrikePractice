package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.Metadatable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

import static kotlin.jvm.internal.Intrinsics.checkNotNullParameter;

public final class GoldenHeads implements Listener {
    public static final GoldenHeads.Companion Companion = new GoldenHeads.Companion();

    private final StrikePractice plugin;
    private final List<PotionEffect> goldenHeadEffects;

    public GoldenHeads(StrikePractice plugin) {
        checkNotNullParameter(plugin, "plugin");
        this.plugin = plugin;
        this.goldenHeadEffects = new ArrayList<>();
        List<?> goldenHeadEffects = this.plugin.getConfiguration().getList("golden-head-effects");
        if (goldenHeadEffects.isEmpty()) {
            this.goldenHeadEffects.add(new PotionEffect(PotionEffectType.ABSORPTION, 1800, 0));
            this.goldenHeadEffects.add(new PotionEffect(PotionEffectType.REGENERATION, 180, 1));
            this.plugin.getConfiguration().set("golden-head-effects", this.goldenHeadEffects);
            this.plugin.saveConfig();
        } else {
            for (Object effectEntry : goldenHeadEffects) {
                if (effectEntry instanceof PotionEffect) {
                    this.goldenHeadEffects.add((PotionEffect) effectEntry);
                }
            }
        }
    }

    @EventHandler
    public final void onConsume(PlayerItemConsumeEvent event) {
        checkNotNullParameter(event, "e");
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if ((item != null ? item.getType() : null) != Material.GOLDEN_APPLE) {
            return;
        }

        SPDebugger.Companion.debug("apple eat detected: " + player.getName());
        Boolean bridgesInstantGoldenApples =
                this.plugin.getConfiguration().getBoolean("bridges-instant-golden-apples");
        if (bridgesInstantGoldenApples) {
            BattleKit kit = BattleKit.getCurrentKit((Metadatable) player);
            if (kit != null ? kit.isBridges() : false) {
                SPDebugger.debug(player.getName() + " ate a \"the bridges\" apple");
                player.setHealth(player.getMaxHealth());
                return;
            }
        }
        item = event.getItem();
        ItemMeta meta = item == null ? null : item.getItemMeta();
        String displayName = meta == null ? null : meta.getDisplayName();
        if (displayName == null || !displayName.toLowerCase().replace(" ", "").contains("goldenhead")) {
            return;
        }

        SPDebugger.debug(player.getName() + " ate a \"golden head\" apple. Adding/overriding effects: "
                + this.goldenHeadEffects);
        for (PotionEffect potionEffect : this.goldenHeadEffects) {
            player.addPotionEffect(potionEffect, true);
        }
    }

    public static final ItemStack goldenHeadItem() {
        return Companion.createGoldenHead();
    }

    public static final class Companion {
        private Companion() {}

        public final ItemStack createGoldenHead() {
            return ItemStackUtil.createItem(Material.GOLDEN_APPLE, ChatColor.GOLD.toString() + "Golden Head");
        }
    }
}
