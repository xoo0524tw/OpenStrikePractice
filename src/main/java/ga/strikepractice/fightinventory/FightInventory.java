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

    public FightInventory(Player player, StrikePractice plugin) {
        if (player != null) {
            this.dead = isStoredDead(player, plugin);
            this.health = this.dead ? 0.0 : player.getHealth();
            this.helmet = player.getInventory().getHelmet();
            this.chestplate = player.getInventory().getChestplate();
            this.leggings = player.getInventory().getLeggings();
            this.boots = player.getInventory().getBoots();
            if (plugin.getBotManager() != null) {
                this.owner = NPCUtil.getName(player);
            } else {
                this.owner = player.getName();
            }
            this.food = player.getFoodLevel();
            this.effects = player.getActivePotionEffects();
            this.mainInv = player.getInventory().getContents();
            this.plugin = plugin;
            this.inventoryUUID = UUID.randomUUID();
            this.ownerUUID = player.getUniqueId();
            Fight fight = AbstractFight.getCurrentFight(player);
            if (fight != null) {
                this.statistics = fight.getStatistics(player.getUniqueId());
                this.getRecordUUID(fight);
            }
            this.save();
        }
    }

    public FightInventory(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public FightInventory(Entity entity, String owner, PlayerInventory inventory, StrikePractice plugin) {
        this.dead = isStoredDead(entity, plugin);
        if (entity instanceof Damageable) {
            this.health = this.dead ? 0.0 : ((Damageable) entity).getHealth();
        }
        this.helmet = inventory.getHelmet();
        this.chestplate = inventory.getChestplate();
        this.leggings = inventory.getLeggings();
        this.boots = inventory.getBoots();
        this.owner = owner;
        this.food = 20;
        if (entity instanceof LivingEntity) {
            this.effects = ((LivingEntity) entity).getActivePotionEffects();
        }
        this.mainInv = inventory.getContents();
        this.plugin = plugin;
        this.inventoryUUID = UUID.randomUUID();
        this.ownerUUID = entity.getUniqueId();
        Fight fight = AbstractFight.getCurrentFight(entity.getUniqueId());
        if (fight != null) {
            this.statistics = fight.getStatistics(entity.getUniqueId());
        }
        this.getRecordUUID(fight);
        this.save();
    }

    private static boolean isStoredDead(Entity entity, StrikePractice plugin) {
        return !entity.hasMetadata("StrikePracticeFightInventoryDeadOverride")
                ? entity.isDead() : entity.getMetadata("StrikePracticeFightInventoryDeadOverride").stream()
                .filter(metadataValue -> metadataValue.getOwningPlugin() == plugin)
                .<Boolean>map(MetadataValue::asBoolean).findFirst().orElse(entity.isDead());
    }

    @Deprecated
    public static FightInventory fromLegacyString(String serialized) {
        FightInventory fightInventory = new FightInventory(StrikePractice.getInstance());
        String[] parts = serialized.split(":");
        fightInventory.setOwner(parts[0]);
        fightInventory.setUUID(UUID.fromString(parts[1]));
        fightInventory.setOwnerUUID(UUID.fromString(parts[2]));
        fightInventory.setHealth(Double.parseDouble(parts[3]));
        fightInventory.setDead(Boolean.parseBoolean(parts[4]));
        fightInventory.setFood(Integer.parseInt(parts[5]));
        fightInventory.setHelmet(ItemStackUtil.fromString(parts[6]));
        fightInventory.setChestplate(ItemStackUtil.fromString(parts[7]));
        fightInventory.setLeggings(ItemStackUtil.fromString(parts[8]));
        fightInventory.setBoots(ItemStackUtil.fromString(parts[9]));
        ArrayList<ItemStack> items = new ArrayList<>();
        for (String serializedItem : parts[10].split("; ")) {
            items.add(ItemStackUtil.fromString(serializedItem));
        }
        fightInventory.setMainInv(items.toArray(new ItemStack[36]));
        fightInventory.setEffects(new ArrayList<>());
        if (parts.length > 12) {
            for (String serializedEffect : parts[11].split("; ")) {
                fightInventory.getEffects().add(EffectUtil.fromString(serializedEffect));
            }
        }
        return fightInventory;
    }

    public static void message(Fight fight, Collection<String> winners, Collection<String> losers) {
        for (String playerName : winners) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null && player.isOnline()) {
                message(player, winners, losers);
            }
        }
        for (String playerName : losers) {
            Player player = PlayerUtil.getPlayer(playerName);
            if (player != null && player.isOnline()) {
                message(player, winners, losers);
            }
        }
        if (!(fight != null && StrikePractice.getInstance().getConfiguration()
                .getBoolean("spectator-inventory-messages"))) {
            return;
        }

        for (Player player : fight.getSpectators()) {
            if (!winners.contains(player.getName()) && !losers.contains(player.getName())) {
                message(player, winners, losers);
            }
        }
    }

    public static void message(Player player, Collection<String> winners, Collection<String> losers) {
        try {
            StrikePractice plugin = StrikePractice.getInstance();
            String formattedWinners = formatPlayers(player, winners, plugin);
            String formattedLosers = formatPlayers(player, losers, plugin);
            plugin.sendMessage(player, "fight-result", false,
                    MapUtil.mapOf("<winners>", formattedWinners, "<losers>", formattedLosers));
        } catch (Exception failure) {
            Bukkit.getLogger().log(Level.WARNING, "Failed to send fight result message to " + player.getName(),
                    failure);
        }
    }

    public static void duelMessage(Fight fight, Player winner, Player loser,
            FightInventory winnerInventory, FightInventory loserInventory) {
        String winnerName = winner.getName();
        String loserName = loser.getName();
        duelMessage(fight, winner, loser, winnerName, loserName, winnerInventory, loserInventory);
    }

    public static void duelMessage(Fight fight, Player winner, Player loser, String winnerName,
            String loserName, FightInventory winnerInventory, FightInventory loserInventory) {
        StrikePractice plugin = StrikePractice.getInstance();
        if (winner != null && !winnerName.equalsIgnoreCase(loserName)) {
            sendDuelResult(plugin, winner, winnerName, loserName, winnerInventory, loserInventory);
        }
        if (loser != null && !loserName.equalsIgnoreCase(winnerName)) {
            sendDuelResult(plugin, loser, winnerName, loserName, winnerInventory, loserInventory);
        }
        if (!(fight != null && StrikePractice.getInstance().getConfiguration()
                .getBoolean("spectator-inventory-messages"))) {
            return;
        }

        for (Player player : fight.getSpectators()) {
            if ((winner == null || !player.getUniqueId().equals(winner.getUniqueId()))
                    && (loser == null || !player.getUniqueId().equals(loser.getUniqueId()))) {
                sendDuelResult(plugin, player, winnerName, loserName, winnerInventory, loserInventory);
            }
        }
    }

    private static void sendDuelResult(StrikePractice plugin, Player recipient, String winnerName,
            String loserName, FightInventory winnerInventory, FightInventory loserInventory) {
        if (!(recipient != null && recipient.isOnline())) {
            return;
        }

        String player = formatPlayer(recipient, winnerName, winnerInventory);
        String targetPlayer = formatPlayer(recipient, loserName, loserInventory);
        plugin.sendMessage(recipient, "duel-result", false,
                MapUtil.mapOf("<winner>", player, "<loser>", targetPlayer));
    }

    private static String formatPlayers(Player player, Collection<String> playerNames, StrikePractice plugin) {
        if (!(playerNames != null && !playerNames.isEmpty())) {
            return "";
        }

        FightInventoryManager fightInventoryManager = plugin.getFightInventoryManager();
        String rawMessage = plugin.getRawMessage(player, "player-result-separator", true, null);
        ArrayList<String> formattedPlayers = new ArrayList<>();
        for (String playerName : playerNames) {
            UUID inventoryUUIDByName = fightInventoryManager.getInventoryUUIDByName(playerName);
            FightInventory fightInventory = fightInventoryManager.getFightInventory(inventoryUUIDByName);
            if (fightInventory != null) {
                String targetPlayer = formatPlayer(player, playerName, fightInventory);
                formattedPlayers.add(targetPlayer);
            }
        }
        return String.join(rawMessage, formattedPlayers);
    }

    private static String formatPlayer(Player player, String name, FightInventory fightInventory) {
        StrikePractice plugin = StrikePractice.getInstance();
        return plugin.getRawMessage(player, "player-result-format", true,
                MapUtil.mapOf("<player>", name != null ? name : player.getName(), "<inventoryid>",
                fightInventory.getUUID(), "<remaining>", getRemaining(player, fightInventory)));
    }

    private static String getRemaining(Player player, FightInventory fightInventory) {
        StrikePractice plugin = StrikePractice.getInstance();
        if (fightInventory.getPotionsLeft() > 0) {
            return fightInventory.leftPotions ? plugin.getRawMessage(player, "inventory-remaining-format.potions",
                    true, MapUtil.mapOf("<amount>", String.valueOf(fightInventory.getPotionsLeft())))
                    : plugin.getRawMessage(player, "inventory-remaining-format.soups",
                    true, MapUtil.mapOf("<amount>", String.valueOf(fightInventory.getPotionsLeft())));
        }
        return plugin.getRawMessage(player, "inventory-remaining-format.health",
                true, MapUtil.mapOf("<amount>", String.valueOf((int) Math.ceil(fightInventory.getHealth()))));
    }

    private void getRecordUUID(Fight fight) {
        if (!(fight instanceof Recordable)) {
            return;
        }

        FightRecorder fightRecorder = ((Recordable) fight).getRecorder();
        if (fightRecorder != null && fightRecorder.getRecordedMatch() != null) {
            this.playbackUUID = fightRecorder.getRecordedMatch().getUUID();
        }
    }

    public void save() {
        this.created = System.currentTimeMillis();
        for (ItemStack item : this.mainInv) {
            if (item != null && item.getType().toString().contains("POTION")) {
                int durability = item.getDurability();
                if (durability == 8197 || durability == 8229 || durability == 16389
                        || durability == 16421 || durability == 2586 || item.getType().getId() == 438) {
                    this.left = this.left + (item.getAmount() > 0 ? item.getAmount() : 1);
                }
            }
        }
        if (this.left == 0) {
            for (ItemStack item : this.mainInv) {
                if (item != null && item.getType() == Material.MUSHROOM_SOUP) {
                    this.left = this.left + (item.getAmount() > 0 ? item.getAmount() : 1);
                }
            }
        } else {
            this.leftPotions = true;
        }
        this.plugin.getFightInventoryManager().saveInventory(this);
    }

    public Inventory build(Player player) {
        int slots = this.getSlots();
        Inventory inventory = Bukkit.createInventory(new FightInventoryHolder(this),
                slots, CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("fight-inventory.inventory").replace("<player>", this.owner)));
        int fightInventoryItemStartSlot =
                this.plugin.getConfiguration().getInt("fight-inventory.item-start-slot") - 1;
        int index = 0;
        for (int i = fightInventoryItemStartSlot;
        i < 36 + fightInventoryItemStartSlot && i < slots;
        i++) {
            inventory.setItem(i, this.getMainInv()[index]);
            index++;
        }
        inventory.setItem(this.getSlot("helmet"), this.getHelmet());
        inventory.setItem(this.getSlot("chestplate"), this.getChestplate());
        inventory.setItem(this.getSlot("leggings"), this.getLeggings());
        inventory.setItem(this.getSlot("boots"), this.getBoots());
        if (this.playbackUUID != null && this.plugin.citizens
                && PermissionsManager.hasPermission(player, Permission.PLAYBACK)) {
            for (List<RecordedMatch> playerMatches : StrikePractice.getInstance().getRecordedMatchesManager()
                    .getRecordedDuels().values()) {
                for (RecordedMatch recordedMatch : (Iterable<RecordedMatch>) (playerMatches)) {
                    if (recordedMatch != null && this.playbackUUID == recordedMatch.getUUID()) {
                        inventory.setItem(this.getSlot("playback"),
                                ReplayInventoryManager.createMatchItem(recordedMatch));
                        break;
                    }
                }
            }
        }
        if (this.isDead()) {
            ItemStack item = new ItemStack(Material.SKULL_ITEM);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(CommonUtil.translateColors(
                    this.plugin.getConfiguration().getString("fight-inventory.dead")));
            item.setItemMeta(meta);
            inventory.setItem(this.getSlot("health"), item);
        } else {
            double roundedHealth = Math.ceil(this.getHealth());
            ItemStack item = new ItemStack(Material.MELON, (int) roundedHealth);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("fight-inventory.health")).replace("<health>", roundedHealth + ""));
            item.setItemMeta(meta);
            inventory.setItem(this.getSlot("health"), item);
        }
        ItemStack item = new ItemStack(Material.COOKED_BEEF, this.getFood());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(CommonUtil.translateColors(
                this.plugin.getConfiguration().getString("fight-inventory.food"))
                .replace("<food>", this.getFood() + ""));
        item.setItemMeta(meta);
        inventory.setItem(this.getSlot("food"), item);
        ItemStack otherItem = new ItemStack(Material.POTION);
        ItemMeta itemMeta = item.getItemMeta();
        itemMeta.setDisplayName(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("fight-inventory.effect-displayname", "&7Potion Effects")));
        String fightInventoryPots =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("fight-inventory.pots"));
        itemMeta.setLore(Collections.singletonList(fightInventoryPots));
        ArrayList<String> lore = new ArrayList<>();
        for (String loreLine : itemMeta.getLore()) {
            lore.add(loreLine);
        }
        String fightInventoryEffect =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("fight-inventory.effect"));
        for (PotionEffect potionEffect : this.getEffects()) {
            lore.add(FormatUtils.formatPotionEffect(fightInventoryEffect, potionEffect));
        }
        itemMeta.setLore(lore);
        otherItem.setItemMeta(itemMeta);
        inventory.setItem(this.getSlot("pots"), otherItem);
        if (this.getNextInventory() != null) {
            Material material = Material.getMaterial(this.plugin.getConfiguration()
                    .getString("fight-inventory.next-inventory-item"));
            if (material != null) {
                ItemStack currentItem = new ItemStack(material);
                ItemMeta iconMeta = currentItem.getItemMeta();
                iconMeta.setDisplayName(CommonUtil.translateColors(this.plugin.getConfiguration()
                        .getString("fight-inventory.next-inventory-name"))
                        .replace("<player>", this.getNextInventory().getOwner()));
                currentItem.setItemMeta(iconMeta);
                inventory.setItem(this.getSlot("next-inventory"), currentItem);
            }
        }
        if (!this.leftPotions && this.left != 0) {
            ItemStack currentItem = new ItemStack(Material.MUSHROOM_SOUP);
            ItemMeta statsMeta = this.applyStats(currentItem.getItemMeta());
            currentItem.setAmount(this.left == 0 ? 1 : this.left);
            statsMeta.setDisplayName(CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("fight-inventory.soups-left")).replace("<soups>", this.left + ""));
            currentItem.setItemMeta(statsMeta);
            inventory.setItem(this.getSlot("pots-left"), currentItem);
        } else {
            ItemStack currentItem = new ItemStack(Material.POTION);
            ItemMeta statsMeta = this.applyStats(currentItem.getItemMeta());
            currentItem.setDurability((short) 16421);
            currentItem.setAmount(this.left == 0 ? 1 : this.left);
            statsMeta.setDisplayName(CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("fight-inventory.pots-left")).replace("<potions>", this.left + ""));
            currentItem.setItemMeta(statsMeta);
            inventory.setItem(this.getSlot("pots-left"), currentItem);
        }
        return inventory;
    }

    private ItemMeta applyStats(ItemMeta meta) {
        if (this.statistics == null) {
            return meta;
        }
        ArrayList<String> lore = new ArrayList<>();
        this.plugin.getConfiguration().getStringList("fight-inventory.match-stats-lore").forEach(line -> lore.add(
                CommonUtil.translateColors(line).replace("<hits>", Integer.toString(this.statistics.getHits()))
                .replace("<combo>", Integer.toString(this.statistics.getLongestCombo())).replace("<potions_thrown>",
        Integer.toString(this.statistics.getPotionsThrown())).replace("<potions_missed>",
                Integer.toString(this.statistics.getPotionsMissed())).replace("<potion_accuracy>",
                this.statistics.getAccuracy() + "%")));
        meta.setLore(lore);
        return meta;
    }

    public int getSlots() {
        return 9 * this.plugin.getConfiguration().getInt("fight-inventory.rows");
    }

    @Deprecated
    public String toLegacyString() {
        StringBuilder builder = new StringBuilder();
        builder.append(this.owner);
        builder.append(":").append(this.ownerUUID.toString());
        builder.append(":").append(this.inventoryUUID.toString());
        builder.append(":").append(this.health);
        builder.append(":").append(this.dead);
        builder.append(":").append(this.food);
        builder.append(":").append(ItemStackUtil.serializeItem(this.helmet));
        builder.append(":").append(ItemStackUtil.serializeItem(this.chestplate));
        builder.append(":").append(ItemStackUtil.serializeItem(this.leggings));
        builder.append(":").append(ItemStackUtil.serializeItem(this.boots));
        String separator = "";
        builder.append(":");
        for (ItemStack item : this.mainInv) {
            builder.append(separator);
            builder.append(ItemStackUtil.serializeItem(item));
            separator = ", ";
        }
        if (!this.effects.isEmpty()) {
            separator = "";
            builder.append(":");
            for (PotionEffect potionEffect : this.effects) {
                builder.append(separator);
                builder.append(EffectUtil.effectToString(potionEffect));
                separator = ", ";
            }
        }
        return builder.toString();
    }

    public FightStatistics getStatistics() {
        return this.statistics;
    }

    public void setStatistics(FightStatistics statistics) {
        this.statistics = statistics;
    }

    public int getPotionsLeft() {
        return this.left;
    }

    public UUID getUUID() {
        return this.inventoryUUID;
    }

    public void setUUID(UUID inventoryUUID) {
        this.inventoryUUID = inventoryUUID;
    }

    private int getSlot(String name) {
        int fightInventory = this.plugin.getConfiguration().getInt("fight-inventory." + name + "-slot");
        int slots = this.getSlots();
        return fightInventory >= slots ? slots - 1 : fightInventory;
    }

    public double getHealth() {
        return this.health;
    }

    public void setHealth(double health) {
        this.health = health;
    }

    public Collection<PotionEffect> getEffects() {
        return this.effects;
    }

    public void setEffects(Collection<PotionEffect> effects) {
        this.effects = effects;
    }

    public String getOwner() {
        return this.owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public ItemStack[] getMainInv() {
        return this.mainInv;
    }

    public void setMainInv(ItemStack[] mainInv) {
        this.mainInv = mainInv;
    }

    public boolean isDead() {
        return this.dead;
    }

    public void setDead(boolean dead) {
        this.dead = dead;
    }

    public int getFood() {
        return this.food;
    }

    public void setFood(int food) {
        this.food = food;
    }

    public ItemStack getHelmet() {
        return this.helmet;
    }

    public void setHelmet(ItemStack helmet) {
        this.helmet = helmet;
    }

    public ItemStack getChestplate() {
        return this.chestplate;
    }

    public void setChestplate(ItemStack chestplate) {
        this.chestplate = chestplate;
    }

    public boolean createdLongTimeAgo() {
        return System.currentTimeMillis() - this.created > TimeUnit.MINUTES.toMillis(10L);
    }

    public ItemStack getLeggings() {
        return this.leggings;
    }

    public void setLeggings(ItemStack leggings) {
        this.leggings = leggings;
    }

    public ItemStack getBoots() {
        return this.boots;
    }

    public void setBoots(ItemStack boots) {
        this.boots = boots;
    }

    public UUID getOwnerUUID() {
        return this.ownerUUID;
    }

    public void setOwnerUUID(UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
    }

    public FightInventory getNextInventory() {
        return this.nextInventory;
    }

    public void setNextInventory(FightInventory nextInventory) {
        this.nextInventory = nextInventory;
    }
}
