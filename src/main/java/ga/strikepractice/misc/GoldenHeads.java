package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;

import kotlin.text.StringsKt;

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

public final class GoldenHeads implements Listener {
    public static final GoldenHeads.Companion Companion = new GoldenHeads.Companion();

    private final StrikePractice plugin;
    private final List<PotionEffect> goldenHeadEffects;

    public GoldenHeads(StrikePractice plugin) {
        this.plugin = plugin;
        this.goldenHeadEffects = new ArrayList<>();
        List goldenHeadEffects = this.plugin.getConfiguration().getList("golden-head-effects");
        if (goldenHeadEffects.isEmpty()) {
            this.goldenHeadEffects.add(new PotionEffect(PotionEffectType.ABSORPTION, 1800, 0));
            this.goldenHeadEffects.add(new PotionEffect(PotionEffectType.REGENERATION, 180, 1));
            this.plugin.getConfiguration().set("golden-head-effects", this.goldenHeadEffects);
            this.plugin.saveConfig();
        } else {
            for (Object rawPotionEffect : goldenHeadEffects) {
                if (rawPotionEffect instanceof PotionEffect) {
                    this.goldenHeadEffects.add((PotionEffect) rawPotionEffect);
                }
            }
        }
    }

    @EventHandler
    public final void onConsume(PlayerItemConsumeEvent e) {
        Player player = e.getPlayer();
        ItemStack item = e.getItem();
        if ((item != null ? item.getType() : null) != Material.GOLDEN_APPLE) {
            return;
        }

        SPDebugger.Companion companion = SPDebugger.Companion;
        SPDebugger.debug("apple eat detected: " + player.getName());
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
        boolean matches;
        label59: {
            item = e.getItem();
            if (item != null) {
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    String displayName = meta.getDisplayName();
                    if (displayName != null) {
                        String lowerCase = displayName.toLowerCase();
                        if (lowerCase != null) {
                            String normalizedName = StringsKt.replace(lowerCase, " ", "", false);
                            if (normalizedName != null) {
                                matches = StringsKt.contains(normalizedName, "goldenhead", false);
                                break label59;
                            }
                        }
                    }
                }
            }
            matches = false;
        }
        if (!matches) {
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
