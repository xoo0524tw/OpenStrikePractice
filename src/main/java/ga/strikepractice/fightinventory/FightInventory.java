package ga.strikepractice.fightinventory;

import com.google.gson.annotations.SerializedName;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.FightStatistics;
import ga.strikepractice.matchrecorder.RecordedMatch;
import ga.strikepractice.matchrecorder.recorder.Recordable;
import ga.strikepractice.matchrecorder.recorder.fightrecorder.FightRecorder;
import ga.strikepractice.matchrecorder.replay.ReplayInventoryManager;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.EffectUtil;
import ga.strikepractice.utils.FormatUtils;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.PlayerUtil;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.potion.PotionEffect;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

@APIClass
public class FightInventory implements Serializable {

    private transient StrikePractice plugin;

    @SerializedName("owner")
    private String owner;

    @SerializedName("ownerUUID")
    private UUID ownerUUID;

    private transient FightStatistics statistics;

    @SerializedName("mainInv")
    private ItemStack[] mainInv;

    @SerializedName("dead")
    private boolean dead;

    @SerializedName("effects")
    private Collection<PotionEffect> effects;

    @SerializedName("food")
    private int food;

    @SerializedName("helmet")
    private ItemStack helmet;

    @SerializedName("chestplate")
    private ItemStack chestplate;

    @SerializedName("leggings")
    private ItemStack leggings;

    @SerializedName("boots")
    private ItemStack boots;

    @SerializedName("health")
    private double health;

    @SerializedName("inventoryUUID")
    private UUID inventoryUUID;

    @SerializedName("playbackUUID")
    private UUID playbackUUID;

    @SerializedName("left")
    private int left;

    @SerializedName("created")
    private long created;

    @SerializedName("leftPotions")
    private boolean leftPotions;

    private transient FightInventory nextInventory;

    public FightInventory(Player var1, StrikePractice var2) {
        if (var1 != null) {
            this.dead = isStoredDead(var1, var2);
            this.health = this.dead ? 0.0 : var1.getHealth();
            this.helmet = var1.getInventory().getHelmet();
            this.chestplate = var1.getInventory().getChestplate();
            this.leggings = var1.getInventory().getLeggings();
            this.boots = var1.getInventory().getBoots();
            if (var2.getBotManager() != null) {
                this.owner = NPCUtil.getName(var1);
            } else {
                this.owner = var1.getName();
            }
            this.food = var1.getFoodLevel();
            this.effects = var1.getActivePotionEffects();
            this.mainInv = var1.getInventory().getContents();
            this.plugin = var2;
            this.inventoryUUID = UUID.randomUUID();
            this.ownerUUID = var1.getUniqueId();
            Fight var3 = AbstractFight.getCurrentFight(var1);
            if (var3 != null) {
                this.statistics = var3.getStatistics(var1.getUniqueId());
                this.getRecordUUID(var3);
            }
            this.save();
        }
    }

    public FightInventory(StrikePractice var1) {
        this.plugin = var1;
    }

    public FightInventory(Entity var1, String var2, PlayerInventory var3, StrikePractice var4) {
        this.dead = isStoredDead(var1, var4);
        if (var1 instanceof Damageable) {
            this.health = this.dead ? 0.0 : ((Damageable) var1).getHealth();
        }
        this.helmet = var3.getHelmet();
        this.chestplate = var3.getChestplate();
        this.leggings = var3.getLeggings();
        this.boots = var3.getBoots();
        this.owner = var2;
        this.food = 20;
        if (var1 instanceof LivingEntity) {
            this.effects = ((LivingEntity) var1).getActivePotionEffects();
        }
        this.mainInv = var3.getContents();
        this.plugin = var4;
        this.inventoryUUID = UUID.randomUUID();
        this.ownerUUID = var1.getUniqueId();
        Fight var5 = AbstractFight.getCurrentFight(var1.getUniqueId());
        if (var5 != null) {
            this.statistics = var5.getStatistics(var1.getUniqueId());
        }
        this.getRecordUUID(var5);
        this.save();
    }

    private static boolean isStoredDead(Entity var0, StrikePractice var1) {
        return !var0.hasMetadata("StrikePracticeFightInventoryDeadOverride")
                ? var0.isDead()
                : var0.getMetadata("StrikePracticeFightInventoryDeadOverride").stream()
                        .filter(var1x -> var1x.getOwningPlugin() == var1)
                        .<Boolean>map(MetadataValue::asBoolean)
                        .findFirst()
                        .orElse(var0.isDead());
    }

