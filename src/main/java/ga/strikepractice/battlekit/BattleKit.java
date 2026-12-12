package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.events.KitDeselectEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.scoreboard.HealthBar;
import ga.strikepractice.utils.Explosion;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@APIClass
public interface BattleKit extends ConfigurationSerializable {
    String CURRENT_KIT = "StrikPracticeCurrentBattleKit";

    String BATTLE_KIT_HORSE = "StrikPracticeBattleKitHorse";

    @Nullable
    static BattleKit getKit(String kitName) {
        for (BattleKit kit : StrikePractice.getInstance().kits) {
            if (kit.getName().equalsIgnoreCase(kitName)) {
                return kit;
            }
        }
        return null;
    }

    @Nullable
    static BattleKit getKit(Player player, ItemStack icon, boolean allowRanked) {
        StrikePractice plugin = StrikePractice.getInstance();
        BattleKit customKit = plugin.getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
        if (customKit != null && customKit.getIcon() != null && icon.equals(customKit.getIcon())) {
            return customKit;
        }
        for (BattleKit kit : getKits(icon)) {
            if (kit.isElo() && allowRanked || !kit.isElo()) {
                return kit;
            }
        }
        return null;
    }

    @Nullable
    static BattleKit getKit(ItemStack item) {
        for (BattleKit kit : StrikePractice.getInstance().kits) {
            if (kit.getIcon() != null && kit.getIcon().getType().equals(item.getType())
                    && kit.getIcon().getDurability() == item.getDurability()
                    && (!kit.getIcon().getItemMeta().hasDisplayName() || !item.getItemMeta().hasDisplayName()
                    || kit.getIcon().getItemMeta().getDisplayName().equals(item.getItemMeta().getDisplayName()))) {
                return kit;
            }
        }
        return null;
    }

    static List<BattleKit> getKits(ItemStack item) {
        ArrayList<BattleKit> kits = new ArrayList<>(1);
        if (!(item != null && item.getType() != null && item.hasItemMeta()
                && item.getItemMeta().hasDisplayName())) {
            return kits;
        }

        for (BattleKit kit : StrikePractice.getInstance().kits) {
            if (kit.getIcon() != null && kit.getIcon().getType() != null
                    && kit.getIcon().getItemMeta() != null && kit.getIcon().getType().equals(item.getType())
                    && kit.getIcon().getDurability() == item.getDurability()
                    && (!kit.getIcon().getItemMeta().hasDisplayName() || kit.getIcon()
                    .getItemMeta().getDisplayName().equals(item.getItemMeta().getDisplayName()))) {
                kits.add(kit);
            }
        }
        return kits;
    }

    @Nullable
    static BattleKit getCurrentKit(Metadatable metadatable) {
        MetadataValue metadataValue = StrikePractice.getInstance()
                .getMetadata(metadatable, "StrikPracticeCurrentBattleKit");
        if (metadataValue != null && metadataValue.value() != null && metadataValue.value() instanceof BattleKit) {
            return (BattleKit) metadataValue.value();
        }
        if (metadatable instanceof Player) {
            Fight fight = AbstractFight.getCurrentFight((Player) metadatable);
            if (fight != null) {
                return fight.getKit();
            }
        }
        return null;
    }

    static void deselectKit(Player player) {
        BattleKit currentKit = getCurrentKit(player);
        KitDeselectEvent event = new KitDeselectEvent(player);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        if (currentKit != null && currentKit.isHorse()) {
            for (World world : Bukkit.getWorlds()) {
                for (Horse horse : world.getEntitiesByClass(Horse.class)) {
                    if (horse.hasMetadata("StrikPracticeBattleKitHorse")) {
                        MetadataValue metadataValue =
                                StrikePractice.getInstance().getMetadata(horse, "StrikPracticeBattleKitHorse");
                        if (metadataValue != null && metadataValue.value() != null
                                && metadataValue.asString().equals(player.getName())) {
                            horse.remove();
                        }
                    }
                }
            }
        }
        StrikePractice plugin = StrikePractice.getInstance();
        player.setMaximumNoDamageTicks(BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS);
        player.removeMetadata("StrikPracticeCurrentBattleKit", plugin);
        HealthBar.removeHealthBar(player);
    }

    static BattleKit createKit(String kitName) {
        return new DefaultBattleKit(kitName);
    }

