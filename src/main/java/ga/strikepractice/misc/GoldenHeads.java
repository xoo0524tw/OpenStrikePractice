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

    public GoldenHeads(StrikePractice var1) {
        this.plugin = var1;
        this.goldenHeadEffects = new ArrayList<>();
        List var2 = this.plugin.getConfiguration().getList("golden-head-effects");
        if (var2.isEmpty()) {
            this.goldenHeadEffects.add(new PotionEffect(PotionEffectType.ABSORPTION, 1800, 0));
            this.goldenHeadEffects.add(new PotionEffect(PotionEffectType.REGENERATION, 180, 1));
            this.plugin.getConfiguration().set("golden-head-effects", this.goldenHeadEffects);
            this.plugin.saveConfig();
        } else {
            for (Object var4 : var2) {
                if (var4 instanceof PotionEffect) {
                    this.goldenHeadEffects.add((PotionEffect) var4);
                }
            }
        }
    }

    @EventHandler
    public final void onConsume(PlayerItemConsumeEvent e) {
        Player var2 = e.getPlayer();
        ItemStack var10000 = e.getItem();
        if ((var10000 != null ? var10000.getType() : null) == Material.GOLDEN_APPLE) {
            SPDebugger.Companion var3 = SPDebugger.Companion;
            SPDebugger.debug("apple eat detected: " + var2.getName());
            Boolean var25 =
                    this.plugin.getConfiguration().getBoolean("bridges-instant-golden-apples");
            if (var25) {
                BattleKit var10 = BattleKit.getCurrentKit((Metadatable) var2);
                if (var10 != null ? var10.isBridges() : false) {
                    SPDebugger.debug(var2.getName() + " ate a \"the bridges\" apple");
                    var2.setHealth(var2.getMaxHealth());
                    return;
                }
            }
            boolean var31;
            label59:
            {
                var10000 = e.getItem();
                if (var10000 != null) {
                    ItemMeta var27 = var10000.getItemMeta();
                    if (var27 != null) {
                        String var28 = var27.getDisplayName();
                        if (var28 != null) {
                            String var29 = var28.toLowerCase();
                            if (var29 != null) {
                                String var30 = StringsKt.replace(var29, " ", "", false);
                                if (var30 != null) {
                                    var31 = StringsKt.contains(var30, "goldenhead", false);
                                    break label59;
                                }
                            }
                        }
                    }
                }
                var31 = false;
            }
            if (var31) {
                SPDebugger.debug(
                        var2.getName()
                                + " ate a \"golden head\" apple. Adding/overriding effects: "
                                + this.goldenHeadEffects);
                for (PotionEffect var14 : this.goldenHeadEffects) {
                    var2.addPotionEffect(var14, true);
                }
            }
        }
    }

    public static final ItemStack goldenHeadItem() {
        return Companion.createGoldenHead();
    }

    public static final class Companion {

        private Companion() {}

        public final ItemStack createGoldenHead() {
            return ItemStackUtil.createItem(
                    Material.GOLDEN_APPLE, ChatColor.GOLD.toString() + "Golden Head");
        }
    }
}