    @Deprecated
    public static FightInventory fromLegacyString(String var0) {
        FightInventory var1 = new FightInventory(StrikePractice.getInstance());
        String[] var2 = var0.split(":");
        var1.setOwner(var2[0]);
        var1.setUUID(UUID.fromString(var2[1]));
        var1.setOwnerUUID(UUID.fromString(var2[2]));
        var1.setHealth(Double.parseDouble(var2[3]));
        var1.setDead(Boolean.parseBoolean(var2[4]));
        var1.setFood(Integer.parseInt(var2[5]));
        var1.setHelmet(ItemStackUtil.fromString(var2[6]));
        var1.setChestplate(ItemStackUtil.fromString(var2[7]));
        var1.setLeggings(ItemStackUtil.fromString(var2[8]));
        var1.setBoots(ItemStackUtil.fromString(var2[9]));
        ArrayList var3 = new ArrayList();
        for (String var7 : var2[10].split("; ")) {
            var3.add(ItemStackUtil.fromString(var7));
        }
        var1.setMainInv((ItemStack[]) var3.toArray(new ItemStack[36]));
        var1.setEffects(new ArrayList<>());
        if (var2.length > 12) {
            for (String var11 : var2[11].split("; ")) {
                var1.getEffects().add(EffectUtil.fromString(var11));
            }
        }
        return var1;
    }

    public static void message(Fight var0, Collection<String> var1, Collection<String> var2) {
        for (String var4 : var1) {
            Player var5 = PlayerUtil.getPlayer(var4);
            if (var5 != null && var5.isOnline()) {
                message(var5, var1, var2);
            }
        }
        for (String var8 : var2) {
            Player var10 = PlayerUtil.getPlayer(var8);
            if (var10 != null && var10.isOnline()) {
                message(var10, var1, var2);
            }
        }
        if (var0 != null
                && StrikePractice.getInstance()
                        .getConfiguration()
                        .getBoolean("spectator-inventory-messages")) {
            for (Player var9 : var0.getSpectators()) {
                if (!var1.contains(var9.getName()) && !var2.contains(var9.getName())) {
                    message(var9, var1, var2);
                }
            }
        }
    }

    public static void message(Player var0, Collection<String> var1, Collection<String> var2) {
        try {
            StrikePractice var3 = StrikePractice.getInstance();
            String var4 = formatPlayers(var0, var1, var3);
            String var5 = formatPlayers(var0, var2, var3);
            var3.sendMessage(
                    var0,
                    "fight-result",
                    false,
                    MapUtil.mapOf("<winners>", var4, "<losers>", var5));
        } catch (Exception var6) {
            Bukkit.getLogger()
                    .log(
                            Level.WARNING,
                            "Failed to send fight result message to " + var0.getName(),
                            var6);
        }
    }

    public static void duelMessage(
            Fight var0, Player var1, Player var2, FightInventory var3, FightInventory var4) {
        String var5 = var1.getName();
        String var6 = var2.getName();
        duelMessage(var0, var1, var2, var5, var6, var3, var4);
    }

    public static void duelMessage(
            Fight var0,
            Player var1,
            Player var2,
            String var3,
            String var4,
            FightInventory var5,
            FightInventory var6) {
        StrikePractice var7 = StrikePractice.getInstance();
        if (var1 != null && !var3.equalsIgnoreCase(var4)) {
            sendDuelResult(var7, var1, var3, var4, var5, var6);
        }
        if (var2 != null && !var4.equalsIgnoreCase(var3)) {
            sendDuelResult(var7, var2, var3, var4, var5, var6);
        }
        if (var0 != null
                && StrikePractice.getInstance()
                        .getConfiguration()
                        .getBoolean("spectator-inventory-messages")) {
            for (Player var9 : var0.getSpectators()) {
                if ((var1 == null || !var9.getUniqueId().equals(var1.getUniqueId()))
                        && (var2 == null || !var9.getUniqueId().equals(var2.getUniqueId()))) {
                    sendDuelResult(var7, var9, var3, var4, var5, var6);
                }
            }
        }
    }

    private static void sendDuelResult(
            StrikePractice var0,
            Player var1,
            String var2,
            String var3,
            FightInventory var4,
            FightInventory var5) {
        if (var1 != null && var1.isOnline()) {
            String var6 = formatPlayer(var1, var2, var4);
            String var7 = formatPlayer(var1, var3, var5);
            var0.sendMessage(
                    var1, "duel-result", false, MapUtil.mapOf("<winner>", var6, "<loser>", var7));
        }
    }