    void saveForStrikePractice();

    boolean removeFromStrikePractice();

    boolean isStrikePracticeKit();

    void giveKitMeta(Metadatable metadatable);

    void giveKit(Player player);

    @Deprecated
    HashSet<Material> getBlocks();

    Set<Material> getBlockMaterials();

    void fillEmptySlotsWithAir();

    boolean canBreakBlock(Block block);

    void setOnlyBow(boolean onlyBow);

    void setBoots(ItemStack item);

    @Deprecated
    HashSet<BattleKitType> getTypes();

    Set<BattleKitType> getKitTypes();

    void setTypes(Set<BattleKitType> battleKitTypes);

    void setChestplate(ItemStack item);

    void setHelmet(ItemStack item);

    void setLeggings(ItemStack item);

    boolean isChestAccess();

    void setChestAccess(boolean chestAccess);

    String getMergedEditor();

    void setMergedEditor(String mergedEditor);

    void setInventory(List<ItemStack> items);

    void setBestOf(int bestOf);

    int getBestOf();

    void setBlockDisappear(int blockDisappear);

    int getBlockDisappear();

    void setPearlCooldown(int pearlCooldown);

    int getPearlCooldown();

    void setNoDamage(boolean noDamage);

    boolean isNoDamage();

    void setAutoTNT(boolean autoTNT);

    boolean isAutoTNT();

    void setShootFireballs(boolean shootFireballs);

    boolean isShootFireballs();

    void setTNTJumps(boolean tntJumps);

    boolean isTNTJumps();

    void setFireballJumps(boolean fireballJumps);

    boolean isFireballJumps();

    boolean isEditable();

    void setEditable(boolean editable);

    void setPotions(Collection<PotionEffect> potionEffects);

    void setBuild(boolean build);

    void setName(String name);

    ItemStack getBoots();

    ItemStack getLeggings();

    ItemStack getChestplate();

    ItemStack getHelmet();

    List<ItemStack> getInventory();

    ItemStack[] getInv();

    Collection<PotionEffect> getPotions();

    ItemStack getIcon();

    boolean isAnticheatProtected();

    void setAnticheatProtected(boolean anticheatProtected);

    void setIcon(ItemStack item);

    String getName();

    boolean isOnlyBow();

    void setCombo(boolean combo);

    void setElo(boolean elo);

    void setHorse(boolean horse);

    boolean isCombo();

    @Deprecated
    HashSet<Material> getRollbackExtraMaterials();

    Set<Material> getExtraMaterials();

    Set<String> getExtraMaterialNames();

    void addExtraRollbackMaterial(Material material);

    void addExtraRollbackMaterial(String materialName);

    void setRollbackExtraMaterials(Set<Material> materials);

    boolean isElo();

    boolean isHorse();

    void setNoHunger(boolean noHunger);

    boolean isNoHunger();

    boolean isBuild();

    boolean isStickSpawn();

    boolean isBedwars();

    void setBedwars(boolean bedwars);

    boolean isBridges();

    void setBridges(boolean bridges);

    boolean isParkour();

    void setParkour(boolean parkour);

    boolean isHealthbar();

    void setHealthbar(boolean healthbar);

    boolean isNoFallDamage();

    void setNoFallDamage(boolean noFallDamage);

    void setStickSpawn(boolean stickSpawn);

    boolean isNoBestOfRollback();

    void setNoDeathCountdown(boolean noDeathCountdown);

    void setNoBestOfRollback(boolean noBestOfRollback);

    boolean isNoDeathCountdown();

    void sendFightInfo(Player player);

    String getFancyName();

    void giveKitStuff(Player player, BattleKit kit);

    boolean isBoxing();

    void setBoxing(boolean boxing);

    void setBedExplosion(Explosion explosion);

    default boolean isRandomKit() {
        return this.getName().contains("randomkit");
    }

    @Nullable
    Explosion getBedExplosion();

    void setKillRegen(boolean killRegen);

    boolean isKillRegen();

    void setCraftingEnabled(boolean craftingEnabled);

    boolean isCraftingEnabled();

    void setSaturation(float saturation);

    float getSaturation();

    final class InventorySlotPair {
        public static int COMBO_NO_DAMAGE_TICKS = 3;
        public static int DEFAULT_NO_DAMAGE_TICKS = 20;

        private InventorySlotPair() {}
    }
}