    private static String formatPlayers(Player var0, Collection<String> var1, StrikePractice var2) {
        if (var1 != null && !var1.isEmpty()) {
            FightInventoryManager var3 = var2.getFightInventoryManager();
            String var4 = var2.getRawMessage(var0, "player-result-separator", true, null);
            ArrayList var5 = new ArrayList();
            for (String var7 : var1) {
                UUID var8 = var3.getInventoryUUIDByName(var7);
                FightInventory var9 = var3.getFightInventory(var8);
                if (var9 != null) {
                    String var10 = formatPlayer(var0, var7, var9);
                    var5.add(var10);
                }
            }
            return String.join(var4, var5);
        } else {
            return "";
        }
    }

    private static String formatPlayer(Player var0, String var1, FightInventory var2) {
        StrikePractice var3 = StrikePractice.getInstance();
        return var3.getRawMessage(
                var0,
                "player-result-format",
                true,
                MapUtil.mapOf(
                        "<player>",
                        var1 != null ? var1 : var0.getName(),
                        "<inventoryid>",
                        var2.getUUID(),
                        "<remaining>",
                        getRemaining(var0, var2)));
    }

    private static String getRemaining(Player var0, FightInventory var1) {
        StrikePractice var2 = StrikePractice.getInstance();
        if (var1.getPotionsLeft() > 0) {
            return var1.leftPotions
                    ? var2.getRawMessage(
                            var0,
                            "inventory-remaining-format.potions",
                            true,
                            MapUtil.mapOf("<amount>", String.valueOf(var1.getPotionsLeft())))
                    : var2.getRawMessage(
                            var0,
                            "inventory-remaining-format.soups",
                            true,
                            MapUtil.mapOf("<amount>", String.valueOf(var1.getPotionsLeft())));
        } else {
            return var2.getRawMessage(
                    var0,
                    "inventory-remaining-format.health",
                    true,
                    MapUtil.mapOf("<amount>", String.valueOf((int) Math.ceil(var1.getHealth()))));
        }
    }

    private void getRecordUUID(Fight var1) {
        if (var1 instanceof Recordable) {
            FightRecorder var2 = ((Recordable) var1).getRecorder();
            if (var2 != null && var2.getRecordedMatch() != null) {
                this.playbackUUID = var2.getRecordedMatch().getUUID();
            }
        }
    }

    public void save() {
        this.created = System.currentTimeMillis();
        for (ItemStack var4 : this.mainInv) {
            if (var4 != null && var4.getType().toString().contains("POTION")) {
                int var5 = var4.getDurability();
                if (var5 == 8197
                        || var5 == 8229
                        || var5 == 16389
                        || var5 == 16421
                        || var5 == 2586
                        || var4.getType().getId() == 438) {
                    this.left = this.left + (var4.getAmount() > 0 ? var4.getAmount() : 1);
                }
            }
        }
        if (this.left == 0) {
            for (ItemStack var9 : this.mainInv) {
                if (var9 != null && var9.getType() == Material.MUSHROOM_SOUP) {
                    this.left = this.left + (var9.getAmount() > 0 ? var9.getAmount() : 1);
                }
            }
        } else {
            this.leftPotions = true;
        }
        this.plugin.getFightInventoryManager().saveInventory(this);
    }

    public Inventory build(Player var1) {
        int var2 = this.getSlots();
        Inventory var3 =
                Bukkit.createInventory(
                        new FightInventoryHolder(this),
                        var2,
                        CommonUtil.translateColors(
                                this.plugin
                                        .getConfiguration()
                                        .getString("fight-inventory.inventory")
                                        .replace("<player>", this.owner)));
        int var4 = this.plugin.getConfiguration().getInt("fight-inventory.item-start-slot") - 1;
        int var5 = 0;
        for (int var6 = var4; var6 < 36 + var4 && var6 < var2; var6++) {
            var3.setItem(var6, this.getMainInv()[var5]);
            var5++;
        }
        var3.setItem(this.getSlot("helmet"), this.getHelmet());
        var3.setItem(this.getSlot("chestplate"), this.getChestplate());
        var3.setItem(this.getSlot("leggings"), this.getLeggings());
        var3.setItem(this.getSlot("boots"), this.getBoots());
        if (this.playbackUUID != null
                && this.plugin.citizens
                && PermissionsManager.hasPermission(var1, Permission.PLAYBACK)) {
            for (List var7 :
                    StrikePractice.getInstance()
                            .getRecordedMatchesManager()
                            .getRecordedDuels()
                            .values()) {
                for (RecordedMatch var9 : (Iterable<RecordedMatch>) (var7)) {
                    if (var9 != null && this.playbackUUID == var9.getUUID()) {
                        var3.setItem(
                                this.getSlot("playback"),
                                ReplayInventoryManager.createMatchItem(var9));
                        break;
                    }
                }
            }
        }
        if (this.isDead()) {
            ItemStack var17 = new ItemStack(Material.SKULL_ITEM);
            ItemMeta var20 = var17.getItemMeta();
            var20.setDisplayName(
                    CommonUtil.translateColors(
                            this.plugin.getConfiguration().getString("fight-inventory.dead")));
            var17.setItemMeta(var20);
            var3.setItem(this.getSlot("health"), var17);
        } else {
            double var18 = Math.ceil(this.getHealth());
            ItemStack var22 = new ItemStack(Material.MELON, (int) var18);
            ItemMeta var24 = var22.getItemMeta();
            var24.setDisplayName(
                    CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("fight-inventory.health"))
                            .replace("<health>", var18 + ""));
            var22.setItemMeta(var24);
            var3.setItem(this.getSlot("health"), var22);
        }
        ItemStack var19 = new ItemStack(Material.COOKED_BEEF, this.getFood());
        ItemMeta var21 = var19.getItemMeta();
        var21.setDisplayName(
                CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("fight-inventory.food"))
                        .replace("<food>", this.getFood() + ""));
        var19.setItemMeta(var21);
        var3.setItem(this.getSlot("food"), var19);
        ItemStack var23 = new ItemStack(Material.POTION);
        ItemMeta var25 = var19.getItemMeta();
        var25.setDisplayName(
                CommonUtil.translateColors(
                        this.plugin
                                .getConfiguration()
                                .getString(
                                        "fight-inventory.effect-displayname", "&7Potion Effects")));
        String var10 =
                CommonUtil.translateColors(
                        this.plugin.getConfiguration().getString("fight-inventory.pots"));
        var25.setLore(Collections.singletonList(var10));
        ArrayList var11 = new ArrayList();
        for (String var13 : var25.getLore()) {
            var11.add(var13);
        }
        String var26 =
                CommonUtil.translateColors(
                        this.plugin.getConfiguration().getString("fight-inventory.effect"));
        for (PotionEffect var14 : this.getEffects()) {
            var11.add(FormatUtils.formatPotionEffect(var26, var14));
        }
        var25.setLore(var11);
        var23.setItemMeta(var25);
        var3.setItem(this.getSlot("pots"), var23);
        if (this.getNextInventory() != null) {
            Material var28 =
                    Material.getMaterial(
                            this.plugin
                                    .getConfiguration()
                                    .getString("fight-inventory.next-inventory-item"));
            if (var28 != null) {
                ItemStack var31 = new ItemStack(var28);
                ItemMeta var15 = var31.getItemMeta();
                var15.setDisplayName(
                        CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("fight-inventory.next-inventory-name"))
                                .replace("<player>", this.getNextInventory().getOwner()));
                var31.setItemMeta(var15);
                var3.setItem(this.getSlot("next-inventory"), var31);
            }
        }
        if (!this.leftPotions && this.left != 0) {
            ItemStack var30 = new ItemStack(Material.MUSHROOM_SOUP);
            ItemMeta var33 = this.applyStats(var30.getItemMeta());
            var30.setAmount(this.left == 0 ? 1 : this.left);
            var33.setDisplayName(
                    CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("fight-inventory.soups-left"))
                            .replace("<soups>", this.left + ""));
            var30.setItemMeta(var33);
            var3.setItem(this.getSlot("pots-left"), var30);
        } else {
            ItemStack var29 = new ItemStack(Material.POTION);
            ItemMeta var32 = this.applyStats(var29.getItemMeta());
            var29.setDurability((short) 16421);
            var29.setAmount(this.left == 0 ? 1 : this.left);
            var32.setDisplayName(
                    CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("fight-inventory.pots-left"))
                            .replace("<potions>", this.left + ""));
            var29.setItemMeta(var32);
            var3.setItem(this.getSlot("pots-left"), var29);
        }
        return var3;
    }

    private ItemMeta applyStats(ItemMeta var1) {
        if (this.statistics == null) {
            return var1;
        }
        ArrayList var2 = new ArrayList();
        this.plugin
                .getConfiguration()
                .getStringList("fight-inventory.match-stats-lore")
                .forEach(
                        var2x ->
                                var2.add(
                                        CommonUtil.translateColors(var2x)
                                                .replace(
                                                        "<hits>",
                                                        Integer.toString(this.statistics.getHits()))
                                                .replace(
                                                        "<combo>",
                                                        Integer.toString(
                                                                this.statistics.getLongestCombo()))
                                                .replace(
                                                        "<potions_thrown>",
                                                        Integer.toString(
                                                                this.statistics.getPotionsThrown()))
                                                .replace(
                                                        "<potions_missed>",
                                                        Integer.toString(
                                                                this.statistics.getPotionsMissed()))
                                                .replace(
                                                        "<potion_accuracy>",
                                                        this.statistics.getAccuracy() + "%")));
        var1.setLore(var2);
        return var1;
    }

    public int getSlots() {
        return 9 * this.plugin.getConfiguration().getInt("fight-inventory.rows");
    }

    @Deprecated
    public String toLegacyString() {
        StringBuilder var1 = new StringBuilder();
        var1.append(this.owner);
        var1.append(":").append(this.ownerUUID.toString());
        var1.append(":").append(this.inventoryUUID.toString());
        var1.append(":").append(this.health);
        var1.append(":").append(this.dead);
        var1.append(":").append(this.food);
        var1.append(":").append(ItemStackUtil.serializeItem(this.helmet));
        var1.append(":").append(ItemStackUtil.serializeItem(this.chestplate));
        var1.append(":").append(ItemStackUtil.serializeItem(this.leggings));
        var1.append(":").append(ItemStackUtil.serializeItem(this.boots));
        String var2 = "";
        var1.append(":");
        for (ItemStack var6 : this.mainInv) {
            var1.append(var2);
            var1.append(ItemStackUtil.serializeItem(var6));
            var2 = ", ";
        }
        if (!this.effects.isEmpty()) {
            var2 = "";
            var1.append(":");
            for (PotionEffect var9 : this.effects) {
                var1.append(var2);
                var1.append(EffectUtil.effectToString(var9));
                var2 = ", ";
            }
        }
        return var1.toString();
    }

    public FightStatistics getStatistics() {
        return this.statistics;
    }

    public void setStatistics(FightStatistics var1) {
        this.statistics = var1;
    }

    public int getPotionsLeft() {
        return this.left;
    }

    public UUID getUUID() {
        return this.inventoryUUID;
    }

    public void setUUID(UUID var1) {
        this.inventoryUUID = var1;
    }

    private int getSlot(String var1) {
        int var2 = this.plugin.getConfiguration().getInt("fight-inventory." + var1 + "-slot");
        int var3 = this.getSlots();
        return var2 >= var3 ? var3 - 1 : var2;
    }

    public double getHealth() {
        return this.health;
    }

    public void setHealth(double var1) {
        this.health = var1;
    }

    public Collection<PotionEffect> getEffects() {
        return this.effects;
    }

    public void setEffects(Collection<PotionEffect> var1) {
        this.effects = var1;
    }

    public String getOwner() {
        return this.owner;
    }

    public void setOwner(String var1) {
        this.owner = var1;
    }

    public ItemStack[] getMainInv() {
        return this.mainInv;
    }

    public void setMainInv(ItemStack[] var1) {
        this.mainInv = var1;
    }

    public boolean isDead() {
        return this.dead;
    }

    public void setDead(boolean var1) {
        this.dead = var1;
    }

    public int getFood() {
        return this.food;
    }

    public void setFood(int var1) {
        this.food = var1;
    }

    public ItemStack getHelmet() {
        return this.helmet;
    }

    public void setHelmet(ItemStack var1) {
        this.helmet = var1;
    }

    public ItemStack getChestplate() {
        return this.chestplate;
    }

    public void setChestplate(ItemStack var1) {
        this.chestplate = var1;
    }

    public boolean createdLongTimeAgo() {
        return System.currentTimeMillis() - this.created > TimeUnit.MINUTES.toMillis(10L);
    }

    public ItemStack getLeggings() {
        return this.leggings;
    }

    public void setLeggings(ItemStack var1) {
        this.leggings = var1;
    }

    public ItemStack getBoots() {
        return this.boots;
    }

    public void setBoots(ItemStack var1) {
        this.boots = var1;
    }

    public UUID getOwnerUUID() {
        return this.ownerUUID;
    }

    public void setOwnerUUID(UUID var1) {
        this.ownerUUID = var1;
    }

    public FightInventory getNextInventory() {
        return this.nextInventory;
    }

    public void setNextInventory(FightInventory var1) {
        this.nextInventory = var1;
    }
}
